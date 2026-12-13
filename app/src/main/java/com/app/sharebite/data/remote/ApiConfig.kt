package com.app.sharebite.data.remote

/**
 * Konfigurasi koneksi ke backend ShareBite.
 *
 * LANGKAH WAJIB: ganti BASE_URL dengan alamat backend asli
 * (harus diawali http:// atau https:// dan diakhiri tanda "/").
 *
 * Selama BASE_URL masih berisi placeholder ".invalid/", repository tidak akan
 * mengirim request dan UI menampilkan pesan "Backend belum dikonfigurasi".
 */
object ApiConfig {

    const val BASE_URL = "https://backend-belum-diatur.invalid/"
//    const val BASE_URL = "http://10.0.2.2:3000/"

    val isConfigured: Boolean
        get() = !BASE_URL.endsWith(".invalid/")

    /**
     * Ubah menjadi true HANYA setelah backend menyediakan
     * PATCH notifications/read-all (lihat docs/NOTIFICATION_API_CONTRACT.md).
     * Jika false, tombol "Tandai semua dibaca" disembunyikan.
     */
    const val MARK_ALL_READ_SUPPORTED = false
}
