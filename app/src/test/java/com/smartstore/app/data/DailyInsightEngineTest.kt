package com.smartstore.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyInsightEngineTest {

    private val dayStart = 1_000_000_000L
    private val dayEnd = dayStart + 86_399_999L

    @Test
    fun computesTodayProfitCashAndInventoryValuation() {
        val products = listOf(
            Product(id = 1, name = "قهوة", cost = 40.0, price = 100.0, qty = 10, minQty = 2),
            Product(id = 2, name = "شاي", cost = 20.0, price = 50.0, qty = 1, minQty = 3)
        )
        val sales = listOf(
            Sale(id = 1, productId = 1, productName = "قهوة", qty = 3, unitPrice = 100.0, unitCost = 40.0, amount = 300.0, date = dayStart + 1000)
        )
        val expenses = listOf(
            Expense(id = 1, title = "كهرباء", amount = 50.0, date = dayStart + 2000)
        )
        val cash = listOf(
            CashEntry(id = 1, date = dayStart + 1000, type = "SALE", label = "بيع", amount = 300.0),
            CashEntry(id = 2, date = dayStart + 2000, type = "EXPENSE", label = "كهرباء", amount = -50.0)
        )

        val report = DailyInsightEngine.build(products, sales, expenses, cash, emptyList(), dayStart, dayEnd)

        assertEquals(300.0, report.todaySalesRevenue, 0.001)
        assertEquals(180.0, report.todayGrossProfit, 0.001)
        assertEquals(50.0, report.todayExpenses, 0.001)
        assertEquals(130.0, report.todayNetProfit, 0.001)
        assertEquals(250.0, report.todayNetCash, 0.001)
        assertEquals(420.0, report.inventoryCostValue, 0.001)
        assertEquals(1050.0, report.inventoryRetailValue, 0.001)
        assertEquals(630.0, report.potentialInventoryMargin, 0.001)
        assertEquals(1, report.lowStockCount)
        assertEquals("قهوة", report.topProfitProductName)
    }

    @Test
    fun reversalRowsNetOutRevenueAndProfit() {
        val original = Sale(id = 1, productId = 1, productName = "قلم", qty = 2, unitPrice = 50.0, unitCost = 20.0, amount = 100.0, date = dayStart + 100)
        val reversal = reversalOf(original, now = dayStart + 500)

        val report = DailyInsightEngine.build(emptyList(), listOf(original, reversal), emptyList(), emptyList(), emptyList(), dayStart, dayEnd)

        assertEquals(0.0, report.todaySalesRevenue, 0.001)
        assertEquals(0.0, report.todayGrossProfit, 0.001)
        assertEquals(0.0, report.todayNetProfit, 0.001)
        assertNull(report.topProfitProductName)
    }

    @Test
    fun detectsHighVolumeLowMarginProducts() {
        val sales = listOf(
            Sale(id = 1, productId = 1, productName = "سكر", qty = 10, unitPrice = 100.0, unitCost = 95.0, amount = 1000.0, date = dayStart + 100),
            Sale(id = 2, productId = 2, productName = "عطر", qty = 1, unitPrice = 200.0, unitCost = 100.0, amount = 200.0, date = dayStart + 200)
        )

        val report = DailyInsightEngine.build(emptyList(), sales, emptyList(), emptyList(), emptyList(), dayStart, dayEnd, lowMarginThresholdPercent = 12.0)

        assertEquals(1, report.highVolumeLowMargin.size)
        assertEquals("سكر", report.highVolumeLowMargin.first().productName)
        assertEquals(5.0, report.highVolumeLowMargin.first().marginPercent, 0.001)
    }

    @Test
    fun identifiesDeadStockProductsAndValue() {
        val products = listOf(
            Product(id = 1, name = "نشط", cost = 10.0, price = 20.0, qty = 5),
            Product(id = 2, name = "راكد", cost = 30.0, price = 50.0, qty = 4)
        )
        val sales = listOf(
            Sale(id = 1, productId = 1, productName = "نشط", qty = 1, unitPrice = 20.0, unitCost = 10.0, amount = 20.0, date = dayStart + 100)
        )

        val report = DailyInsightEngine.build(products, sales, emptyList(), emptyList(), emptyList(), dayStart, dayEnd)

        assertEquals(1, report.deadStockCount)
        assertEquals(120.0, report.deadStockValue, 0.001)
    }

    @Test
    fun negativeNetProfitProducesLossAlert() {
        val expenses = listOf(Expense(id = 1, title = "إيجار", amount = 500.0, date = dayStart + 100))

        val report = DailyInsightEngine.build(emptyList(), emptyList(), expenses, emptyList(), emptyList(), dayStart, dayEnd)

        assertEquals(-500.0, report.todayNetProfit, 0.001)
        assertTrue(report.highlights.any { it.tone == InsightTone.ALERT })
    }

    @Test
    fun emptyDataProducesZeroedInsightSafely() {
        val report = DailyInsightEngine.build(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), dayStart, dayEnd)

        assertEquals(0.0, report.todaySalesRevenue, 0.001)
        assertEquals(0.0, report.inventoryCostValue, 0.001)
        assertEquals(0, report.deadStockCount)
        assertTrue(report.highlights.any { it.tone == InsightTone.INFO })
    }
}
