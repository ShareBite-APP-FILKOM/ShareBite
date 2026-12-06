package com.app.sharebite.ui.screens.welcome

import androidx.compose.runtime.Composable
import com.app.sharebite.ui.components.PlaceholderScreen

@Composable
fun WelcomeScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList()
) {
    PlaceholderScreen(
        title = "Selamat Datang",
        subtitle = subtitle,
        actions = actions
    )
}