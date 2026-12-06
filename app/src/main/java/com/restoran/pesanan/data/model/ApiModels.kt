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
