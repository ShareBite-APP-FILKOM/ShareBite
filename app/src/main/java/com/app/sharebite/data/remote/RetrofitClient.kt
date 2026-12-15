package com.app.sharebite.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import android.content.Context
import io.github.jan.supabase.auth.auth

object RetrofitClient {

    fun create(
        baseUrl: String,
        tokenProvider: () -> String? = { null }
    ): ApiService {

        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->

                val requestBuilder = chain.request()
                    .newBuilder()
                    .header("Accept", "application/json")

                tokenProvider()?.let { token ->
                    requestBuilder.header(
                        "Authorization",
                        "Bearer $token"
                    )
                }

                chain.proceed(requestBuilder.build())
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
            .create(ApiService::class.java)

    }

    fun getApiService(context: Context? = null): ApiService {
        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request()
                val isPublicAuth = request.url.encodedPath in setOf(
                    "/auth/v1/signup", "/auth/v1/token", "/auth/v1/recover"
                )
                val requestBuilder = request.newBuilder()
                    .header("Accept", "application/json")
                    .header("apikey", SupabaseProvider.SUPABASE_ANON_KEY)

                // Preserve explicit authorization, e.g. the new user's profile upsert.
                // For normal REST calls, read the SDK's current (refreshed) token.
                if (!isPublicAuth && request.header("Authorization") == null) {
                    val token = SupabaseProvider.client.auth.currentSessionOrNull()?.accessToken
                    if (!token.isNullOrBlank()) {
                        requestBuilder.header("Authorization", "Bearer $token")
                    }
                }

                chain.proceed(requestBuilder.build())
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(SupabaseProvider.SUPABASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}