package com.app.sharebite.data.remote

object ApiProvider {
    @Volatile
    var tokenProvider: () -> String? = { null }
}
