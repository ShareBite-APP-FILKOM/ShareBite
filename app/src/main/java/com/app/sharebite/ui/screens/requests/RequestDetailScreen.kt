package com.app.sharebite.ui.screens.requests

import androidx.compose.runtime.Composable
import com.app.sharebite.ui.components.PlaceholderScreen

@Composable
fun RequestDetailScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList()
) {
    PlaceholderScreen(
        title = "Detail Permintaan",
        subtitle = subtitle,
        actions = actions
    )
}