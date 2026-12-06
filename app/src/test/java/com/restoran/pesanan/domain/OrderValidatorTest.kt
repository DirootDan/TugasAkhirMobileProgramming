package com.restoran.pesanan.domain

import com.restoran.pesanan.data.model.PesananItemRequest
import com.restoran.pesanan.data.model.PesananSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderValidatorTest {

    @Test
    fun `rejects invalid nomor meja outside 1-999`() {
        val items = listOf(PesananItemRequest("M01", 1))
        assertTrue(OrderValidator.validateAndNormalizeOrder("0", items) is ValidationResult.Invalid)
        assertTrue(OrderValidator.validateAndNormalizeOrder("1000", items) is ValidationResult.Invalid)
        assertTrue(OrderValidator.validateAndNormalizeOrder("abc", items) is ValidationResult.Invalid)
    }

    @Test
    fun `merges duplicate kode_makanan and validates max portion 999`() {
        val merged = OrderValidator.validateAndNormalizeOrder(
            "5",
            listOf(
                PesananItemRequest("M02", 2),
                PesananItemRequest("M01", 3),
                PesananItemRequest("M01", 4)
            )
        )
        assertTrue(merged is ValidationResult.Valid)
        val valid = merged as ValidationResult.Valid
        assertEquals(5, valid.nomorMeja)
        assertEquals(
            listOf(
                PesananItemRequest("M01", 7),
                PesananItemRequest("M02", 2)
            ),
            valid.items
        )

        val overflow = OrderValidator.validateAndNormalizeOrder(
            "5",
            listOf(
                PesananItemRequest("M01", 600),
                PesananItemRequest("M01", 400)
            )
        )
        assertTrue(overflow is ValidationResult.Invalid)
    }
}
