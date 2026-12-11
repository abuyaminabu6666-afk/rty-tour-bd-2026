package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ArenaDarkColorScheme = darkColorScheme(
  primary = BlazeAmber,
  onPrimary = OnBlazeAmber,
  primaryContainer = BlazeAmberContainer,
  onPrimaryContainer = BlazeGold,
  secondary = ElectricCyan,
  onSecondary = Color(0xFF001F29),
  secondaryContainer = Color(0xFF0E2B3D),
  onSecondaryContainer = ElectricCyan,
  tertiary = VictoryGreen,
  onTertiary = Color(0xFF002110),
  tertiaryContainer = VictoryGreenContainer,
  onTertiaryContainer = VictoryGreen,
  error = LiveCrimson,
  onError = Color.White,
  errorContainer = LiveCrimsonContainer,
  onErrorContainer = Color(0xFFFFB3C0),
  background = ObsidianBg,
  onBackground = TextPrimary,
  surface = ObsidianSurface,
  onSurface = TextPrimary,
  surfaceVariant = ObsidianSurfaceVariant,
  onSurfaceVariant = TextSecondary,
  outline = ObsidianOutline,
  outlineVariant = Color(0xFF232E45),
)

private val ArenaLightColorScheme = lightColorScheme(
  primary = LightBlazePrimary,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFFFE5D0),
  onPrimaryContainer = Color(0xFF4A1B00),
  secondary = Color(0xFF006780),
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFD2F3FF),
  onSecondaryContainer = Color(0xFF001F28),
  tertiary = Color(0xFF006D3B),
  onTertiary = Color.White,
  tertiaryContainer = Color(0xFFC8F7DC),
  onTertiaryContainer = Color(0xFF00210F),
  error = Color(0xFFBA1A1A),
  onError = Color.White,
  background = LightBg,
  onBackground = LightTextPrimary,
  surface = LightSurface,
  onSurface = LightTextPrimary,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightTextSecondary,
  outline = LightOutline,
)

private val ArenaShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TournamentHubTheme(
  darkTheme: Boolean = true, // Esports Arena dark-first aesthetic
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) ArenaDarkColorScheme else ArenaLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = ArenaShapes,
    content = content,
  )
}
