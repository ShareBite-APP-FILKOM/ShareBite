package com.app.sharebite.ui.screens.profile

/** Aturan validasi input Edit Profil. Mengembalikan pesan error, atau null jika valid. */
object ProfileValidator {

    private val phoneChars = Regex("^\\+?[0-9\\s-]+$")

    fun validateName(raw: String): String? {
        val value = raw.trim()
        return when {
            value.isEmpty() -> "Nama lengkap wajib diisi."
            value.length < 2 -> "Nama minimal 2 karakter."
            value.length > 50 -> "Nama maksimal 50 karakter."
            else -> null
        }
    }

    fun validatePhone(raw: String): String? {
        val value = raw.trim()
        if (value.isEmpty()) return "Nomor telepon wajib diisi."
        if (!phoneChars.matches(value)) {
            return "Gunakan angka, spasi, tanda - dan awalan + saja."
        }
        val digits = value.count { it.isDigit() }
        return if (digits < 9 || digits > 15) "Nomor telepon harus 9 sampai 15 digit." else null
    }
}