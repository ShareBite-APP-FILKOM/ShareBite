package com.app.sharebite.data.remote

/**
 * Penyedia tunggal ApiService (memakai RetrofitClient milik base project).
 *
 * tokenProvider diisi oleh sistem Login/Session (dikerjakan anggota tim lain),
 * contoh setelah login berhasil:
 *     ApiProvider.tokenProvider = { sessionManager.getToken() }
 */
object ApiProvider {

    @Volatile
    var tokenProvider: () -> String? = { null }

    val api: ApiService by lazy {
        RetrofitClient.create(
            baseUrl = ApiConfig.BASE_URL,
            tokenProvider = { tokenProvider() }
        )
    }
}
