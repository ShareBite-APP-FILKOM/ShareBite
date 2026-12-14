package com.app.sharebite.ui.screens.upload

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.sharebite.data.local.AppDatabase
import com.app.sharebite.data.local.entity.FoodEntity
import com.app.sharebite.data.remote.RetrofitClient
import com.app.sharebite.data.remote.SupabaseProvider
import com.app.sharebite.data.remote.dto.SupabaseFoodRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

class UploadViewModel : ViewModel() {

    var isSubmitting by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun clearError() {
        errorMessage = null
    }

    fun submitFood(
        context: Context,
        foodName: String,
        categoryName: String,
        description: String,
        portions: Int,
        photoPaths: List<String>,
        location: String,
        latitude: Double?,
        longitude: Double?,
        preparedAtMillis: Long,
        pickupDeadlineMillis: Long,
        foodCondition: String,
        allergens: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            isSubmitting = true
            errorMessage = null

            try {
                val prefs = context.getSharedPreferences("sharebite_auth", Context.MODE_PRIVATE)
                val activeUserId = prefs.getString("active_user_id", null)

                if (activeUserId.isNullOrBlank() || activeUserId.startsWith("user-")) {
                    errorMessage = "Sesi akun Supabase tidak valid. Silakan login ulang dengan akun terdaftar."
                    isSubmitting = false
                    return@launch
                }

                val api = RetrofitClient.getApiService(context)

                // 1. Unggah maksimal 3 foto ke Supabase Storage bucket "food-images"
                val uploadedUrls = mutableListOf<String?>()
                for (path in photoPaths.take(3)) {
                    val file = File(path)
                    if (file.exists()) {
                        val fileName = "food_${activeUserId}_${UUID.randomUUID()}.jpg"
                        val requestBody = file.asRequestBody("image/jpeg".toMediaType())
                        val uploadResp = withContext(Dispatchers.IO) {
                            api.uploadFoodImage(fileName = fileName, imageBody = requestBody)
                        }
                        if (uploadResp.isSuccessful) {
                            val publicUrl =
                                "${SupabaseProvider.SUPABASE_URL.trimEnd('/')}/storage/v1/object/public/food-images/$fileName"
                            uploadedUrls.add(publicUrl)
                        } else {
                            val errBody = uploadResp.errorBody()?.string() ?: ""
                            errorMessage = "Gagal unggah foto (${uploadResp.code()}): ${parseSupabaseError(errBody)}"
                            isSubmitting = false
                            return@launch
                        }
                    }
                }

                // 2. Kirim data makanan ke tabel food_listings Supabase
                val foodRequest = SupabaseFoodRequest(
                    userId = activeUserId,
                    categoryId = mapCategoryToId(categoryName),
                    foodName = foodName,
                    description = description,
                    quantity = portions,
                    totalQuantity = portions,
                    imageUrl = uploadedUrls.getOrNull(0),
                    imageUrl2 = uploadedUrls.getOrNull(1),
                    imageUrl3 = uploadedUrls.getOrNull(2),
                    location = location,
                    latitude = latitude ?: -7.9539,
                    longitude = longitude ?: 112.6149,
                    preparedAt = formatIsoTimestamp(preparedAtMillis),
                    expiredAt = formatIsoTimestamp(pickupDeadlineMillis),
                    foodCondition = foodCondition,
                    allergens = allergens,
                    safetyConfirmed = true
                )

                val response = api.createSupabaseFood(request = foodRequest)

                if (response.isSuccessful) {
                    val createdId = response.body()?.firstOrNull()?.id?.toString()
                        ?: "food-${UUID.randomUUID()}"

                    // Sinkronkan juga ke Room lokal agar cache tetap terbarui
                    val localFood = FoodEntity(
                        id = createdId,
                        providerId = activeUserId,
                        name = foodName,
                        category = categoryName,
                        description = description,
                        totalPortions = portions,
                        availablePortions = portions,
                        photoUrl1 = uploadedUrls.getOrNull(0) ?: photoPaths.getOrNull(0),
                        photoUrl2 = uploadedUrls.getOrNull(1) ?: photoPaths.getOrNull(1),
                        photoUrl3 = uploadedUrls.getOrNull(2) ?: photoPaths.getOrNull(2),
                        location = location,
                        latitude = latitude ?: -7.9539,
                        longitude = longitude ?: 112.6149,
                        preparedAt = preparedAtMillis,
                        pickupDeadline = pickupDeadlineMillis,
                        foodCondition = foodCondition,
                        allergens = allergens,
                        safetyConfirmed = true,
                        status = "AVAILABLE",
                        createdAt = System.currentTimeMillis()
                    )
                    AppDatabase.getDatabase(context).foodDao().upsertFood(localFood)

                    onSuccess()
                } else {
                    val errBody = response.errorBody()?.string() ?: ""
                    errorMessage = "Gagal menyimpan makanan (${response.code()}): ${parseSupabaseError(errBody)}"
                }
            } catch (e: Exception) {
                errorMessage = "Koneksi bermasalah: ${e.localizedMessage}"
            } finally {
                isSubmitting = false
            }
        }
    }

    private fun mapCategoryToId(category: String): Long {
        return when (category) {
            "Makanan Berat" -> 1L
            "Snack" -> 2L
            "Roti & Pastry", "Roti dan Bakery" -> 3L
            "Buah-buahan" -> 4L
            "Minuman" -> 5L
            "Sayuran & Mentah", "Sayuran" -> 6L
            else -> 1L
        }
    }

    private fun formatIsoTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(millis))
    }

    private fun parseSupabaseError(errorBody: String): String {
        return try {
            val json = JSONObject(errorBody)
            json.optString("message")
                .ifBlank { json.optString("msg") }
                .ifBlank { json.optString("error") }
                .ifBlank { errorBody }
        } catch (_: Exception) {
            errorBody.ifBlank { "Terjadi kesalahan pada server" }
        }
    }
}