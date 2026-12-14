package com.app.sharebite.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object SupabaseProvider {

    private const val SUPABASE_URL = "https://gjvenigopvinjbwyyudw.supabase.co"
    private const val SUPABASE_ANON_KEY = "sb_publishable_T-E2j_44eD9SEIryRal6ZQ_vLUzfowh"
// BUAT TEST KONEKSI (BERHASIL)
//    suspend fun testConnection(): String = withContext(Dispatchers.IO) {
//        try {
//            val conn = URL("$SUPABASE_URL/auth/v1/health").openConnection() as HttpURLConnection
//            conn.setRequestProperty("apikey", SUPABASE_ANON_KEY)
//            conn.connectTimeout = 10_000
//            conn.readTimeout = 10_000
//            val code = conn.responseCode
//            conn.disconnect()
//            when (code) {
//                200 -> "OK: terhubung ke Supabase"
//                401, 403 -> "Server terjangkau, tapi anon key ditolak (kode $code)"
//                else -> "Server membalas kode $code"
//            }
//        } catch (e: Exception) {
//            "GAGAL: ${e.message}"
//        }
//    }
    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = SUPABASE_URL,
            supabaseKey = SUPABASE_ANON_KEY
        ) {
            install(Auth)
            install(Postgrest)
        }
    }
}