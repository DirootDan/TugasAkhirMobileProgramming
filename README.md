# Aplikasi Pemesanan Makanan Restoran (Android)

Aplikasi Android (Kotlin + Jetpack Compose + Material 3) untuk membantu pelayan melihat menu aktif, mencatat pesanan meja, memantau riwayat dan detail pesanan, memperbarui status pesanan, serta melihat statistik harian berdasarkan tanggal (WIB) melalui REST API restoran.

## Fitur Utama
1. **Autentikasi Basic Auth (Runtime):** Masukkan alamat API, username, dan kata sandi akun uji saat aplikasi berjalan. Kredensial tidak disimpan di kode sumber, repositori, APK, atau log.
2. **Menu (`GET menu.php`):** Menampilkan kode, nama, dan harga makanan aktif dalam Rupiah.
3. **Pesanan Baru (`POST pesanan.php`):**
   - Validasi nomor meja (`1–999`), jumlah porsi (`1–999`), dan `1–50` jenis makanan sebelum dikirim.
   - Penggabungan otomatis porsi untuk `kode_makanan` yang sama.
   - Header `Idempotency-Key` berbasis UUID untuk setiap transaksi baru, mencegah klik ganda, dan mendukung pengiriman ulang dengan kunci sama jika koneksi terputus (`201 Created` untuk baru, `200 OK` untuk pengulangan).
4. **Riwayat & Detail Pesanan (`GET pesanan.php`, `GET pesanan.php?sebelum=...`, `GET pesanan.php?id=...`):**
   - Menampilkan hingga 50 pesanan terbaru dengan tombol muat halaman berikutnya tanpa ID ganda.
   - Pencarian langsung berdasarkan ID pesanan.
5. **Update Status Pesanan (`PATCH pesanan.php?id=...`):**
   - `baru` → `diproses` atau `dibatalkan`
   - `diproses` → `selesai`
   - `selesai` / `dibatalkan` → tidak ada tindakan lanjutan
6. **Statistik Harian (WIB / `Asia/Jakarta`):**
   - Memilih tanggal (`YYYY-MM-DD`), mengambil seluruh halaman pesanan via `tanggal_awal` & `tanggal_akhir` hingga `sebelum_berikutnya == null`.
   - Menghitung setiap ID pesanan satu kali, merinci jumlah per status, dan menjumlahkan `total_rupiah` khusus pesanan berstatus `selesai`.

## Cara Menjalankan di Android Studio
1. Buka folder `D:\Semester 5\MobileProgam\TugasAkhirMobileProgramming` di Android Studio.
2. Tunggu Gradle Sync selesai (`compileSdk 35`, `minSdk 24`, JDK 17).
3. Jalankan varian **debug** pada emulator atau perangkat Android.
   - Varian `debug` mengizinkan HTTP cleartext khusus untuk host praktikum `203.194.114.244` melalui `app/src/debug/res/xml/network_security_config.xml`.
   - Varian `release` memakai HTTPS dan menolak trafik cleartext (`app/src/main/res/xml/network_security_config.xml`).
4. Pada layar masuk:
   - Alamat API default (debug): `http://203.194.114.244/api_restoran/`
   - Masukkan **Username** dan **Kata Sandi** akun uji yang diberikan dosen, lalu tekan **Masuk & Verifikasi API**.

## Pengujian Unit
```bash
./gradlew testDebugUnitTest
```
