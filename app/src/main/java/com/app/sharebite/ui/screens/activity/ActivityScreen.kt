package com.app.sharebite.ui.screens.activity

import androidx.compose.runtime.Composable
import com.app.sharebite.ui.components.PlaceholderScreen

@Composable
fun ActivityScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList()
) {
    PlaceholderScreen(
        title = "Aktivitas",
        subtitle = subtitle,
        actions = actions
    )
}