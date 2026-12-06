package com.app.sharebite.ui.screens.pickup

import androidx.compose.runtime.Composable
import com.app.sharebite.ui.components.PlaceholderScreen

@Composable
fun PickupStatusScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList()
) {
    PlaceholderScreen(
        title = "Status Pengambilan",
        subtitle = subtitle,
        actions = actions
    )
}