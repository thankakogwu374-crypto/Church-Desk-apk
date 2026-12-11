package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
  primary = NavyPrimary,
  onPrimary = NavyOnPrimary,
  primaryContainer = NavyPrimaryContainer,
  onPrimaryContainer = NavyOnPrimaryContainer,
  secondary = GoldAccent,
  onSecondary = NavyPrimary,
  secondaryContainer = GoldContainer,
  onSecondaryContainer = GoldOnContainer,
  tertiary = EmeraldSuccess,
  background = SanctuaryBgLight,
  onBackground = TextPrimaryLight,
  surface = SanctuarySurfaceLight,
  onSurface = TextPrimaryLight,
  surfaceVariant = SanctuarySurfaceVariantLight,
  onSurfaceVariant = TextSecondaryLight,
  outline = SanctuaryOutlineLight,
  error = CrimsonError,
  errorContainer = CrimsonErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
  primary = NavyPrimaryDark,
  onPrimary = NavyOnPrimaryDark,
  primaryContainer = NavyPrimaryContainerDark,
  onPrimaryContainer = NavyOnPrimaryContainer,
  secondary = GoldAccentDark,
  onSecondary = NavyPrimary,
  secondaryContainer = GoldContainerDark,
  onSecondaryContainer = GoldOnContainerDark,
  tertiary = EmeraldSuccess,
  background = SanctuaryBgDark,
  onBackground = TextPrimaryDark,
  surface = SanctuarySurfaceDark,
  onSurface = TextPrimaryDark,
  surfaceVariant = SanctuarySurfaceVariantDark,
  onSurfaceVariant = TextSecondaryDark,
  outline = SanctuaryOutlineDark,
  error = CrimsonError,
  errorContainer = CrimsonErrorContainer,
)

private val ChurchDeskShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
)

@Composable
fun ChurchDeskTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val darkTheme = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  MaterialTheme(
    colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
    typography = ChurchDeskTypography,
    shapes = ChurchDeskShapes,
    content = content,
  )
}
