package com.app.sharebite.data.session

import android.content.Context
import com.app.sharebite.data.remote.SupabaseProvider
import io.github.jan.supabase.auth.auth

/**
 * Membaca, menyinkronkan, dan menghapus sesi login yang disimpan oleh LoginScreen / RegisterScreen
 * serta sesi aktif pada Supabase Auth.
 */
class SessionManager(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Mengambil user ID aktif: prioritaskan sesi lokal SharedPreferences (yang baru saja dipilih user saat login)
     * lalu fallback ke Supabase Auth bila tersedia.
     */
    fun getActiveUserId(): String? {
        val savedId = prefs.getString(KEY_USER_ID, null)?.trim()
        if (!savedId.isNullOrBlank()) {
            return savedId
        }

        val supabaseUserId = SupabaseProvider.client.auth.currentUserOrNull()?.id?.trim()
        if (!supabaseUserId.isNullOrBlank()) {
            return supabaseUserId
        }

        return null
    }

    fun getActiveUserName(): String? =
        prefs.getString(KEY_USER_NAME, null)?.takeIf { it.isNotBlank() }

    fun getActiveUserEmail(): String? =
        prefs.getString(KEY_USER_EMAIL, null)?.takeIf { it.isNotBlank() }

    /** Dipanggil setelah nama berhasil diubah di server, agar sesi lokal ikut terbarui. */
    fun updateActiveUserName(name: String) {
        prefs.edit().putString(KEY_USER_NAME, name).apply()
    }

    /** Keluar akun: hapus data sesi aktif lokal. */
    fun clearSession() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .remove(KEY_USER_NAME)
            .remove(KEY_USER_EMAIL)
            .apply()
    }

    suspend fun signOutSupabaseAndClear() {
        runCatching { SupabaseProvider.client.auth.signOut() }
        clearSession()
    }

    companion object {
        const val PREFS_NAME = "sharebite_auth"
        const val KEY_USER_ID = "active_user_id"
        const val KEY_USER_NAME = "active_user_name"
        const val KEY_USER_EMAIL = "active_user_email"
    }
}
