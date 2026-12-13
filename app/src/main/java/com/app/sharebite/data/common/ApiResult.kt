package com.app.sharebite.data.common

import com.google.gson.JsonParseException
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Jenis error yang mungkin terjadi saat memanggil API. */
enum class ApiErrorType {
    NOT_CONFIGURED,
    NO_INTERNET,
    TIMEOUT,
    UNAUTHORIZED,
    FORBIDDEN,
    NOT_FOUND,
    SERVER,
    INVALID_RESPONSE,
    UNKNOWN
}

/** Hasil pemanggilan API: berhasil (Success) atau gagal (Error). */
sealed interface ApiResult<out T> {

    data class Success<out T>(val data: T) : ApiResult<T>

    data class Error(
        val type: ApiErrorType,
        val message: String,
        val httpCode: Int? = null
    ) : ApiResult<Nothing>
}

/**
 * Menjalankan pemanggilan API dan mengubah semua kemungkinan exception
 * menjadi ApiResult.Error dengan pesan berbahasa Indonesia.
 */
suspend fun <T> safeApiCall(block: suspend () -> T): ApiResult<T> {
    return try {
        ApiResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        e.toApiError()
    } catch (e: SocketTimeoutException) {
        ApiResult.Error(
            ApiErrorType.TIMEOUT,
            "Server terlalu lama merespons. Silakan coba lagi."
        )
    } catch (e: UnknownHostException) {
        ApiResult.Error(
            ApiErrorType.NO_INTERNET,
            "Tidak dapat terhubung ke server. Periksa koneksi internet Anda."
        )
    } catch (e: IOException) {
        ApiResult.Error(
            ApiErrorType.NO_INTERNET,
            "Tidak dapat terhubung ke server. Periksa koneksi internet Anda."
        )
    } catch (e: JsonParseException) {
        ApiResult.Error(
            ApiErrorType.INVALID_RESPONSE,
            "Data dari server tidak valid."
        )
    } catch (e: NullPointerException) {
        // Terjadi jika JSON tidak memuat field wajib (Gson mengisi null).
        ApiResult.Error(
            ApiErrorType.INVALID_RESPONSE,
            "Data dari server tidak lengkap atau tidak sesuai format."
        )
    } catch (e: Exception) {
        android.util.Log.e("ShareBite", "API gagal", e)
        ApiResult.Error(
            ApiErrorType.UNKNOWN,
            "Terjadi kesalahan yang tidak diketahui."
        )
    }
}

private fun HttpException.toApiError(): ApiResult.Error {
    val httpCode = code()
    return when (httpCode) {
        401 -> ApiResult.Error(
            ApiErrorType.UNAUTHORIZED,
            "Sesi Anda telah berakhir. Silakan masuk kembali.",
            httpCode
        )
        403 -> ApiResult.Error(
            ApiErrorType.FORBIDDEN,
            "Anda tidak memiliki akses ke data ini.",
            httpCode
        )
        404 -> ApiResult.Error(
            ApiErrorType.NOT_FOUND,
            "Data tidak ditemukan di server.",
            httpCode
        )
        in 500..599 -> ApiResult.Error(
            ApiErrorType.SERVER,
            "Server sedang bermasalah (kode $httpCode). Coba lagi nanti.",
            httpCode
        )
        else -> ApiResult.Error(
            ApiErrorType.UNKNOWN,
            "Permintaan gagal (kode $httpCode).",
            httpCode
        )
    }
}
