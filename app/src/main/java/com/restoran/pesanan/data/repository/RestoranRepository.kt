package com.restoran.pesanan.data.repository

import com.google.gson.Gson
import com.restoran.pesanan.data.model.BuatPesananRequest
import com.restoran.pesanan.data.model.ErrorResponse
import com.restoran.pesanan.data.model.MenuItem
import com.restoran.pesanan.data.model.PesananDetail
import com.restoran.pesanan.data.model.PesananListResponse
import com.restoran.pesanan.data.model.PesananSummary
import com.restoran.pesanan.data.model.StatistikHarian
import com.restoran.pesanan.data.model.UpdateStatusRequest
import com.restoran.pesanan.data.remote.ApiClientFactory
import com.restoran.pesanan.data.remote.RestoranApiService
import com.restoran.pesanan.domain.OrderValidator
import retrofit2.Response
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

sealed class ApiResult<out T> {
    data class Success<T>(val data: T, val httpCode: Int) : ApiResult<T>()
    data class Error(val httpCode: Int?, val message: String) : ApiResult<Nothing>()
}

class RestoranRepository(
    private val serviceProvider: () -> RestoranApiService
) {
    constructor(apiClientFactory: ApiClientFactory) : this({ apiClientFactory.getService() })

    private val gson = Gson()
    private val logTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'WIB'")
        .withZone(ZoneId.of("Asia/Jakarta"))

    suspend fun getMenu(): ApiResult<List<MenuItem>> {
        return execute("GET menu.php", { serviceProvider().getMenu() }) { it.data }
    }

    suspend fun buatPesanan(
        idempotencyKey: String,
        request: BuatPesananRequest
    ): ApiResult<PesananDetail> {
        return execute("POST pesanan.php", {
            serviceProvider().buatPesanan(idempotencyKey = idempotencyKey, body = request)
        }) { it.data }
    }

    suspend fun getDaftarPesanan(
        sebelum: String? = null,
        tanggalAwal: String? = null,
        tanggalAkhir: String? = null
    ): ApiResult<PesananListResponse> {
        return execute("GET pesanan.php", {
            serviceProvider().getDaftarPesanan(
                sebelum = sebelum,
                tanggalAwal = tanggalAwal,
                tanggalAkhir = tanggalAkhir
            )
        }) { it }
    }

    suspend fun getDetailPesanan(id: String): ApiResult<PesananDetail> {
        return execute("GET pesanan.php?id=$id", {
            serviceProvider().getDetailPesanan(id = id)
        }) { it.data }
    }

    suspend fun updateStatus(id: String, statusBaru: String): ApiResult<PesananDetail> {
        return execute("PATCH pesanan.php?id=$id", {
            serviceProvider().updateStatus(id = id, body = UpdateStatusRequest(status = statusBaru))
        }) { it.data }
    }

    /**
     * Mengambil seluruh halaman pesanan untuk satu tanggal WIB (tanggal_awal == tanggal_akhir),
     * men-deduplikasi berdasarkan ID, lalu mengambil detail pesanan berstatus "selesai"
     * untuk menghitung total_rupiah. Jika ada halaman atau detail yang gagal, langsung gagal
     * agar statistik parsial tidak dianggap lengkap.
     */
    suspend fun ambilStatistikHarian(tanggalYyyyMmDd: String): ApiResult<StatistikHarian> {
        val uniqueOrders = LinkedHashMap<String, PesananSummary>()
        var cursor: String? = null

        while (true) {
            when (val page = getDaftarPesanan(
                sebelum = cursor,
                tanggalAwal = tanggalYyyyMmDd,
                tanggalAkhir = tanggalYyyyMmDd
            )) {
                is ApiResult.Error -> return page
                is ApiResult.Success -> {
                    for (order in page.data.data) {
                        uniqueOrders.putIfAbsent(order.id, order)
                    }
                    val next = page.data.sebelumBerikutnya
                    if (next.isNullOrBlank() || next == cursor) {
                        break
                    }
                    cursor = next
                }
            }
        }

        val finishedTotals = mutableMapOf<String, Long>()
        for (order in uniqueOrders.values) {
            if (order.status == "selesai") {
                when (val detail = getDetailPesanan(order.id)) {
                    is ApiResult.Error -> return ApiResult.Error(
                        httpCode = detail.httpCode,
                        message = "Gagal memuat rincian pesanan #${order.id} untuk statistik: ${detail.message}"
                    )
                    is ApiResult.Success -> {
                        finishedTotals[order.id] = detail.data.totalRupiah
                    }
                }
            }
        }

        val stats = OrderValidator.computeDailyStats(
            tanggal = tanggalYyyyMmDd,
            orders = uniqueOrders.values.toList(),
            finishedTotalsById = finishedTotals
        )
        return ApiResult.Success(data = stats, httpCode = 200)
    }

    private suspend fun <T, R> execute(
        endpointLabel: String,
        call: suspend () -> Response<T>,
        transform: (T) -> R
    ): ApiResult<R> {
        return try {
            val response = call()
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    ApiResult.Success(data = transform(body), httpCode = response.code())
                } else {
                    ApiResult.Error(response.code(), "Respons server kosong.")
                }
            } else {
                val serverMessage = parseErrorMessage(response.errorBody()?.string())
                ApiResult.Error(
                    httpCode = response.code(),
                    message = formatHttpError(response.code(), serverMessage, endpointLabel)
                )
            }
        } catch (_: IllegalArgumentException) {
            ApiResult.Error(null, "URL API tidak valid. Periksa alamat server di pengaturan akun.")
        } catch (_: IOException) {
            ApiResult.Error(null, "Koneksi ke server terputus. Periksa jaringan lalu coba lagi.")
        } catch (e: Exception) {
            ApiResult.Error(null, "Terjadi kesalahan aplikasi: ${e.message ?: "tidak diketahui"}")
        }
    }

    private fun parseErrorMessage(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return try {
            gson.fromJson(raw, ErrorResponse::class.java)?.pesan?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun formatHttpError(code: Int, serverMessage: String?, endpointLabel: String): String {
        return when (code) {
            400 -> serverMessage ?: "Permintaan tidak valid (400). Periksa format data atau parameter."
            401 -> "Autentikasi gagal (401). Periksa username dan kata sandi akun uji."
            404 -> serverMessage ?: "Data atau jalur API tidak ditemukan (404). Periksa ID pesanan atau URL server."
            409 -> serverMessage ?: "Konflik data (409). Periksa transisi status atau Idempotency-Key."
            415 -> serverMessage ?: "Format konten tidak didukung (415). Pastikan Content-Type application/json."
            422 -> serverMessage ?: "Data tidak dapat diproses (422). Periksa nomor meja, porsi, kode menu, atau status."
            500 -> {
                val waktu = logTimeFormatter.format(Instant.now())
                "Gangguan server (500). Endpoint: $endpointLabel | Waktu: $waktu"
            }
            else -> serverMessage ?: "Permintaan gagal dengan kode HTTP $code."
        }
    }
}
