package com.restoran.pesanan.data.model

import com.google.gson.annotations.SerializedName

data class MenuItem(
    @SerializedName("kode_makanan") val kodeMakanan: String,
    @SerializedName("nama_makanan") val namaMakanan: String,
    @SerializedName("harga_rupiah") val hargaRupiah: Int
)

data class MenuResponse(
    @SerializedName("data") val data: List<MenuItem>
)

data class PesananItemRequest(
    @SerializedName("kode_makanan") val kodeMakanan: String,
    @SerializedName("jumlah_porsi") val jumlahPorsi: Int
)

data class BuatPesananRequest(
    @SerializedName("nomor_meja") val nomorMeja: Int,
    @SerializedName("items") val items: List<PesananItemRequest>
)

data class DetailItemPesanan(
    @SerializedName("kode_makanan") val kodeMakanan: String,
    @SerializedName("nama_makanan") val namaMakanan: String,
    @SerializedName("harga_satuan_rupiah") val hargaSatuanRupiah: Int,
    @SerializedName("jumlah_porsi") val jumlahPorsi: Int,
    @SerializedName("subtotal_rupiah") val subtotalRupiah: Long
)

data class PesananSummary(
    @SerializedName("id") val id: String,
    @SerializedName("nomor_meja") val nomorMeja: Int,
    @SerializedName("status") val status: String,
    @SerializedName("dibuat_pada") val dibuatPada: String
)

data class PesananDetail(
    @SerializedName("id") val id: String,
    @SerializedName("nomor_meja") val nomorMeja: Int,
    @SerializedName("status") val status: String,
    @SerializedName("dibuat_pada") val dibuatPada: String,
    @SerializedName("items") val items: List<DetailItemPesanan>,
    @SerializedName("total_rupiah") val totalRupiah: Long
)

data class PesananListResponse(
    @SerializedName("data") val data: List<PesananSummary>,
    @SerializedName("sebelum_berikutnya") val sebelumBerikutnya: String?
)

data class PesananDetailResponse(
    @SerializedName("data") val data: PesananDetail
)

data class UpdateStatusRequest(
    @SerializedName("status") val status: String
)

data class ErrorResponse(
    @SerializedName("pesan") val pesan: String?
)

data class StatistikHarian(
    val tanggal: String,
    val totalPesanan: Int,
    val jumlahBaru: Int,
    val jumlahDiproses: Int,
    val jumlahSelesai: Int,
    val jumlahDibatalkan: Int,
    val totalRupiahSelesai: Long
)
