package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class MessExtendedColors(
  val headerGreen: Color = DeepGreen,
  val textAccentGreen: Color = DarkGreenAccent,
  val border: Color = SubtleBorder,
  val secondaryText: Color = SecondaryText,
  val warningAmber: Color = WarningAmber,
  val warningAmberSoft: Color = WarningAmberSoft,
  val dueRed: Color = DueRed,
  val dueRedSoft: Color = DueRedSoft,
  val advanceGreenSoft: Color = AdvanceGreenSoft,
  val headerChipBg: Color = HeaderChipBg,
  val navInactiveGray: Color = NavInactiveGray,
)

val LocalMessColors = staticCompositionLocalOf { MessExtendedColors() }

private val FreshGreenLightColorScheme = lightColorScheme(
  primary = DeepGreen,
  onPrimary = PureWhite,
  primaryContainer = AdvanceGreenSoft,
  onPrimaryContainer = DarkGreenAccent,
  secondary = DarkGreenAccent,
  onSecondary = PureWhite,
  secondaryContainer = AdvanceGreenSoft,
  onSecondaryContainer = DarkGreenAccent,
  tertiary = WarningAmber,
  onTertiary = PureWhite,
  background = WarmOffWhite,
  onBackground = MainText,
  surface = PureWhite,
  onSurface = MainText,
  surfaceVariant = WarmOffWhite,
  onSurfaceVariant = SecondaryText,
  outline = SubtleBorder,
  outlineVariant = SubtleBorder,
  error = DueRed,
  onError = PureWhite,
  errorContainer = DueRedSoft,
  onErrorContainer = DueRed,
)

// Single toggle to switch between trial Flat 2D UI and the previous rounded/elevated style.
const val FLAT_2D_UI = false

fun flatCornerShape(flatDp: Int = 8, classicDp: Int = 12): RoundedCornerShape =
  RoundedCornerShape(if (FLAT_2D_UI) flatDp.dp else classicDp.dp)

@Composable
fun flatButtonElevation() = if (FLAT_2D_UI) {
  androidx.compose.material3.ButtonDefaults.buttonElevation(
    defaultElevation = 0.dp,
    pressedElevation = 0.dp,
    focusedElevation = 0.dp,
    hoveredElevation = 0.dp,
    disabledElevation = 0.dp,
  )
} else {
  androidx.compose.material3.ButtonDefaults.buttonElevation()
}

val MessShapes = if (FLAT_2D_UI) {
  Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp),
  )
} else {
  Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )
}

@Composable
fun MessBondhuTheme(
  darkStatusBarIcons: Boolean = true,
  content: @Composable () -> Unit,
) {
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
          darkStatusBarIcons
      }
    }
  }

  CompositionLocalProvider(LocalMessColors provides MessExtendedColors()) {
    MaterialTheme(
      colorScheme = FreshGreenLightColorScheme,
      typography = MessTypography,
      shapes = MessShapes,
      content = content,
    )
  }
}
