package com.app.sharebite.ui.screens.auth

import androidx.compose.runtime.Composable
import com.app.sharebite.ui.components.PlaceholderScreen

@Composable
fun RegisterScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList()
) {
    PlaceholderScreen(
        title = "Registrasi",
        subtitle = subtitle,
        actions = actions
    )
}