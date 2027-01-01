package com.smartstore.app.data

/** نوع الخصم في نقطة البيع: نسبة مئوية أو مبلغ ثابت. */
enum class DiscountType { PERCENT, FIXED }

data class DiscountSpec(
    val type: DiscountType,
    val value: Double
) {
    /** يحسب مبلغ الخصم الفعلي ويمنع القيم السالبة أو التي تتجاوز المجموع. */
    fun amountOn(base: Double): Double {
        require(base >= 0.0) { "المبلغ الأساسي لا يمكن أن يكون سالباً" }
        require(value >= 0.0) { "قيمة الخصم لا يمكن أن تكون سالبة" }
        val raw = when (type) {
            DiscountType.PERCENT -> {
                require(value <= 100.0) { "نسبة الخصم لا يمكن أن تتجاوز 100%" }
                base * (value / 100.0)
            }
            DiscountType.FIXED -> {
                require(value <= base + 0.009) { "مبلغ الخصم يتجاوز قيمة البند أو الفاتورة" }
                value
            }
        }
        return round2(raw.coerceAtMost(base))
    }

    fun noteLabel(): String = when (type) {
        DiscountType.PERCENT -> "${value}%"
        DiscountType.FIXED -> "${round2(value)}"
    }
}

data class DiscountedInvoiceResult(
    val grossSubtotal: Double,
    val lineDiscountsTotal: Double,
    val invoiceDiscount: Double,
    val netTotal: Double,
    val summaryNote: String
)

/**
 * يحسب صافي الفاتورة بعد خصومات البنود وخصم الفاتورة الكلي.
 */
fun applyInvoiceDiscounts(
    lines: List<InvoiceLine>,
    lineDiscounts: Map<Int, DiscountSpec> = emptyMap(),
    invoiceDiscount: DiscountSpec? = null
): DiscountedInvoiceResult {
    val gross = round2(lines.sumOf { it.qty * it.unitPrice })
    var totalLineDisc = 0.0
    lines.forEachIndexed { idx, line ->
        val spec = lineDiscounts[idx]
        if (spec != null) {
            totalLineDisc += spec.amountOn(line.qty * line.unitPrice)
        }
    }
    totalLineDisc = round2(totalLineDisc)
    val afterLines = round2((gross - totalLineDisc).coerceAtLeast(0.0))
    val invDisc = invoiceDiscount?.amountOn(afterLines) ?: 0.0
    val net = round2((afterLines - invDisc).coerceAtLeast(0.0))

    val parts = mutableListOf<String>()
    if (totalLineDisc > 0.0) parts += "بنود=$totalLineDisc"
    if (invDisc > 0.0) parts += "فاتورة=$invDisc"
    val note = if (parts.isEmpty()) "" else "[خصم: ${parts.joinToString(" | ")}]"
    return DiscountedInvoiceResult(
        grossSubtotal = gross,
        lineDiscountsTotal = totalLineDisc,
        invoiceDiscount = invDisc,
        netTotal = net,
        summaryNote = note
    )
}

/**
 * يوزّع الخصم الكلي تناسبياً على أسعار وحدات البنود بحيث يطابق مجموع البنود المحفوظة
 * [discount.netTotal] بدقة دون أي تغيير في مخطط قاعدة البيانات.
 * هكذا تنعكس الخصومات فعلياً في الإيراد والصندوق والربح والديون.
 */
fun allocateDiscountToLines(
    lines: List<InvoiceLine>,
    discount: DiscountedInvoiceResult
): List<InvoiceLine> {
    if (lines.isEmpty() || discount.grossSubtotal <= 0.0 || discount.netTotal >= discount.grossSubtotal) {
        return lines
    }
    val ratio = (discount.netTotal / discount.grossSubtotal).coerceIn(0.0, 1.0)
    var remaining = discount.netTotal
    return lines.mapIndexed { idx, line ->
        if (line.qty <= 0) {
            line
        } else if (idx == lines.lastIndex) {
            val finalUnit = round2((remaining / line.qty).coerceAtLeast(0.0))
            line.copy(unitPrice = finalUnit)
        } else {
            val targetLineTotal = round2((line.qty * line.unitPrice) * ratio).coerceAtMost(remaining)
            remaining = round2((remaining - targetLineTotal).coerceAtLeast(0.0))
            line.copy(unitPrice = round2(targetLineTotal / line.qty))
        }
    }
}

/** أداء كل بائع بناءً على وسم `[بائع: name]` داخل الملاحظة أو تجميع المبيعات. */
data class SellerStats(
    val sellerName: String,
    val lineCount: Int,
    val netRevenue: Double,
    val netProfit: Double,
    val averageTicket: Double
)

fun buildSellerStats(sales: List<Sale>): List<SellerStats> {
    val regex = Regex("""\[بائع:\s*([^\]]+)\]""")
    return sales
        .groupBy { s -> regex.find(s.note)?.groupValues?.getOrNull(1)?.trim().orEmpty().ifEmpty { "غير محدد" } }
        .map { (name, rows) ->
            val rev = round2(rows.sumOf { it.amount })
            val prof = round2(rows.sumOf { it.amount - (it.qty * it.unitCost) })
            val positiveCount = rows.count { it.qty > 0 }.coerceAtLeast(1)
            SellerStats(
                sellerName = name,
                lineCount = rows.count { it.qty > 0 },
                netRevenue = rev,
                netProfit = prof,
                averageTicket = round2(rev / positiveCount)
            )
        }
        .sortedByDescending { it.netRevenue }
}
