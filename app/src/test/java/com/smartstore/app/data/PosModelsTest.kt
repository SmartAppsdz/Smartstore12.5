package com.smartstore.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PosModelsTest {

    @Test
    fun fullCashSplitProducesZeroDebt() {
        val b = computeSplitPayment(total = 100.0, cash = 100.0)
        assertEquals(100.0, b.paid, 0.001)
        assertEquals(0.0, b.debt, 0.001)
        assertTrue(b.isBalanced())
    }

    @Test
    fun mixedCashCardTransferAndDebtCalculatesCorrectly() {
        val b = computeSplitPayment(total = 250.0, cash = 100.0, card = 70.0, transfer = 30.0)
        assertEquals(200.0, b.paid, 0.001)
        assertEquals(50.0, b.debt, 0.001)
        assertTrue(b.isBalanced())
        assertTrue(b.summaryNote().contains("نقد=100"))
        assertTrue(b.summaryNote().contains("بطاقة=70"))
        assertTrue(b.summaryNote().contains("تحويل=30"))
        assertTrue(b.summaryNote().contains("دين=50"))
    }

    @Test
    fun overpaymentIsRejected() {
        val error = runCatching { computeSplitPayment(total = 100.0, cash = 60.0, card = 50.0) }.exceptionOrNull()
        assertNotNull(error)
    }

    @Test
    fun negativePaymentIsRejected() {
        val error = runCatching { computeSplitPayment(total = 100.0, cash = -10.0) }.exceptionOrNull()
        assertNotNull(error)
    }

    @Test
    fun heldCartEncodeDecodeRoundTrip() {
        val carts = listOf(
            HeldCart(
                id = 1L,
                label = "زبون 1",
                lines = listOf(InvoiceLine(10L, "قلم", 2, 25.0), InvoiceLine(11L, "دفتر", 1, 50.0)),
                customerId = 7L,
                note = "انتظار دقيقة",
                createdAt = 123456L
            )
        )
        val decoded = decodeHeldCarts(encodeHeldCarts(carts))
        assertEquals(1, decoded.size)
        assertEquals(100.0, decoded.first().total, 0.001)
        assertEquals(7L, decoded.first().customerId)
        assertEquals(2, decoded.first().lines.size)
        assertEquals("انتظار دقيقة", decoded.first().note)
    }

    @Test
    fun blankHeldCartJsonDecodesAsEmpty() {
        assertTrue(decodeHeldCarts("").isEmpty())
    }
}
