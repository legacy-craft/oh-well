package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ClubDarkColorScheme = darkColorScheme(
    primary = AntiqueBrass,
    onPrimary = ClubBaizeDeep,
    primaryContainer = ClubSurfaceElevated,
    onPrimaryContainer = AntiqueBrassBright,
    secondary = SafeEmerald,
    onSecondary = ClubBaizeDeep,
    secondaryContainer = ClubBaizeLight,
    onSecondaryContainer = IvoryText,
    tertiary = ClassicClubRed,
    onTertiary = IvoryText,
    background = ClubBaizeDeep,
    onBackground = IvoryText,
    surface = ClubSurfaceDark,
    onSurface = IvoryText,
    surfaceVariant = ClubSurfaceElevated,
    onSurfaceVariant = IvoryTextMuted,
    outline = AntiqueBrassDim,
    outlineVariant = BrassBorderSubtle,
    error = BustedRed,
    onError = IvoryText,
    errorContainer = BustedRedDark,
    onErrorContainer = IvoryText
)

private val ClubShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun OhWellTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ClubDarkColorScheme,
        typography = AppTypography,
        shapes = ClubShapes,
        content = content
    )
}
