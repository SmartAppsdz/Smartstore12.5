package com.smartstore.app.data

/**
 * مساعد SmartStore الذكي (قراءة فقط — Offline).
 * يعتمد حصراً على مخرجات [DailyInsightReport] و[UnifiedAccountingReport] و[SellerStats].
 * لا يمتلك أي صلاحية لتنفيذ عمليات مالية أو تعديل أو حذف أي بيانات.
 */
object SmartStoreAssistant {

    fun answer(
        question: String,
        insight: DailyInsightReport,
        accounting: UnifiedAccountingReport,
        sellers: List<SellerStats>,
        formatMoney: (Double) -> String = { v -> round2(v).toString() }
    ): String {
        val q = question.trim().lowercase()
        return when {
            q.contains("ربح") || q.contains("خسر") || q.contains("profit") || q.contains("bénéfice") -> {
                val top = insight.topProfitProductName?.let { " | أعلى منتج ربحاً اليوم: $it (${formatMoney(insight.topProfitProductAmount)})" }.orEmpty()
                "صافي ربح اليوم: ${formatMoney(insight.todayNetProfit)} (مبيعات ${formatMoney(insight.todaySalesRevenue)} − مصاريف ${formatMoney(insight.todayExpenses)}). إجمالي ربح الفترة: ${formatMoney(accounting.profitAndLoss.netProfit)}$top."
            }
            q.contains("مصروف") || q.contains("مصاريف") || q.contains("expense") || q.contains("charge") -> {
                "مصاريف اليوم: ${formatMoney(insight.todayExpenses)}. إجمالي مصاريف الفترة: ${formatMoney(accounting.profitAndLoss.totalExpenses)} (ثابتة: ${formatMoney(accounting.profitAndLoss.fixedExpenses)} | متغيرة: ${formatMoney(accounting.profitAndLoss.variableExpenses)})."
            }
            q.contains("صندوق") || q.contains("نقد") || q.contains("كاش") || q.contains("cash") || q.contains("caisse") -> {
                "صافي حركة الصندوق اليوم: ${formatMoney(insight.todayNetCash)}. الرصيد الختامي: ${formatMoney(accounting.cashFlow.closingBalance)} (داخل: ${formatMoney(accounting.cashFlow.cashInflows)} | خارج: ${formatMoney(accounting.cashFlow.cashOutflows)})."
            }
            q.contains("راكد") || q.contains("dead") || q.contains("stagnant") -> {
                if (insight.deadStockCount == 0) "لا يوجد مخزون راكد خلال آخر 30 يوماً."
                else "المخزون الراكد: ${insight.deadStockCount} منتج بقيمة تكلفة ${formatMoney(insight.deadStockValue)}."
            }
            q.contains("مخزون") || q.contains("نواقص") || q.contains("stock") -> {
                "تقييم المخزون بالتكلفة: ${formatMoney(insight.inventoryCostValue)} (قيمة البيع المتوقعة: ${formatMoney(insight.inventoryRetailValue)}). عدد النواقص: ${insight.lowStockCount}، والراكد: ${insight.deadStockCount}."
            }
            q.contains("دين") || q.contains("ديون") || q.contains("debt") || q.contains("crédit") -> {
                "ديون الزبائن المستحقة لك: ${formatMoney(accounting.balanceSheet.customerReceivables)}. ديون الموردين عليك: ${formatMoney(accounting.balanceSheet.supplierPayables)}."
            }
            q.contains("هامش") || q.contains("margin") || q.contains("marge") -> {
                if (insight.highVolumeLowMargin.isEmpty()) "لا توجد منتجات ذات مبيعات عالية وهامش ضعيف حالياً."
                else "منتجات مبيعاتها مرتفعة وهامشها ضعيف: " + insight.highVolumeLowMargin.joinToString("، ") { "${it.productName} (${it.marginPercent.toInt()}%)" } + "."
            }
            q.contains("بائع") || q.contains("موظف") || q.contains("كاشير") || q.contains("seller") || q.contains("vendeur") -> {
                val best = sellers.firstOrNull()
                if (best == null) "لا توجد مبيعات مسجلة لتقييم البائعين."
                else "أفضل بائع: ${best.sellerName} بإيراد ${formatMoney(best.netRevenue)} وصافي ربح ${formatMoney(best.netProfit)} (${best.lineCount} بند بيع)."
            }
            q.contains("ميزانية") || q.contains("أصول") || q.contains("ملكية") || q.contains("balance") -> {
                "الأصول: ${formatMoney(accounting.balanceSheet.totalAssets)} | الالتزامات: ${formatMoney(accounting.balanceSheet.totalLiabilities)} | حقوق الملكية: ${formatMoney(accounting.balanceSheet.equity)}."
            }
            else -> {
                "أنا مساعد SmartStore للقراءة فقط. يمكنك سؤالي عن: ربح اليوم، المصاريف، الصندوق، المخزون الراكد، الهامش الضعيف، الديون، الميزانية، أو أفضل بائع."
            }
        }
    }
}
