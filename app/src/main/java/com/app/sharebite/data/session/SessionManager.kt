package com.app.sharebite.data.session

import android.content.Context

/**
 * Membaca dan menghapus sesi login yang disimpan oleh LoginScreen / RegisterScreen.
 *
 * PENTING: nama file prefs dan nama key di bawah HARUS sama persis dengan yang dipakai
 * LoginScreen (sharebite_auth, active_user_id, active_user_name, active_user_email).
 * Kunci "pwd_<email>" (kata sandi) sengaja TIDAK disentuh agar pengguna masih bisa login lagi.
 */
class SessionManager(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getActiveUserId(): String? =
        prefs.getString(KEY_USER_ID, null)?.takeIf { it.isNotBlank() }

    fun getActiveUserName(): String? =
        prefs.getString(KEY_USER_NAME, null)?.takeIf { it.isNotBlank() }

    /** Dipanggil setelah nama berhasil diubah di server, agar sesi lokal ikut terbarui. */
    fun updateActiveUserName(name: String) {
        prefs.edit().putString(KEY_USER_NAME, name).apply()
    }

    /** Keluar akun: hapus data sesi aktif saja. */
    fun clearSession() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .remove(KEY_USER_NAME)
            .remove(KEY_USER_EMAIL)
            .apply()
    }

    companion object {
        const val PREFS_NAME = "sharebite_auth"
        const val KEY_USER_ID = "active_user_id"
        const val KEY_USER_NAME = "active_user_name"
        const val KEY_USER_EMAIL = "active_user_email"
    }
}