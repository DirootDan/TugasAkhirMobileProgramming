package com.restoran.pesanan.domain

import com.restoran.pesanan.data.model.PesananItemRequest
import com.restoran.pesanan.data.model.PesananSummary
import com.restoran.pesanan.data.model.StatistikHarian
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed class ValidationResult {
    data class Valid(val nomorMeja: Int, val items: List<PesananItemRequest>) : ValidationResult()
    data class Invalid(val message: String) : ValidationResult()
}

object OrderValidator {

    const val MIN_MEJA = 1
    const val MAX_MEJA = 999
    const val MIN_PORSI = 1
    const val MAX_PORSI = 999
    const val MIN_ITEMS = 1
    const val MAX_ITEMS = 50

    fun validateAndNormalizeOrder(
        nomorMejaInput: String,
        rawItems: List<PesananItemRequest>
    ): ValidationResult {
        val meja = nomorMejaInput.trim().toIntOrNull()
        if (meja == null || meja !in MIN_MEJA..MAX_MEJA) {
            return ValidationResult.Invalid("Nomor meja harus bilangan bulat 1–999.")
        }

        if (rawItems.isEmpty()) {
            return ValidationResult.Invalid("Pilih minimal 1 menu makanan.")
        }

        val merged = linkedMapOf<String, Int>()
        for (item in rawItems) {
            val kode = item.kodeMakanan.trim()
            if (kode.isEmpty()) {
                return ValidationResult.Invalid("Kode makanan tidak valid.")
            }
            if (item.jumlahPorsi < MIN_PORSI) {
                return ValidationResult.Invalid("Jumlah porsi untuk $kode harus minimal 1.")
            }
            val totalPorsi = (merged[kode] ?: 0) + item.jumlahPorsi
            if (totalPorsi > MAX_PORSI) {
                return ValidationResult.Invalid("Total porsi untuk $kode melebihi batas maksimal 999.")
            }
            merged[kode] = totalPorsi
        }

        if (merged.size !in MIN_ITEMS..MAX_ITEMS) {
            return ValidationResult.Invalid("Jumlah jenis makanan harus antara 1–50 item.")
        }

        val normalized = merged.entries
            .sortedBy { it.key }
            .map { PesananItemRequest(kodeMakanan = it.key, jumlahPorsi = it.value) }

        return ValidationResult.Valid(nomorMeja = meja, items = normalized)
    }

    fun allowedNextStatuses(currentStatus: String): List<String> = when (currentStatus) {
        "baru" -> listOf("diproses", "dibatalkan")
        "diproses" -> listOf("selesai")
        else -> emptyList()
    }

    fun computeDailyStats(
        tanggal: String,
        orders: List<PesananSummary>,
        finishedTotalsById: Map<String, Long>
    ): StatistikHarian {
        val uniqueOrders = LinkedHashMap<String, PesananSummary>()
        for (order in orders) {
            uniqueOrders.putIfAbsent(order.id, order)
        }

        var baru = 0
        var diproses = 0
        var selesai = 0
        var dibatalkan = 0
        var totalSelesai = 0L

        for (order in uniqueOrders.values) {
            when (order.status) {
                "baru" -> baru++
                "diproses" -> diproses++
                "selesai" -> {
                    selesai++
                    totalSelesai += finishedTotalsById[order.id] ?: 0L
                }
                "dibatalkan" -> dibatalkan++
            }
        }

        return StatistikHarian(
            tanggal = tanggal,
            totalPesanan = uniqueOrders.size,
            jumlahBaru = baru,
            jumlahDiproses = diproses,
            jumlahSelesai = selesai,
            jumlahDibatalkan = dibatalkan,
            totalRupiahSelesai = totalSelesai
        )
    }
}

object Formatters {
    private val rupiahFormat: NumberFormat = NumberFormat.getNumberInstance(Locale("in", "ID"))
    private val wibZone: ZoneId = ZoneId.of("Asia/Jakarta")
    private val wibDateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm 'WIB'", Locale("in", "ID"))

    fun rupiah(amount: Long): String = "Rp${rupiahFormat.format(amount)}"
    fun rupiah(amount: Int): String = rupiah(amount.toLong())

    fun formatTimestampWib(isoUtc: String): String {
        return try {
            Instant.parse(isoUtc).atZone(wibZone).format(wibDateTimeFormatter)
        } catch (_: Exception) {
            isoUtc
        }
    }
}
