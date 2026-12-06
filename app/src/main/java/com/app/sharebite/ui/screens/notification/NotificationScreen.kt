package com.app.sharebite.ui.screens.notification

import androidx.compose.runtime.Composable
import com.app.sharebite.ui.components.PlaceholderScreen

@Composable
fun NotificationScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList()
) {
    PlaceholderScreen(
        title = "Notifikasi",
        subtitle = subtitle,
        actions = actions
    )
}