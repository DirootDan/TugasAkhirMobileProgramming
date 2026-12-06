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
}
