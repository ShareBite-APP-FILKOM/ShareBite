package com.app.sharebite.ui.screens.history

import androidx.compose.runtime.Composable
import com.app.sharebite.ui.components.PlaceholderScreen

@Composable
fun HistoryScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList()
) {
    PlaceholderScreen(
        title = "Riwayat",
        subtitle = subtitle,
        actions = actions
    )
}