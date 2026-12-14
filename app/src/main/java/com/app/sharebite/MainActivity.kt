package com.app.sharebite

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import com.app.sharebite.data.remote.SupabaseProvider
import com.app.sharebite.ui.navigation.AppNavHost
import com.app.sharebite.ui.theme.ShareBiteTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
//        lifecycleScope.launch {
//            val hasil = SupabaseProvider.testConnection()
//            Log.d("SupabaseTest", hasil)
//            Toast.makeText(this@MainActivity, hasil, Toast.LENGTH_LONG).show()
//        }
        setContent {
            ShareBiteTheme {
                AppNavHost()
            }
        }
    }
}
