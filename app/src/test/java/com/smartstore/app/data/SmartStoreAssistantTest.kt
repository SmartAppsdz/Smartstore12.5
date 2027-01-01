package com.smartstore.app.data

import org.junit.Assert.assertTrue
import org.junit.Test

class SmartStoreAssistantTest {

    private val insight = DailyInsightReport(
        todaySalesRevenue = 300.0,
        todayGrossProfit = 150.0,
        todayExpenses = 50.0,
        todayNetProfit = 100.0,
        todayNetCash = 250.0,
        inventoryCostValue = 1000.0,
        inventoryRetailValue = 1800.0,
        potentialInventoryMargin = 800.0,
        lowStockCount = 2,
        deadStockCount = 3,
        deadStockValue = 400.0,
        outstandingCustomerDebt = 120.0,
        topProfitProductName = "قهوة",
        topProfitProductAmount = 90.0,
        highVolumeLowMargin = listOf(LowMarginHit("سكر", 900.0, 45.0, 5.0)),
        highlights = emptyList()
    )

    private val accounting = UnifiedAccountingReport(
        profitAndLoss = ProfitAndLossStatement(300.0, 150.0, 150.0, 50.0, 30.0, 20.0, 50.0, 100.0),
        cashFlow = CashFlowStatement(500.0, 300.0, 50.0, 250.0, 750.0),
        balanceSheet = BalanceSheetStatement(750.0, 1000.0, 120.0, 1870.0, 200.0, 200.0, 1670.0)
    )

    private val sellers = listOf(SellerStats("أحمد", 4, 240.0, 110.0, 60.0))

    @Test
    fun answersProfitQuestion() {
        val reply = SmartStoreAssistant.answer("كم ربح اليوم؟", insight, accounting, sellers)
        assertTrue(reply.contains("100"))
        assertTrue(reply.contains("قهوة"))
    }

    @Test
    fun answersExpensesWithFixedAndVariableBreakdown() {
        val reply = SmartStoreAssistant.answer("ما هي المصاريف؟", insight, accounting, sellers)
        assertTrue(reply.contains("30"))
        assertTrue(reply.contains("20"))
    }

    @Test
    fun answersDeadStockQuestion() {
        val reply = SmartStoreAssistant.answer("هل يوجد مخزون راكد؟", insight, accounting, sellers)
        assertTrue(reply.contains("3"))
        assertTrue(reply.contains("400"))
    }

    @Test
    fun answersBestSellerQuestion() {
        val reply = SmartStoreAssistant.answer("من هو أفضل بائع؟", insight, accounting, sellers)
        assertTrue(reply.contains("أحمد"))
        assertTrue(reply.contains("240"))
    }

    @Test
    fun unknownQuestionReturnsReadOnlyHelpMessage() {
        val reply = SmartStoreAssistant.answer("احذف الفاتورة", insight, accounting, sellers)
        assertTrue(reply.contains("للقراءة فقط"))
    }
}
