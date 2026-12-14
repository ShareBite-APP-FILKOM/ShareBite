package com.app.sharebite.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import android.content.Context
import android.widget.Toast
import com.app.sharebite.data.remote.SupabaseProvider
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

import com.app.sharebite.ui.screens.welcome.*
import com.app.sharebite.ui.screens.auth.*
import com.app.sharebite.ui.screens.home.*
import com.app.sharebite.ui.screens.pickup.*
import com.app.sharebite.ui.screens.upload.*
import com.app.sharebite.ui.screens.activity.*
import com.app.sharebite.ui.screens.requests.*
import com.app.sharebite.ui.screens.history.*
import com.app.sharebite.ui.screens.notification.*
import com.app.sharebite.ui.screens.profile.*

@Composable
fun AppNavHost() {

    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val backStackEntry by
    navController.currentBackStackEntryAsState()

    val currentRoute = backStackEntry?.destination?.route

    val mainRoutes = setOf(
        Screen.HOME,
        Screen.ACTIVITY,
        Screen.HISTORY,
        Screen.PROFILE,
        Screen.INCOMING_REQUESTS
    )

    fun go(route: String) {
        navController.navigate(route)
    }

    fun back() {
        navController.popBackStack()
    }

    fun backToWelcome() {
        navController.navigate(Screen.WELCOME) {
            popUpTo(Screen.WELCOME) {
                inclusive = true
            }
            launchSingleTop = true
        }
    }

    fun openHome() {
        navController.navigate(Screen.HOME) {
            popUpTo(Screen.WELCOME) {
                inclusive = true
            }
            launchSingleTop = true
        }
    }

    fun navigateMain(route: String) {
        navController.navigate(route) {
            popUpTo(Screen.HOME)
            launchSingleTop = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (currentRoute in mainRoutes) {
                BottomNavigationBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        if (route != currentRoute) {
                            if (route == Screen.UPLOAD) {
                                go(route)
                            } else {
                                navigateMain(route)
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = Screen.WELCOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None }
        ) {

            // 1. WELCOME
            composable(Screen.WELCOME) {
                WelcomeScreen(
                    actions = listOf(
                        "Mulai Sekarang" to {
                            go(Screen.REGISTER)
                        },
                        "Masuk" to {
                            go(Screen.LOGIN)
                        }
                    )
                )
            }

// 2. LOGIN
            composable(Screen.LOGIN) {
                LoginScreen(
                    actions = listOf(
                        "Masuk (Demo)" to { openHome() },
                        "Daftar Akun" to {
                            go(Screen.REGISTER)
                        },
                        "Lupa Kata Sandi" to {
                            go("forgot_password")
                        },
                        "Kembali" to { backToWelcome() }
                    )
                )
            }

            // 2B. FORGOT PASSWORD
            composable("forgot_password") {
                ForgotPasswordScreen(
                    onBackToLogin = { back() }
                )
            }

            // 3. REGISTER
            composable(Screen.REGISTER) {
                RegisterScreen(
                    actions = listOf(
                        "Daftar (Demo)" to {
                            go(Screen.LOGIN)
                        },
                        "Kembali" to { backToWelcome() }
                    )
                )
            }

            // 4. HOME
            composable(Screen.HOME) {
                HomeRoute(
                    onFoodClick = { foodId ->
                        go(Screen.foodDetail(foodId))
                    },
                    onNotificationClick = {
                        go(Screen.NOTIFICATION)
                    }
                )
            }

            // 5. FOOD DETAIL
            composable(
                route = Screen.FOOD_DETAIL,
                arguments = listOf(
                    navArgument("foodId") {
                        type = NavType.StringType
                    }
                )
            ) { entry ->

                val foodId = entry.arguments
                    ?.getString("foodId").orEmpty()

                FoodDetailScreen(
                    subtitle = "Food ID: $foodId",
                    actions = listOf(
                        "Ajukan Pengambilan" to {
                            go(Screen.pickupConfirmation(foodId))
                        },
                        "Kembali" to { back() }
                    )
                )
            }

            // 6. PICKUP CONFIRMATION
            composable(
                route = Screen.PICKUP_CONFIRMATION,
                arguments = listOf(
                    navArgument("foodId") {
                        type = NavType.StringType
                    }
                )
            ) { entry ->

                val foodId = entry.arguments
                    ?.getString("foodId").orEmpty()

                PickupConfirmationScreen(
                    subtitle = "Food ID: $foodId",
                    actions = listOf(
                        "Konfirmasi (Demo)" to {
                            navigateMain(Screen.ACTIVITY)
                        },
                        "Kembali" to { back() }
                    )
                )
            }

            // 7. ACTIVITY
            composable(Screen.ACTIVITY) {
                ActivityScreen(
                    onRequestClick = { requestId ->
                        go(Screen.pickupStatus(requestId))
                    },
                    onIncomingClick = {
                        go(Screen.INCOMING_REQUESTS)
                    },
                    onNotificationClick = {
                        go(Screen.NOTIFICATION)
                    },
                    onProfileClick = {
                        navigateMain(Screen.PROFILE)
                    }
                )
            }


            // 8. PICKUP STATUS
            composable(
                route = Screen.PICKUP_STATUS,
                arguments = listOf(
                    navArgument("requestId") {
                        type = NavType.StringType
                    }
                )
            ) { entry ->

                val requestId = entry.arguments
                    ?.getString("requestId").orEmpty()

                PickupStatusScreen(
                    subtitle = "Request ID: $requestId",
                    actions = listOf(
                        "Kembali" to { back() }
                    )
                )
            }

            // 9. UPLOAD FOOD
            composable(Screen.UPLOAD) {
                UploadScreen(
                    actions = listOf(
                        "Bagikan Makanan (Demo)" to { back() },
                        "Batal" to { back() }
                    )
                )
            }

            // 10. INCOMING REQUESTS
            composable(Screen.INCOMING_REQUESTS) {
                IncomingRequestsScreen(
                    actions = listOf(
                        "Tinjau Permintaan" to {
                            go(Screen.requestDetail("demo-request-001"))
                        },
                        "Selesaikan Pengambilan" to {
                            go(Screen.handover("demo-request-002"))
                        },
                        "Pengambilan Saya" to {
                            navigateMain(Screen.ACTIVITY)
                        }
                    )
                )
            }

            // 11. REQUEST DETAIL
            composable(
                route = Screen.REQUEST_DETAIL,
                arguments = listOf(
                    navArgument("requestId") {
                        type = NavType.StringType
                    }
                )
            ) { entry ->

                val requestId = entry.arguments
                    ?.getString("requestId").orEmpty()

                RequestDetailScreen(
                    subtitle = "Request ID: $requestId",
                    actions = listOf(
                        "Setujui (Demo)" to { back() },
                        "Tolak (Demo)" to { back() },
                        "Kembali" to { back() }
                    )
                )
            }

            // 12. HANDOVER
            composable(
                route = Screen.HANDOVER,
                arguments = listOf(
                    navArgument("requestId") {
                        type = NavType.StringType
                    }
                )
            ) { entry ->

                val requestId = entry.arguments
                    ?.getString("requestId").orEmpty()

                HandoverScreen(
                    subtitle = "Request ID: $requestId",
                    actions = listOf(
                        "Selesaikan (Demo)" to {
                            navigateMain(Screen.HISTORY)
                        },
                        "Kembali" to { back() }
                    )
                )
            }

            // 13. HISTORY
            composable(Screen.HISTORY) {
                HistoryScreen()
            }

            // 14. NOTIFICATION
            composable(Screen.NOTIFICATION) {
                NotificationScreen(
                    actions = listOf(
                        "Kembali" to { back() }
                    )
                )
            }

            // 15. PROFILE
            composable(Screen.PROFILE) {
                ProfileScreen(
                    actions = listOf(
                        "Edit Profil" to {
                            go(Screen.EDIT_PROFILE)
                        },
                        "Riwayat" to {
                            navigateMain(Screen.HISTORY)
                        },
                        "Notifikasi" to {
                            go(Screen.NOTIFICATION)
                        },
                        "Keluar Akun (Demo)" to {
                            scope.launch {
                                try {
                                    val auth = SupabaseProvider.client.auth
                                    auth.awaitInitialization()
                                    if (auth.currentSessionOrNull() != null) {
                                        auth.signOut()
                                    }
                                    context.getSharedPreferences("sharebite_auth", Context.MODE_PRIVATE)
                                        .edit()
                                        .remove("active_user_id")
                                        .remove("access_token")
                                        .apply()
                                    navController.navigate(Screen.WELCOME) {
                                        popUpTo(navController.graph.id) {
                                            inclusive = true
                                        }
                                        launchSingleTop = true
                                    }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Gagal keluar. Coba lagi.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                )
            }

            // 16. EDIT PROFILE
            composable(Screen.EDIT_PROFILE) {
                EditProfileScreen(
                    actions = listOf(
                        "Simpan (Demo)" to { back() },
                        "Batal" to { back() }
                    )
                )
            }
        }
    }
}
