package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
  primary = TealPrimary,
  onPrimary = Color.White,
  primaryContainer = TealContainer,
  onPrimaryContainer = TealOnContainer,
  secondary = AmberAccent,
  onSecondary = Color.White,
  secondaryContainer = AmberContainer,
  onSecondaryContainer = AmberOnContainer,
  error = TapRed,
  onError = Color.White,
  errorContainer = TapRedContainer,
  onErrorContainer = TapRedOnContainer,
  background = IvoryBackground,
  onBackground = InkPrimary,
  surface = IvorySurface,
  onSurface = InkPrimary,
  surfaceVariant = IvorySurfaceVariant,
  onSurfaceVariant = InkSecondary,
  outline = SoftOutline,
  outlineVariant = SoftOutline,
)

private val DarkColors = darkColorScheme(
  primary = TealPrimaryLight,
  onPrimary = Color(0xFF00201C),
  primaryContainer = TealDarkContainer,
  onPrimaryContainer = TealOnDarkContainer,
  secondary = AmberLight,
  onSecondary = Color(0xFF2B1700),
  secondaryContainer = AmberDarkContainer,
  onSecondaryContainer = AmberOnDarkContainer,
  error = Color(0xFFFF6B67),
  onError = Color(0xFF3E0504),
  errorContainer = TapRedDarkContainer,
  onErrorContainer = TapRedOnDarkContainer,
  background = SlateBackground,
  onBackground = CloudPrimary,
  surface = SlateSurface,
  onSurface = CloudPrimary,
  surfaceVariant = SlateSurfaceVariant,
  onSurfaceVariant = CloudSecondary,
  outline = SlateOutline,
  outlineVariant = SlateOutline,
)

private val VirtualManShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VirtualManTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = if (darkTheme) DarkColors else LightColors,
    typography = AppTypography,
    shapes = VirtualManShapes,
    content = content,
  )
}
