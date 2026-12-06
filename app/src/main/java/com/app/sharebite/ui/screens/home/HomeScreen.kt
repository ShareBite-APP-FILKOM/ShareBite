package com.app.sharebite.ui.screens.home

import androidx.compose.runtime.Composable
import com.app.sharebite.ui.components.PlaceholderScreen

@Composable
fun HomeScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList()
) {
    PlaceholderScreen(
        title = "Beranda",
        subtitle = subtitle,
        actions = actions
    )
}