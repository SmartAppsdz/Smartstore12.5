package com.smartstore.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PosDiscountEngineTest {

    @Test
    fun appliesLineAndInvoiceDiscountsAccurately() {
        val lines = listOf(
            InvoiceLine(1L, "قهوة", 2, 100.0), // 200
            InvoiceLine(2L, "شاي", 1, 100.0)   // 100
        )
        val res = applyInvoiceDiscounts(
            lines = lines,
            lineDiscounts = mapOf(0 to DiscountSpec(DiscountType.PERCENT, 10.0)), // -20
            invoiceDiscount = DiscountSpec(DiscountType.FIXED, 30.0)              // -30
        )
        assertEquals(300.0, res.grossSubtotal, 0.001)
        assertEquals(20.0, res.lineDiscountsTotal, 0.001)
        assertEquals(30.0, res.invoiceDiscount, 0.001)
        assertEquals(250.0, res.netTotal, 0.001)
        assertTrue(res.summaryNote.contains("بنود=20.0"))
        assertTrue(res.summaryNote.contains("فاتورة=30.0"))
    }

    @Test
    fun percentOver100IsRejected() {
        val error = runCatching { DiscountSpec(DiscountType.PERCENT, 120.0).amountOn(100.0) }.exceptionOrNull()
        assertNotNull(error)
    }

    @Test
    fun fixedDiscountExceedingBaseIsRejected() {
        val error = runCatching { DiscountSpec(DiscountType.FIXED, 150.0).amountOn(100.0) }.exceptionOrNull()
        assertNotNull(error)
    }

    @Test
    fun aggregatesSellerPerformanceFromSales() {
        val sales = listOf(
            Sale(id = 1, productId = 1, productName = "قلم", qty = 2, unitPrice = 50.0, unitCost = 20.0, amount = 100.0, note = "[بائع: أحمد]", date = 1000L),
            Sale(id = 2, productId = 2, productName = "دفتر", qty = 1, unitPrice = 80.0, unitCost = 30.0, amount = 80.0, note = "[بائع: أحمد]", date = 2000L),
            Sale(id = 3, productId = 1, productName = "قلم", qty = 1, unitPrice = 50.0, unitCost = 20.0, amount = 50.0, note = "[بائع: سارة]", date = 3000L)
        )
        val stats = buildSellerStats(sales)
        assertEquals(2, stats.size)
        assertEquals("أحمد", stats.first().sellerName)
        assertEquals(180.0, stats.first().netRevenue, 0.001)
        assertEquals(110.0, stats.first().netProfit, 0.001)
        assertEquals(90.0, stats.first().averageTicket, 0.001)
    }

    @Test
    fun allocatesInvoiceDiscountProportionallyToSavedLines() {
        val lines = listOf(
            InvoiceLine(1L, "قهوة", 2, 100.0), // 200
            InvoiceLine(2L, "شاي", 1, 100.0)   // 100
        )
        val disc = applyInvoiceDiscounts(lines, invoiceDiscount = DiscountSpec(DiscountType.FIXED, 30.0)) // net 270
        val allocated = allocateDiscountToLines(lines, disc)

        assertEquals(270.0, allocated.sumOf { it.qty * it.unitPrice }, 0.01)
        assertEquals(90.0, allocated[0].unitPrice, 0.01)
        assertEquals(90.0, allocated[1].unitPrice, 0.01)
    }

    @Test
    fun zeroDiscountLeavesLinesUntouched() {
        val lines = listOf(InvoiceLine(1L, "قلم", 2, 25.0))
        val disc = applyInvoiceDiscounts(lines)
        val allocated = allocateDiscountToLines(lines, disc)

        assertEquals(25.0, allocated.first().unitPrice, 0.001)
    }
}
