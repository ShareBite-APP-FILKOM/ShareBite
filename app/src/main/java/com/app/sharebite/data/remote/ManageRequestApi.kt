package com.app.sharebite.data.remote

import com.google.gson.JsonObject
import io.github.jan.supabase.auth.auth
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

interface ManageRequestApi {
    @POST("rest/v1/rpc/get_my_manage_requests_v2")
    suspend fun getRequests(@Body body: JsonObject = JsonObject()): Response<ResponseBody>

    @POST("rest/v1/rpc/get_my_hidden_pickups")
    suspend fun getHiddenPickups(@Body body: JsonObject = JsonObject()): Response<ResponseBody>

    @POST("rest/v1/rpc/change_pickup_status")
    suspend fun changePickupStatus(@Body body: JsonObject): Response<ResponseBody>

    @POST("rest/v1/rpc/hide_my_pickup_history")
    suspend fun hidePickupHistory(@Body body: JsonObject): Response<ResponseBody>
}

object ManageRequestApiClient {
    val api: ManageRequestApi by lazy {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                // Token diambil dari sesi login Supabase pada setiap request
                val token = SupabaseProvider.client.auth.currentAccessTokenOrNull()
                val request = chain.request().newBuilder()
                    .header("apikey", SupabaseProvider.SUPABASE_ANON_KEY)
                    .header("Accept", "application/json")
                if (token != null) request.header("Authorization", "Bearer $token")
                chain.proceed(request.build())
            }
            .build()

        Retrofit.Builder()
            .baseUrl("${SupabaseProvider.SUPABASE_URL}/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ManageRequestApi::class.java)
    }
}