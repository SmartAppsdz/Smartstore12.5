package com.smartstore.app.data

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * تفصيل الدفع المقسّم لعملية بيع واحدة:
 * نقداً + بطاقة + تحويل = المدفوع (paid)، والباقي دين على الزبون (debt).
 */
data class PaymentBreakdown(
    val total: Double,
    val cash: Double,
    val card: Double,
    val transfer: Double,
    val debt: Double
) {
    val paid: Double get() = round2(cash + card + transfer)

    fun isBalanced(): Boolean = abs((paid + debt) - round2(total)) < 0.01

    /** ملخص نصي قصير يُلحَق بملاحظة الفاتورة لتوثيق طرق الدفع دون تغيير مخطط قاعدة البيانات. */
    fun summaryNote(): String {
        val parts = mutableListOf<String>()
        if (cash > 0.0) parts += "نقد=${fmt(cash)}"
        if (card > 0.0) parts += "بطاقة=${fmt(card)}"
        if (transfer > 0.0) parts += "تحويل=${fmt(transfer)}"
        if (debt > 0.0) parts += "دين=${fmt(debt)}"
        return if (parts.isEmpty()) "" else "[دفع: ${parts.joinToString(" | ")}]"
    }

    private fun fmt(v: Double): String {
        val r = round2(v)
        return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
    }
}

internal fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

/**
 * يحسب تفصيل الدفع المقسّم ويتحقق من عدم وجود مبالغ سالبة أو دفع يفوق الإجمالي.
 */
fun computeSplitPayment(
    total: Double,
    cash: Double,
    card: Double = 0.0,
    transfer: Double = 0.0
): PaymentBreakdown {
    require(total >= 0.0) { "الإجمالي لا يمكن أن يكون سالباً" }
    require(cash >= 0.0 && card >= 0.0 && transfer >= 0.0) { "مبالغ الدفع لا يمكن أن تكون سالبة" }
    val cleanTotal = round2(total)
    val cleanCash = round2(cash)
    val cleanCard = round2(card)
    val cleanTransfer = round2(transfer)
    val paid = round2(cleanCash + cleanCard + cleanTransfer)
    require(paid <= cleanTotal + 0.009) { "مجموع الدفعات يتجاوز إجمالي الفاتورة" }
    val debt = (cleanTotal - paid).coerceAtLeast(0.0).let(::round2)
    return PaymentBreakdown(
        total = cleanTotal,
        cash = cleanCash,
        card = cleanCard,
        transfer = cleanTransfer,
        debt = debt
    )
}

/** فاتورة معلّقة في نقطة البيع لاسترجاعها لاحقاً. */
data class HeldCart(
    val id: Long,
    val label: String,
    val lines: List<InvoiceLine>,
    val customerId: Long? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val total: Double get() = round2(lines.sumOf { it.qty * it.unitPrice })
}

/** ترميز قائمة الفواتير المعلّقة إلى JSON للحفظ أو الاختبار. */
fun encodeHeldCarts(carts: List<HeldCart>): String {
    val arr = JSONArray()
    carts.forEach { cart ->
        val linesArr = JSONArray()
        cart.lines.forEach { l ->
            linesArr.put(
                JSONObject()
                    .put("productId", l.productId)
                    .put("productName", l.productName)
                    .put("qty", l.qty)
                    .put("unitPrice", l.unitPrice)
            )
        }
        arr.put(
            JSONObject()
                .put("id", cart.id)
                .put("label", cart.label)
                .put("customerId", cart.customerId ?: JSONObject.NULL)
                .put("note", cart.note)
                .put("createdAt", cart.createdAt)
                .put("lines", linesArr)
        )
    }
    return arr.toString()
}

/** فك ترميز الفواتير المعلّقة من JSON بشكل آمن. */
fun decodeHeldCarts(json: String): List<HeldCart> {
    if (json.isBlank()) return emptyList()
    val arr = JSONArray(json)
    return List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        val linesArr = o.optJSONArray("lines") ?: JSONArray()
        val lines = List(linesArr.length()) { j ->
            val lo = linesArr.getJSONObject(j)
            InvoiceLine(
                productId = lo.getLong("productId"),
                productName = lo.getString("productName"),
                qty = lo.getInt("qty"),
                unitPrice = lo.getDouble("unitPrice")
            )
        }
        HeldCart(
            id = o.getLong("id"),
            label = o.optString("label", "#${o.getLong("id")}"),
            lines = lines,
            customerId = if (!o.has("customerId") || o.isNull("customerId")) null else o.optLong("customerId"),
            note = o.optString("note", ""),
            createdAt = o.optLong("createdAt", 0L)
        )
    }
}
