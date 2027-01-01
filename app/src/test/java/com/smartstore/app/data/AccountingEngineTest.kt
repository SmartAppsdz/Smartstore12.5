package com.smartstore.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountingEngineTest {

    @Test
    fun buildsBalancedPnlCashFlowAndBalanceSheet() {
        val products = listOf(Product(id = 1, name = "قهوة", cost = 40.0, price = 100.0, qty = 5)) // inv = 200
        val sales = listOf(Sale(id = 1, productId = 1, productName = "قهوة", qty = 2, unitPrice = 100.0, unitCost = 40.0, amount = 200.0, date = 1000L))
        val expenses = listOf(
            Expense(id = 1, title = "إيجار المحل", category = "ثابت", amount = 50.0),
            Expense(id = 2, title = "تغليف وشحن", category = "متغير", amount = 20.0)
        )
        val cash = listOf(
            CashEntry(id = 1, date = 1L, type = "OPENING", label = "رصيد افتتاحي", amount = 1000.0),
            CashEntry(id = 2, date = 2L, type = "SALE", label = "بيع", amount = 150.0),
            CashEntry(id = 3, date = 3L, type = "EXPENSE", label = "مصاريف", amount = -70.0)
        )
        val customers = listOf(Customer(id = 1, name = "علي", debt = 50.0))
        val suppliers = listOf(Supplier(id = 1, name = "مورد", debt = 100.0))

        val r = AccountingEngine.buildReport(products, sales, expenses, cash, customers, suppliers)

        // P&L
        assertEquals(200.0, r.profitAndLoss.revenue, 0.001)
        assertEquals(80.0, r.profitAndLoss.costOfGoodsSold, 0.001)
        assertEquals(120.0, r.profitAndLoss.grossProfit, 0.001)
        assertEquals(50.0, r.profitAndLoss.fixedExpenses, 0.001)
        assertEquals(20.0, r.profitAndLoss.variableExpenses, 0.001)
        assertEquals(50.0, r.profitAndLoss.netProfit, 0.001)

        // Cash Flow
        assertEquals(1000.0, r.cashFlow.openingBalance, 0.001)
        assertEquals(150.0, r.cashFlow.cashInflows, 0.001)
        assertEquals(70.0, r.cashFlow.cashOutflows, 0.001)
        assertEquals(1080.0, r.cashFlow.closingBalance, 0.001)

        // Balance Sheet: Cash(1080) + Inv(200) + Rec(50) = 1330; Liab(100); Equity(1230)
        assertEquals(1330.0, r.balanceSheet.totalAssets, 0.001)
        assertEquals(100.0, r.balanceSheet.totalLiabilities, 0.001)
        assertEquals(1230.0, r.balanceSheet.equity, 0.001)
        assertTrue(r.balanceSheet.isBalanced())
    }

    @Test
    fun reversalRowsCancelOutPnlRevenueAndCogs() {
        val original = Sale(id = 1, productId = 1, productName = "قلم", qty = 2, unitPrice = 50.0, unitCost = 20.0, amount = 100.0, date = 1000L)
        val reversal = reversalOf(original, now = 2L)

        val r = AccountingEngine.buildReport(emptyList(), listOf(original, reversal), emptyList(), emptyList(), emptyList(), emptyList())

        assertEquals(0.0, r.profitAndLoss.revenue, 0.001)
        assertEquals(0.0, r.profitAndLoss.costOfGoodsSold, 0.001)
        assertEquals(0.0, r.profitAndLoss.netProfit, 0.001)
        assertTrue(r.balanceSheet.isBalanced())
    }

    @Test
    fun reconcilesCashCorrectlyForBalancedShortageAndSurplus() {
        assertEquals(ReconciliationStatus.BALANCED, AccountingEngine.reconcileCash(500.0, 500.0).status)
        val shortage = AccountingEngine.reconcileCash(500.0, 470.0)
        assertEquals(ReconciliationStatus.SHORTAGE, shortage.status)
        assertEquals(-30.0, shortage.variance, 0.001)
        val surplus = AccountingEngine.reconcileCash(500.0, 525.0)
        assertEquals(ReconciliationStatus.SURPLUS, surplus.status)
        assertEquals(25.0, surplus.variance, 0.001)
    }
}
