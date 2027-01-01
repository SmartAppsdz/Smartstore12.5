package com.smartstore.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** قواعد الإلغاء النقية: لا تحتاج Android ولا قاعدة بيانات. */
class SaleReversalTest {

    private fun original(id: Long = 7L) = Sale(
        id = id,
        productId = 3L,
        productName = "قلم",
        qty = 2,
        unitPrice = 20.0,
        unitCost = 5.0,
        amount = 40.0,
        date = 1000L,
        financialYearId = 1L,
        customerId = 9L,
        customerName = "علي",
        debtPart = 15.0,
        invoiceNo = 4L
    )

    @Test
    fun reversalNegatesQuantityAmountAndDebt() {
        val r = reversalOf(original(), now = 2000L)

        assertEquals(-2, r.qty)
        assertEquals(-40.0, r.amount, 0.001)
        assertEquals(-15.0, r.debtPart, 0.001)
        assertEquals(2000L, r.date)
    }

    @Test
    fun reversalKeepsIdentityFieldsOfOriginal() {
        val r = reversalOf(original(), now = 2000L)

        assertEquals(3L, r.productId)
        assertEquals("قلم", r.productName)
        assertEquals(9L, r.customerId)
        assertEquals(1L, r.financialYearId)
        assertEquals(4L, r.invoiceNo)
    }

    @Test
    fun reversalLinksToOriginalSale() {
        val r = reversalOf(original(id = 7L), now = 2000L)

        assertEquals(7L, r.cancelsSaleId)
        assertEquals("إلغاء#7", r.note)
    }

    @Test
    fun cancelledIdsReadsOnlyTheLinkField() {
        val sale = original(id = 7L)
        val all = listOf(sale, reversalOf(sale, now = 2000L))

        assertEquals(setOf(7L), cancelledSaleIds(all))
    }

    @Test
    fun noncancelledSalesProduceNoCancelledIds() {
        // ملاحظة بنص "إلغاء#5" دون رابط لا تُعد إلغاءً: المنطق يعتمد على الحقل فقط.
        val spoofed = original(id = 5L).copy(note = "إلغاء#5")

        assertEquals(emptySet<Long>(), cancelledSaleIds(listOf(original(id = 5L), spoofed)))
        assertNull(original().cancelsSaleId)
    }
}
