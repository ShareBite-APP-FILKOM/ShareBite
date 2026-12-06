package com.app.sharebite.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

private data class BottomNavItem(
    val label: String,
    val route: String,
    val icon: ImageVector
)

private val bottomNavItems = listOf(

    BottomNavItem(
        label = "Beranda",
        route = Screen.HOME,
        icon = Icons.Outlined.Home
    ),

    BottomNavItem(
        label = "Aktivitas",
        route = Screen.ACTIVITY,
        icon = Icons.Outlined.ListAlt
    ),

    BottomNavItem(
        label = "Bagikan",
        route = Screen.UPLOAD,
        icon = Icons.Outlined.Add
    ),

    BottomNavItem(
        label = "Riwayat",
        route = Screen.HISTORY,
        icon = Icons.Outlined.History
    ),

    BottomNavItem(
        label = "Profil",
        route = Screen.PROFILE,
        icon = Icons.Outlined.PersonOutline
    )
)

@Composable
fun BottomNavigationBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {

    val colors = MaterialTheme.colorScheme

    NavigationBar(
        containerColor = colors.background,
        tonalElevation = 0.dp
    ) {

        bottomNavItems.forEach { item ->

            val isSelected =
                currentRoute == item.route ||
                        (
                                item.route == Screen.ACTIVITY &&
                                        currentRoute == Screen.INCOMING_REQUESTS
                                )

            NavigationBarItem(

                selected = isSelected,

                onClick = {
                    onNavigate(item.route)
                },

                icon = {

                    if (item.route == Screen.UPLOAD) {

                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(
                                    color = colors.primary,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {

                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = colors.onPrimary
                            )
                        }

                    } else {

                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label
                        )
                    }
                },

                label = {
                    Text(
                        text = item.label,
                        style = MaterialTheme
                            .typography.labelSmall
                    )
                },

                alwaysShowLabel = true,

                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.primary,
                    selectedTextColor = colors.primary,
                    unselectedIconColor =
                        colors.onSurfaceVariant,
                    unselectedTextColor =
                        colors.onSurfaceVariant,
                    indicatorColor =
                        if (item.route == Screen.UPLOAD)
                            Color.Transparent
                        else
                            colors.primaryContainer
                )
            )
        }
    }
}
