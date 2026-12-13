package com.app.sharebite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.app.sharebite.ui.navigation.AppNavHost
import com.app.sharebite.ui.theme.ShareBiteTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
//        com.app.sharebite.data.remote.ApiProvider.tokenProvider = { "dev-token" }
        setContent {
            ShareBiteTheme {
                AppNavHost()
            }
        }
    }
}
