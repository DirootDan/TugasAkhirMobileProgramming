package com.restoran.pesanan.data.remote

import com.restoran.pesanan.data.model.BuatPesananRequest
import com.restoran.pesanan.data.model.MenuResponse
import com.restoran.pesanan.data.model.PesananDetailResponse
import com.restoran.pesanan.data.model.PesananListResponse
import com.restoran.pesanan.data.model.UpdateStatusRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface RestoranApiService {

    @GET("menu.php")
    suspend fun getMenu(): Response<MenuResponse>

    @POST("pesanan.php")
    suspend fun buatPesanan(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: BuatPesananRequest
    ): Response<PesananDetailResponse>
}
