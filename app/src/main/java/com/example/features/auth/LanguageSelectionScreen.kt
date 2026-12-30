package com.example.features.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.ui.components.MessPrimaryButton
import com.example.ui.strings.AppStrings
import com.example.ui.theme.LocalMessColors

@Composable
fun LanguageSelectionScreen(
  selectedLanguage: AppLanguage,
  strings: AppStrings,
  onSelectLanguage: (AppLanguage) -> Unit,
  onContinue: () -> Unit,
) {
  val messColors = LocalMessColors.current

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.navigationBars,
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(innerPadding)
        .padding(horizontal = 20.dp, vertical = 24.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(24.dp))
        Icon(
          imageVector = Icons.Outlined.Language,
          contentDescription = strings.chooseLanguage,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(36.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = strings.chooseLanguage,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = strings.chooseLanguageSub,
          style = MaterialTheme.typography.bodyMedium,
          color = messColors.secondaryText,
        )
        Spacer(modifier = Modifier.height(28.dp))

        LanguageOptionRow(
          title = strings.bengaliLabel,
          subtitle = if (selectedLanguage == AppLanguage.BN) "বাংলা (ডিফল্ট)" else "Bengali (Default)",
          selected = selectedLanguage == AppLanguage.BN,
          onClick = { onSelectLanguage(AppLanguage.BN) },
          testTag = "language_option_bn",
        )
        Spacer(modifier = Modifier.height(12.dp))
        LanguageOptionRow(
          title = strings.englishLabel,
          subtitle = "English",
          selected = selectedLanguage == AppLanguage.EN,
          onClick = { onSelectLanguage(AppLanguage.EN) },
          testTag = "language_option_en",
        )
      }

      MessPrimaryButton(
        text = strings.continueBtn,
        onClick = onContinue,
        testTag = "language_continue_button",
      )
    }
  }
}

@Composable
private fun LanguageOptionRow(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val messColors = LocalMessColors.current
  val borderColor = if (selected) MaterialTheme.colorScheme.primary else messColors.border
  val borderWidth = if (selected) 2.dp else 1.dp
  val bgColor = if (selected) messColors.advanceGreenSoft else MaterialTheme.colorScheme.surface

  Surface(
    onClick = onClick,
    shape = com.example.ui.theme.flatCornerShape(10, 16),
    color = bgColor,
    border = BorderStroke(borderWidth, borderColor),
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = if (selected) messColors.textAccentGreen else MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = messColors.secondaryText,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Icon(
        imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
        contentDescription = title,
        tint = if (selected) MaterialTheme.colorScheme.primary else messColors.border,
        modifier = Modifier.size(24.dp),
      )
    }
  }
}
