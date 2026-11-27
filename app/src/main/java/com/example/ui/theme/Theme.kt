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
    primary = OceanNavy,
    onPrimary = OnOceanNavy,
    primaryContainer = HorizonBlueContainer,
    onPrimaryContainer = OnHorizonBlueContainer,
    secondary = CoastalTeal,
    onSecondary = OnCoastalTeal,
    secondaryContainer = MintMistContainer,
    onSecondaryContainer = OnMintMistContainer,
    tertiary = TerracottaCoral,
    onTertiary = OnTerracottaCoral,
    tertiaryContainer = ApricotContainer,
    onTertiaryContainer = OnApricotContainer,
    background = WarmIvoryBackground,
    onBackground = OnWarmIvory,
    surface = PureCardSurface,
    onSurface = OnWarmIvory,
    surfaceVariant = SoftSandSurfaceVariant,
    onSurfaceVariant = OnSoftSandVariant,
    outline = CrispSandOutline,
    outlineVariant = SubtleOutlineVariant,
    error = StatusError,
    errorContainer = StatusErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = LuminousSky,
    onPrimary = OnLuminousSky,
    primaryContainer = DeepNavyContainer,
    onPrimaryContainer = OnDeepNavyContainer,
    secondary = AquaGlow,
    onSecondary = OnAquaGlow,
    secondaryContainer = DeepTealContainer,
    onSecondaryContainer = OnDeepTealContainer,
    tertiary = SoftCoralGlow,
    onTertiary = OnSoftCoralGlow,
    tertiaryContainer = DeepCoralContainer,
    onTertiaryContainer = OnDeepCoralContainer,
    background = NightSlateBackground,
    onBackground = OnNightSlate,
    surface = NightCardSurface,
    onSurface = OnNightSlate,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = OnNightSurfaceVariant,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    error = NightError,
    onError = OnNightError,
    errorContainer = NightErrorContainer,
    onErrorContainer = OnNightErrorContainer
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HoiNhapEnTheme(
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
