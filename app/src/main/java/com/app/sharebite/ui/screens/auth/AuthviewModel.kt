package com.app.sharebite.ui.screens.auth

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.sharebite.data.remote.RetrofitClient
import com.app.sharebite.data.remote.dto.ProfileDto
import com.app.sharebite.data.remote.SupabaseProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.CancellationException
import com.app.sharebite.data.remote.dto.SupabaseRecoverRequest
import com.app.sharebite.data.remote.dto.SupabaseSignUpRequest
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {

    var isLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun clearError() {
        errorMessage = null
    }

    fun register(
        context: Context,
        fullName: String,
        email: String,
        phone: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val api = RetrofitClient.getApiService(context)
                val signUpResponse = api.supabaseSignUp(
                    SupabaseSignUpRequest(
                        email = email,
                        password = password,
                        data = mapOf(
                            "full_name" to fullName,
                            "phone" to phone,
                            "role" to "both"
                        )
                    )
                )

                if (signUpResponse.isSuccessful) {
                    val body = signUpResponse.body()
                    val userId = body?.user?.id
                    val accessToken = body?.accessToken

                    if (userId != null && accessToken != null) {
                        api.upsertProfile(
                            bearerToken = "Bearer $accessToken",
                            profile = ProfileDto(
                                id = userId,
                                fullName = fullName,
                                email = email,
                                phone = phone,
                                role = "both"
                            )
                        )
                        // Registration returns to Login; only login establishes the app session.
                        onSuccess()
                    } else if (userId != null) {
                        errorMessage = "Akun dibuat, silakan cek email untuk konfirmasi sebelum login."
                    } else {
                        errorMessage = "Registrasi gagal: ID pengguna tidak ditemukan."
                    }
                } else {
                    val errText = signUpResponse.errorBody()?.string() ?: ""
                    errorMessage = extractSupabaseError(errText, signUpResponse.code())
                }
            } catch (e: Exception) {
                errorMessage = "Koneksi bermasalah: ${e.localizedMessage}"
            } finally {
                isLoading = false
            }
        }
    }

    fun login(
        context: Context,
        email: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val auth = SupabaseProvider.client.auth
                auth.awaitInitialization()
                auth.signInWith(Email) {
                    this.email = email.trim()
                    this.password = password
                }
                val session = auth.currentSessionOrNull()
                val userId = session?.user?.id ?: auth.currentUserOrNull()?.id
                if (session != null && !userId.isNullOrBlank()) {
                    // Compatibility for existing screens using SharedPreferences.
                    saveSession(context, userId, session.accessToken)
                    onSuccess()
                } else {
                    errorMessage = "Gagal memverifikasi sesi akun."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = "Login gagal. Periksa email, kata sandi, dan koneksi internet."
            } finally {
                isLoading = false
            }
        }
    }

    fun resetPassword(
        context: Context,
        email: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                val api = RetrofitClient.getApiService(context)
                val response = api.supabaseRecoverPassword(
                    request = SupabaseRecoverRequest(email = email)
                )

                if (response.isSuccessful) {
                    onSuccess()
                } else {
                    val errText = response.errorBody()?.string() ?: ""
                    errorMessage = extractSupabaseError(errText, response.code())
                }
            } catch (e: Exception) {
                errorMessage = "Koneksi bermasalah: ${e.localizedMessage}"
            } finally {
                isLoading = false
            }
        }
    }

    private fun saveSession(context: Context, userId: String, accessToken: String) {
        context.getSharedPreferences("sharebite_auth", Context.MODE_PRIVATE)
            .edit()
            .putString("active_user_id", userId)
            .putString("access_token", accessToken)
            .apply()
    }

    private fun extractSupabaseError(errorBody: String, fallbackCode: Int): String {
        return try {
            val json = org.json.JSONObject(errorBody)
            val msg = json.optString("msg")
                .ifBlank { json.optString("message") }
                .ifBlank { json.optString("error_description") }
            when {
                msg.contains("rate limit", ignoreCase = true) ->
                    "Batas pengiriman email Supabase tercapai. Coba lagi beberapa saat."
                msg.contains("already registered", ignoreCase = true) ->
                    "Email sudah terdaftar. Silakan gunakan email lain."
                msg.contains("invalid", ignoreCase = true) && msg.contains("email", ignoreCase = true) ->
                    "Alamat email tidak valid atau ditolak server."
                msg.isNotBlank() -> msg
                else -> "Permintaan gagal ($fallbackCode)"
            }
        } catch (_: Exception) {
            if (errorBody.isNotBlank()) errorBody else "Permintaan gagal ($fallbackCode)"
        }
    }
}