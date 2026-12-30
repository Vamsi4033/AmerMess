package com.example.features.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.HouseBowlLogo
import com.example.ui.strings.AppStrings
import com.example.ui.theme.LocalMessColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
  strings: AppStrings,
  onFinished: () -> Unit,
) {
  val messColors = LocalMessColors.current
  var hasFinished by remember { mutableStateOf(false) }

  val triggerFinish = {
    if (!hasFinished) {
      hasFinished = true
      onFinished()
    }
  }

  LaunchedEffect(Unit) {
    delay(1500)
    triggerFinish()
  }

  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = triggerFinish,
      )
      .padding(20.dp)
      .testTag("splash_screen"),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      HouseBowlLogo(
        modifier = Modifier.size(84.dp),
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = strings.appName,
        style = MaterialTheme.typography.headlineMedium,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        color = messColors.textAccentGreen,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = strings.tagline,
        style = MaterialTheme.typography.bodyMedium,
        color = messColors.secondaryText,
      )
    }
  }
}
