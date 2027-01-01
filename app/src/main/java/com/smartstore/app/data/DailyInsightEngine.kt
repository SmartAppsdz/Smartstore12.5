package com.smartstore.app.data

/** نوع التنبيه في التقرير اليومي الذكي لتلوين البطاقات في الواجهة. */
enum class InsightTone { PROFIT, WARNING, ALERT, INFO }

data class InsightHighlight(
    val tone: InsightTone,
    val title: String,
    val detail: String
)

data class LowMarginHit(
    val productName: String,
    val revenue: Double,
    val profit: Double,
    val marginPercent: Double
)

data class DailyInsightReport(
    val todaySalesRevenue: Double,
    val todayGrossProfit: Double,
    val todayExpenses: Double,
    val todayNetProfit: Double,
    val todayNetCash: Double,
    val inventoryCostValue: Double,
    val inventoryRetailValue: Double,
    val potentialInventoryMargin: Double,
    val lowStockCount: Int,
    val deadStockCount: Int,
    val deadStockValue: Double,
    val outstandingCustomerDebt: Double,
    val topProfitProductName: String?,
    val topProfitProductAmount: Double,
    val highVolumeLowMargin: List<LowMarginHit>,
    val highlights: List<InsightHighlight>
)

/**
 * محرك ذكاء أعمال محلي حتمي (Offline BI) يعمل دون إنترنت وبلا LLM.
 * يعتمد على صافي البيوع (بما فيها الأسطر العكسية السالبة) والمصاريف والصندوق والمخزون.
 */
object DailyInsightEngine {

    private const val DAY_MS = 86_400_000L

    fun build(
        products: List<Product>,
        sales: List<Sale>,
        expenses: List<Expense>,
        cashEntries: List<CashEntry>,
        customers: List<Customer>,
        dayStartMs: Long,
        dayEndMs: Long,
        lowMarginThresholdPercent: Double = 12.0,
        deadStockDays: Int = 30
    ): DailyInsightReport {
        val todaySales = sales.filter { it.date in dayStartMs..dayEndMs }
        val todayExp = expenses.filter { it.date in dayStartMs..dayEndMs }
        val todayCash = cashEntries.filter { it.date in dayStartMs..dayEndMs }

        val revenue = todaySales.sumOf { it.amount }
        val grossProfit = todaySales.sumOf { it.amount - (it.qty * it.unitCost) }
        val expTotal = todayExp.sumOf { it.amount }
        val netProfit = grossProfit - expTotal
        val netCash = todayCash.sumOf { it.amount }

        val invCost = products.sumOf { it.qty.coerceAtLeast(0) * it.cost.coerceAtLeast(0.0) }
        val invRetail = products.sumOf { it.qty.coerceAtLeast(0) * it.price.coerceAtLeast(0.0) }
        val potentialMargin = (invRetail - invCost).coerceAtLeast(0.0)
        val lowStock = products.count { it.qty <= it.minQty }

        val deadCutoff = dayEndMs - deadStockDays * DAY_MS
        val activeProductIds = sales
            .filter { it.date in deadCutoff..dayEndMs && it.productId != null }
            .groupBy { it.productId!! }
            .filterValues { rows -> rows.sumOf { it.qty } > 0 }
            .keys

        val deadProducts = products.filter { it.qty > 0 && it.id !in activeProductIds }
        val deadValue = deadProducts.sumOf { it.qty * it.cost.coerceAtLeast(0.0) }

        val customerDebt = customers.sumOf { it.debt.coerceAtLeast(0.0) }

        // تجميع الأرباح لكل منتج اليوم
        val todayByProduct = todaySales.groupBy { it.productName.ifBlank { "—" } }
            .mapValues { (_, list) ->
                val rev = list.sumOf { it.amount }
                val prof = list.sumOf { it.amount - (it.qty * it.unitCost) }
                rev to prof
            }
        val topProfitEntry = todayByProduct.maxByOrNull { it.value.second }?.takeIf { it.value.second > 0.0 }

        // المنتجات الأعلى مبيعاً والأقل هامشاً خلال نافذة التقرير (30 يوماً)
        val recentByProduct = sales
            .filter { it.date in deadCutoff..dayEndMs }
            .groupBy { it.productName.ifBlank { "—" } }
            .map { (name, list) ->
                val rev = list.sumOf { it.amount }
                val prof = list.sumOf { it.amount - (it.qty * it.unitCost) }
                val margin = if (rev > 0.0) (prof / rev) * 100.0 else 0.0
                LowMarginHit(name, rev, prof, margin)
            }
            .filter { it.revenue > 0.0 && it.marginPercent < lowMarginThresholdPercent }
            .sortedByDescending { it.revenue }
            .take(3)

        val highlights = buildList {
            if (todaySales.isEmpty() && todayExp.isEmpty()) {
                add(InsightHighlight(InsightTone.INFO, "لا توجد حركة مالية اليوم", "ستظهر هنا خلاصة أرباحك ومصاريفك فور تسجيل أول عملية بيع أو مصروف."))
            } else if (netProfit >= 0.0) {
                add(InsightHighlight(InsightTone.PROFIT, "يوم رابح", "حققت صافي ربح إيجابي بعد خصم مصاريف اليوم."))
            } else {
                add(InsightHighlight(InsightTone.ALERT, "تنبيه: صافي اليوم سالب", "مصاريف اليوم أو الإلغاءات تجاوزت إجمالي الربح."))
            }

            if (topProfitEntry != null) {
                add(
                    InsightHighlight(
                        InsightTone.PROFIT,
                        "أعلى منتج ربحاً اليوم",
                        topProfitEntry.key
                    )
                )
            }

            if (recentByProduct.isNotEmpty()) {
                val names = recentByProduct.joinToString("، ") { "${it.productName} (${it.marginPercent.toInt()}%)" }
                add(
                    InsightHighlight(
                        InsightTone.WARNING,
                        "مبيعات عالية بهامش ضعيف",
                        names
                    )
                )
            }

            if (deadProducts.isNotEmpty()) {
                add(
                    InsightHighlight(
                        InsightTone.WARNING,
                        "مخزون راكد (${deadProducts.size} منتج)",
                        "منتجات متوفرة بالمخزون دون صافي مبيعات خلال آخر $deadStockDays يوماً."
                    )
                )
            }

            if (lowStock > 0) {
                add(
                    InsightHighlight(
                        InsightTone.INFO,
                        "تنبيه نواقص (${lowStock} منتج)",
                        "منتجات وصلت إلى الحد الأدنى للكمية وتحتاج إعادة تموين."
                    )
                )
            }
        }

        return DailyInsightReport(
            todaySalesRevenue = round2(revenue),
            todayGrossProfit = round2(grossProfit),
            todayExpenses = round2(expTotal),
            todayNetProfit = round2(netProfit),
            todayNetCash = round2(netCash),
            inventoryCostValue = round2(invCost),
            inventoryRetailValue = round2(invRetail),
            potentialInventoryMargin = round2(potentialMargin),
            lowStockCount = lowStock,
            deadStockCount = deadProducts.size,
            deadStockValue = round2(deadValue),
            outstandingCustomerDebt = round2(customerDebt),
            topProfitProductName = topProfitEntry?.key,
            topProfitProductAmount = round2(topProfitEntry?.value?.second ?: 0.0),
            highVolumeLowMargin = recentByProduct,
            highlights = highlights
        )
    }
}
