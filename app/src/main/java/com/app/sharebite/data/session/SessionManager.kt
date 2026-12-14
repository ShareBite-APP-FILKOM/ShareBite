package com.app.sharebite.data.session

import android.content.Context
import com.app.sharebite.data.remote.SupabaseProvider
import io.github.jan.supabase.auth.auth
import java.util.UUID

/**
 * Membaca, menyinkronkan, dan menghapus sesi login yang disimpan oleh LoginScreen / RegisterScreen
 * serta sesi aktif pada Supabase Auth.
 *
 * PENTING: nama file prefs dan nama key di bawah HARUS sama persis dengan yang dipakai
 * LoginScreen (sharebite_auth, active_user_id, active_user_name, active_user_email).
 * Kunci "pwd_<email>" (kata sandi) sengaja TIDAK disentuh agar pengguna masih bisa login lagi.
 */
class SessionManager(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Mengambil user ID aktif (UUID valid): prioritaskan sesi Supabase Auth bila tersedia,
     * lalu fallback ke prefs hanya jika nilainya merupakan UUID valid.
     */
    fun getActiveUserId(): String? {
        val supabaseUserId = SupabaseProvider.client.auth.currentUserOrNull()?.id?.trim()
        if (!supabaseUserId.isNullOrBlank() && isValidUuid(supabaseUserId)) {
            if (prefs.getString(KEY_USER_ID, null) != supabaseUserId) {
                prefs.edit().putString(KEY_USER_ID, supabaseUserId).apply()
            }
            return supabaseUserId
        }

        val savedId = prefs.getString(KEY_USER_ID, null)?.trim()
        if (savedId.isNullOrBlank()) return null

        if (isValidUuid(savedId)) {
            return savedId
        }

        // Bersihkan ID sesi lama non-UUID (misalnya berawalan "user-") agar tidak memicu error uuid.
        prefs.edit().remove(KEY_USER_ID).apply()
        return null
    }

    fun getActiveUserName(): String? =
        prefs.getString(KEY_USER_NAME, null)?.takeIf { it.isNotBlank() }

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

    private fun isValidUuid(value: String): Boolean =
        runCatching { UUID.fromString(value) }.isSuccess

    companion object {
        const val PREFS_NAME = "sharebite_auth"
        const val KEY_USER_ID = "active_user_id"
        const val KEY_USER_NAME = "active_user_name"
        const val KEY_USER_EMAIL = "active_user_email"
    }
}