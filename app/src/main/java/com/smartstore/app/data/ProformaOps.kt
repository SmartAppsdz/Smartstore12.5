package com.smartstore.app.data

import com.smartstore.app.AppStrings
import com.smartstore.app.R

/** عمليات عروض الأسعار (Proforma) المستخرجة من SplitStoreRepository لتسهيل الصيانة. */
internal suspend fun createProformaOp(
    session: YearDataSession,
    lines: List<InvoiceLine>,
    customer: Customer?,
    note: String,
    validDays: Int = 15
): Long {
    require(lines.isNotEmpty()) { AppStrings.s(R.string.err_invoice_empty_sale) }
    lines.forEach { require(it.qty > 0) { AppStrings.s(R.string.err_qty_positive) } }
    val now = System.currentTimeMillis()
    return session.writeProformas {
        val number = "PRO-" + String.format("%04d", countForYear(session.yearId) + 1)
        val id = insert(
            Proforma(
                financialYearId = session.yearId,
                number = number,
                customerId = customer?.id,
                customerName = customer?.name ?: "",
                date = now,
                validUntil = now + validDays * 86_400_000L,
                status = ProformaStatus.DRAFT,
                note = note
            )
        )
        insertLines(lines.map {
            ProformaLine(
                proformaId = id,
                productId = it.productId,
                productName = it.productName,
                qty = it.qty,
                unitPrice = it.unitPrice
            )
        })
        id
    }
}

internal suspend fun convertProformaOp(
    session: YearDataSession,
    proformaId: Long,
    paid: Double? = null,
    recordBatch: suspend (List<InvoiceLine>, String, Customer?, Double?, Boolean) -> Unit
) {
    val pro = session.readProformas { byId(proformaId) } ?: error("عرض السعر غير موجود")
    require(pro.status == ProformaStatus.DRAFT) { "لا يمكن تحويل عرض سعر حالته ${pro.status}" }
    val lines = session.readProformas { lines(proformaId) }
        .map { InvoiceLine(it.productId, it.productName, it.qty, it.unitPrice) }
    val customerId = pro.customerId
    val customer = if (customerId != null) session.read { customer(customerId) } else null
    recordBatch(lines, "من عرض السعر ${pro.number}", customer, paid, true)
    session.writeProformas {
        byId(proformaId)?.let { update(it.copy(status = ProformaStatus.CONVERTED, convertedAt = System.currentTimeMillis())) }
    }
}

internal suspend fun cancelProformaOp(session: YearDataSession, proformaId: Long) {
    session.writeProformas {
        val pro = byId(proformaId) ?: error("عرض السعر غير موجود")
        require(pro.status == ProformaStatus.DRAFT) { "لا يمكن إلغاء عرض سعر حالته ${pro.status}" }
        update(pro.copy(status = ProformaStatus.CANCELLED))
    }
}
