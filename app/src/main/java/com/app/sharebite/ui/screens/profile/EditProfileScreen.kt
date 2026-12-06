package com.app.sharebite.ui.screens.profile

import androidx.compose.runtime.Composable
import com.app.sharebite.ui.components.PlaceholderScreen

@Composable
fun EditProfileScreen(
    subtitle: String = "",
    actions: List<Pair<String, () -> Unit>> = emptyList()
) {
    PlaceholderScreen(
        title = "Edit Profil",
        subtitle = subtitle,
        actions = actions
    )
}