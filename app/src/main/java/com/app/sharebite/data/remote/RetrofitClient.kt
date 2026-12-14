package com.app.sharebite.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import android.content.Context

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
                val savedToken = context
                    ?.getSharedPreferences("sharebite_auth", Context.MODE_PRIVATE)
                    ?.getString("access_token", null)

                val requestBuilder = chain.request()
                    .newBuilder()
                    .header("Accept", "application/json")
                    .header("apikey", SupabaseProvider.SUPABASE_ANON_KEY)

                if (!savedToken.isNullOrBlank()) {
                    requestBuilder.header("Authorization", "Bearer $savedToken")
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