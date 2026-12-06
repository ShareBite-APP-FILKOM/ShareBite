package com.app.sharebite.ui.screens.upload

import androidx.compose.runtime.Composable
import com.app.sharebite.ui.components.PlaceholderScreen

@Composable
fun UploadScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList()
) {
    PlaceholderScreen(
        title = "Unggah Makanan",
        subtitle = subtitle,
        actions = actions
    )
}