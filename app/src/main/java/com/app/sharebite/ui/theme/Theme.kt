package com.app.sharebite.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val ShareBiteColorScheme = lightColorScheme(
    primary = ShareBitePrimary,
    onPrimary = ShareBiteWhite,
    primaryContainer = ShareBiteLavender,
    onPrimaryContainer = ShareBiteDarkPurple,

    secondary = ShareBiteDarkPurple,
    onSecondary = ShareBiteWhite,
    secondaryContainer = ShareBiteLavender,
    onSecondaryContainer = ShareBiteDarkPurple,

    tertiary = ShareBiteGold,
    tertiaryContainer = ShareBiteAccent,
    onTertiaryContainer = ShareBiteTextPrimary,

    background = ShareBiteBackground,
    onBackground = ShareBiteTextPrimary,

    surface = ShareBiteSurface,
    onSurface = ShareBiteTextPrimary,

    surfaceVariant = ShareBiteSurfaceVariant,
    onSurfaceVariant = ShareBiteTextSecondary,

    outline = ShareBiteOutline,

    error = ShareBiteError,
    onError = ShareBiteWhite,
    errorContainer = ShareBiteErrorContainer
)

@Composable
fun ShareBiteTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ShareBiteColorScheme,
        typography = Typography,
        content = content
    )
}
