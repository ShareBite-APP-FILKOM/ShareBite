package com.app.sharebite.ui.screens.auth

import androidx.compose.runtime.Composable
import com.app.sharebite.ui.components.PlaceholderScreen

@Composable
fun LoginScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList()
) {
    PlaceholderScreen(
        title = "Masuk",
        subtitle = subtitle,
        actions = actions
    )
}