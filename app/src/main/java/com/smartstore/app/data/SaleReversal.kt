package com.smartstore.app.data

/** نص الملاحظة المعروض للسطر العكسي (للعرض فقط؛ المنطق يعتمد على cancelsSaleId). */
internal fun cancelMarkFor(saleId: Long): String = "إلغاء#$saleId"

/** السطر العكسي الذي يلغي بيعاً: يعكس الكمية والمبلغ والدين ويرتبط بالبيع الأصلي. */
internal fun reversalOf(original: Sale, now: Long): Sale = Sale(
    productId = original.productId,
    productName = original.productName,
    qty = -original.qty,
    unitPrice = original.unitPrice,
    unitCost = original.unitCost,
    amount = -original.amount,
    note = cancelMarkFor(original.id),
    cancelsSaleId = original.id,
    date = now,
    financialYearId = original.financialYearId,
    customerId = original.customerId,
    customerName = original.customerName,
    debtPart = -original.debtPart,
    invoiceNo = original.invoiceNo
)

/** معرّفات البيوع الملغاة في قائمة بيوع السنة. */
internal fun cancelledSaleIds(all: List<Sale>): Set<Long> =
    all.mapNotNull { it.cancelsSaleId }.toSet()
