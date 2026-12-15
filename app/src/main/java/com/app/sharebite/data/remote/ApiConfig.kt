package com.app.sharebite.data.remote

object ApiConfig {

    const val BASE_URL = "https://gjvenigopvinjbwyyudw.supabase.co"

    val isConfigured: Boolean
        get() = !BASE_URL.endsWith(".invalid/")


    const val MARK_ALL_READ_SUPPORTED = false
}