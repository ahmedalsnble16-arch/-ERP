package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = CocoaPrimary,
    onPrimary = OnCocoaPrimary,
    primaryContainer = BiscuitContainer,
    onPrimaryContainer = OnBiscuitContainer,
    secondary = BriocheAmber,
    onSecondary = OnBriocheAmber,
    secondaryContainer = CreamGoldContainer,
    onSecondaryContainer = OnCreamGoldContainer,
    tertiary = PistachioSage,
    onTertiary = OnPistachioSage,
    tertiaryContainer = MintContainer,
    onTertiaryContainer = OnMintContainer,
    error = TerracottaError,
    onError = OnTerracottaError,
    errorContainer = BlushErrorContainer,
    onErrorContainer = OnBlushErrorContainer,
    background = FlourParchment,
    onBackground = EspressoInk,
    surface = CardWhite,
    onSurface = EspressoInk,
    surfaceVariant = WarmSandVariant,
    onSurfaceVariant = TaupeMuted,
    outline = OutlineWarm,
    outlineVariant = OutlineSubtle
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkCaramelPrimary,
    onPrimary = DarkOnCaramel,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkAmberSecondary,
    onSecondary = DarkOnCaramel,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkSageTertiary,
    onTertiary = DarkEspressoBg,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = TerracottaError,
    onError = OnTerracottaError,
    errorContainer = BlushErrorContainer,
    onErrorContainer = OnBlushErrorContainer,
    background = DarkEspressoBg,
    onBackground = DarkOnSurface,
    surface = DarkRoastSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceVariant
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AbuLaithErpTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
