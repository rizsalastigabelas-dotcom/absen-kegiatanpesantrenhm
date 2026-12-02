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
  primary = EmeraldPrimary,
  onPrimary = OnEmeraldPrimary,
  primaryContainer = EmeraldContainer,
  onPrimaryContainer = OnEmeraldContainer,
  secondary = GoldSecondary,
  onSecondary = OnGoldSecondary,
  secondaryContainer = GoldContainer,
  onSecondaryContainer = OnGoldContainer,
  tertiary = TealTertiary,
  onTertiary = OnTealTertiary,
  tertiaryContainer = TealContainer,
  onTertiaryContainer = OnTealContainer,
  background = IvoryBackground,
  onBackground = InkOnSurface,
  surface = IvoryBackground,
  onSurface = InkOnSurface,
  surfaceVariant = SurfaceMed,
  onSurfaceVariant = InkMuted,
  surfaceContainerLowest = IvoryBackground,
  surfaceContainerLow = SurfaceLow,
  surfaceContainer = SurfaceMed,
  surfaceContainerHigh = SurfaceHigh,
  outline = BorderOutline,
  outlineVariant = BorderSoft,
  error = CrimsonError,
  errorContainer = CrimsonContainer,
  onErrorContainer = OnCrimsonContainer,
)

private val DarkColorScheme = darkColorScheme(
  primary = DarkEmeraldPrimary,
  onPrimary = DarkOnEmeraldPrimary,
  primaryContainer = DarkEmeraldContainer,
  onPrimaryContainer = DarkOnEmeraldContainer,
  secondary = DarkGoldSecondary,
  onSecondary = DarkOnGoldSecondary,
  secondaryContainer = DarkGoldContainer,
  onSecondaryContainer = DarkOnGoldContainer,
  tertiary = TealTertiary,
  onTertiary = OnTealTertiary,
  background = DarkBackground,
  onBackground = DarkOnSurface,
  surface = DarkBackground,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceMed,
  onSurfaceVariant = DarkOnSurfaceMuted,
  surfaceContainerLowest = DarkBackground,
  surfaceContainerLow = DarkSurfaceLow,
  surfaceContainer = DarkSurfaceMed,
  surfaceContainerHigh = DarkSurfaceHigh,
  outline = BorderOutline,
  outlineVariant = DarkSurfaceHigh,
)

val PesantrenShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PesantrenTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = PesantrenTypography,
    shapes = PesantrenShapes,
    content = content,
  )
}
