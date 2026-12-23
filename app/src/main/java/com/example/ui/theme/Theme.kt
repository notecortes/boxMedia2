package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val DarkEditorialScheme = darkColorScheme(
    primary = AmberProjector,
    onPrimary = AmberOnPrimary,
    primaryContainer = AmberContainerDark,
    onPrimaryContainer = AmberOnContainerDark,
    secondary = TerracottaAccent,
    onSecondary = IvoryText,
    secondaryContainer = TerracottaContainerDark,
    onSecondaryContainer = IvoryText,
    tertiary = SageSubscription,
    onTertiary = ObsidianBg,
    tertiaryContainer = SageContainerDark,
    onTertiaryContainer = IvoryText,
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = CharcoalSurface,
    onSurface = IvoryText,
    surfaceVariant = GraphiteSurfaceVariant,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = GraphiteSurfaceVariant,
    surfaceContainerHigh = ElevatedGraphite,
    outline = SubtleOutlineDark,
    outlineVariant = GraphiteSurfaceVariant,
    error = ErrorCrimsonDark,
    onError = ObsidianBg
)

private val ColorMixLightElevated = androidx.compose.ui.graphics.Color(0xFFE6E1D5)

private val LightEditorialScheme = lightColorScheme(
    primary = DeepAmberLight,
    onPrimary = ParchmentSurface,
    primaryContainer = AmberContainerLight,
    onPrimaryContainer = AmberOnContainerLight,
    secondary = TerracottaLight,
    onSecondary = ParchmentSurface,
    secondaryContainer = TerracottaContainerLight,
    onSecondaryContainer = InkCharcoalText,
    tertiary = SageLight,
    onTertiary = ParchmentSurface,
    tertiaryContainer = SageContainerLight,
    onTertiaryContainer = InkCharcoalText,
    background = WarmPaperBg,
    onBackground = InkCharcoalText,
    surface = ParchmentSurface,
    onSurface = InkCharcoalText,
    surfaceVariant = SandSurfaceVariant,
    onSurfaceVariant = WarmGrayText,
    surfaceContainerLowest = ParchmentSurface,
    surfaceContainerLow = WarmPaperBg,
    surfaceContainer = SandSurfaceVariant,
    surfaceContainerHigh = ColorMixLightElevated,
    outline = SubtleOutlineLight,
    outlineVariant = SandSurfaceVariant,
    error = ErrorCrimsonLight,
    onError = ParchmentSurface
)

val BoxMediaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BoxMediaTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (isDark) DarkEditorialScheme else LightEditorialScheme,
        typography = BoxMediaTypography,
        shapes = BoxMediaShapes,
        content = content
    )
}
