package com.smartstore.app.data

import kotlin.math.abs

data class ProfitAndLossStatement(
    val revenue: Double,
    val costOfGoodsSold: Double,
    val grossProfit: Double,
    val grossMarginPercent: Double,
    val fixedExpenses: Double,
    val variableExpenses: Double,
    val totalExpenses: Double,
    val netProfit: Double
)

data class CashFlowStatement(
    val openingBalance: Double,
    val cashInflows: Double,
    val cashOutflows: Double,
    val netMovement: Double,
    val closingBalance: Double
)

data class BalanceSheetStatement(
    val cashAsset: Double,
    val inventoryAssetAtCost: Double,
    val customerReceivables: Double,
    val totalAssets: Double,
    val supplierPayables: Double,
    val totalLiabilities: Double,
    val equity: Double
) {
    /** معادلة المحاسبة الأساسية: الأصول == الالتزامات + حقوق الملكية. */
    fun isBalanced(): Boolean = abs(totalAssets - (totalLiabilities + equity)) < 0.01
}

enum class ReconciliationStatus { BALANCED, SHORTAGE, SURPLUS }

data class CashReconciliation(
    val expectedCash: Double,
    val countedCash: Double,
    val variance: Double,
    val status: ReconciliationStatus
)

data class UnifiedAccountingReport(
    val profitAndLoss: ProfitAndLossStatement,
    val cashFlow: CashFlowStatement,
    val balanceSheet: BalanceSheetStatement
)

/**
 * محرك محاسبي موحّد ومبسّط يستمد جميع القوائم المالية من نفس سجلات التطبيق الفعلية:
 * المبيعات (صافية بعد الأسطر العكسية)، المشتريات، المصاريف، الصندوق، المخزون، وذمم الزبائن والموردين.
 */
object AccountingEngine {

    private val fixedExpenseKeywords = listOf(
        "إيجار", "ايجار", "راتب", "رواتب", "تأمين", "اشتراك", "إنترنت", "انترنت",
        "loyer", "salaire", "assurance", "abonnement", "rent", "salary", "insurance"
    )

    fun isFixedExpense(expense: Expense): Boolean {
        val text = "${expense.category} ${expense.title}".lowercase()
        return fixedExpenseKeywords.any { text.contains(it.lowercase()) }
    }

    fun buildReport(
        products: List<Product>,
        sales: List<Sale>,
        expenses: List<Expense>,
        cashEntries: List<CashEntry>,
        customers: List<Customer>,
        suppliers: List<Supplier>
    ): UnifiedAccountingReport {
        // 1. قائمة الأرباح والخسائر (P&L)
        val revenue = round2(sales.sumOf { it.amount })
        val cogs = round2(sales.sumOf { it.qty * it.unitCost })
        val grossProfit = round2(revenue - cogs)
        val grossMargin = if (revenue > 0.0) round2((grossProfit / revenue) * 100.0) else 0.0

        val fixedExp = round2(expenses.filter(::isFixedExpense).sumOf { it.amount })
        val variableExp = round2(expenses.filterNot(::isFixedExpense).sumOf { it.amount })
        val totalExp = round2(fixedExp + variableExp)
        val netProfit = round2(grossProfit - totalExp)

        val pnl = ProfitAndLossStatement(
            revenue = revenue,
            costOfGoodsSold = cogs,
            grossProfit = grossProfit,
            grossMarginPercent = grossMargin,
            fixedExpenses = fixedExp,
            variableExpenses = variableExp,
            totalExpenses = totalExp,
            netProfit = netProfit
        )

        // 2. قائمة التدفق النقدي (Cash Flow)
        val opening = round2(cashEntries.filter { it.type == "OPENING" }.sumOf { it.amount })
        val operational = cashEntries.filter { it.type != "OPENING" }
        val inflows = round2(operational.filter { it.amount > 0.0 }.sumOf { it.amount })
        val outflows = round2(operational.filter { it.amount < 0.0 }.sumOf { -it.amount })
        val netMove = round2(inflows - outflows)
        val closing = round2(opening + netMove)

        val cashFlow = CashFlowStatement(
            openingBalance = opening,
            cashInflows = inflows,
            cashOutflows = outflows,
            netMovement = netMove,
            closingBalance = closing
        )

        // 3. الميزانية العمومية المبسّطة (Balance Sheet)
        val invCost = round2(products.sumOf { it.qty.coerceAtLeast(0) * it.cost.coerceAtLeast(0.0) })
        val receivables = round2(customers.sumOf { it.debt.coerceAtLeast(0.0) })
        val totalAssets = round2(closing + invCost + receivables)
        val payables = round2(suppliers.sumOf { it.debt.coerceAtLeast(0.0) })
        val equity = round2(totalAssets - payables)

        val balanceSheet = BalanceSheetStatement(
            cashAsset = closing,
            inventoryAssetAtCost = invCost,
            customerReceivables = receivables,
            totalAssets = totalAssets,
            supplierPayables = payables,
            totalLiabilities = payables,
            equity = equity
        )

        return UnifiedAccountingReport(pnl, cashFlow, balanceSheet)
    }

    fun reconcileCash(expectedCash: Double, countedCash: Double): CashReconciliation {
        val exp = round2(expectedCash)
        val cnt = round2(countedCash)
        val variance = round2(cnt - exp)
        val status = when {
            abs(variance) < 0.01 -> ReconciliationStatus.BALANCED
            variance < 0.0 -> ReconciliationStatus.SHORTAGE
            else -> ReconciliationStatus.SURPLUS
        }
        return CashReconciliation(exp, cnt, variance, status)
    }
}
