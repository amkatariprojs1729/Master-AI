package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MasterLightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = CreamSurface,
    primaryContainer = SageContainer,
    onPrimaryContainer = OnSageContainer,
    secondary = WarmAmber,
    onSecondary = CreamSurface,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = OnAmberContainer,
    tertiary = Terracotta,
    onTertiary = CreamSurface,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = OnTerracottaContainer,
    background = CreamBackground,
    onBackground = InkCharcoal,
    surface = CreamSurface,
    onSurface = InkCharcoal,
    surfaceVariant = ParchmentSurface,
    onSurfaceVariant = MutedMoss,
    surfaceContainerLowest = CreamSurface,
    surfaceContainerLow = CreamBackground,
    surfaceContainer = ParchmentSurface,
    surfaceContainerHigh = ParchmentVariant,
    outline = WarmOutline,
    outlineVariant = WarmOutlineSubtle,
    error = Terracotta,
    onError = CreamSurface,
    errorContainer = TerracottaContainer,
    onErrorContainer = OnTerracottaContainer
)

private val MasterDarkColorScheme = darkColorScheme(
    primary = SoftSage,
    onPrimary = OnSoftSage,
    primaryContainer = DeepForestContainer,
    onPrimaryContainer = OnDeepForestContainer,
    secondary = SoftAmber,
    onSecondary = OnAmberContainer,
    secondaryContainer = DarkAmberContainer,
    onSecondaryContainer = OnDarkAmberContainer,
    tertiary = SoftTerracotta,
    onTertiary = OnTerracottaContainer,
    tertiaryContainer = DarkTerracottaContainer,
    onTertiaryContainer = OnDarkTerracottaContainer,
    background = PineNightBackground,
    onBackground = CreamInk,
    surface = PineNightSurface,
    onSurface = CreamInk,
    surfaceVariant = PineNightCard,
    onSurfaceVariant = MutedSageInk,
    surfaceContainerLowest = PineNightBackground,
    surfaceContainerLow = PineNightSurface,
    surfaceContainer = PineNightCard,
    surfaceContainerHigh = PineNightVariant,
    outline = PineOutline,
    outlineVariant = PineNightVariant,
    error = SoftTerracotta,
    onError = OnTerracottaContainer,
    errorContainer = DarkTerracottaContainer,
    onErrorContainer = OnDarkTerracottaContainer
)

val MasterAiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MasterAiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MasterDarkColorScheme else MasterLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MasterAiTypography,
        shapes = MasterAiShapes,
        content = content
    )
}
