package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val HorizonColorScheme =
  darkColorScheme(
    primary = SunsetAmber,
    onPrimary = DeepOceanBg,
    primaryContainer = SunsetCoral,
    onPrimaryContainer = WarmCream,
    secondary = SeafoamTeal,
    onSecondary = DeepOceanBg,
    secondaryContainer = DeepOceanSurfaceVariant,
    onSecondaryContainer = WarmCream,
    tertiary = WarmGold,
    onTertiary = DeepOceanBg,
    background = DeepOceanBg,
    onBackground = WarmCream,
    surface = DeepOceanSurface,
    onSurface = WarmCream,
    surfaceVariant = DeepOceanSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    error = TensionDanger,
    onError = WarmCream,
    outline = GlassBorder,
  )

private val HorizonShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun TideHorizonTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = HorizonColorScheme,
    typography = AppTypography,
    shapes = HorizonShapes,
    content = content,
  )
}
