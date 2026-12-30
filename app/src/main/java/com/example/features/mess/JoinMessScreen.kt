package com.example.features.mess

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MessCard
import com.example.ui.components.MessOutlinedButton
import com.example.ui.components.MessPrimaryButton
import com.example.ui.strings.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMessColors

@Composable
fun JoinMessScreen(
  strings: AppStrings,
  isSubmitted: Boolean,
  isLoading: Boolean,
  errorMessage: String?,
  onBackClick: () -> Unit,
  onSubmitJoinRequest: (String) -> Unit,
  onClearError: () -> Unit,
) {
  val messColors = LocalMessColors.current
  val snackbarHostState = remember { SnackbarHostState() }
  var code by rememberSaveable { mutableStateOf("") }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    contentWindowInsets = WindowInsets.navigationBars,
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      DeepGreenHeaderBand(
        title = strings.joinMessTitle,
        onBackClick = {
          if (!isLoading) onBackClick()
        },
      )

      Column(
        modifier = Modifier
          .fillMaxSize()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
      ) {
        if (!isSubmitted) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = strings.enterInviteCodeLabel,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(16.dp))

          InvitationCodeBoxesInput(
            value = code,
            enabled = !isLoading,
            onValueChange = { raw ->
              val filtered = raw.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(10)
              code = filtered
              if (errorMessage != null) onClearError()
            },
          )

          if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = messColors.dueRedSoft,
              border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.35f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("join_mess_error_banner"),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Outlined.ErrorOutline,
                  contentDescription = null,
                  tint = messColors.dueRed,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = errorMessage,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.dueRed,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(24.dp))
          MessPrimaryButton(
            text = strings.sendJoinRequestBtn,
            isLoading = isLoading,
            onClick = { onSubmitJoinRequest(code) },
            testTag = "send_join_request_button",
          )
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = strings.joinManagerApprovalNote,
            style = MaterialTheme.typography.bodySmall,
            color = messColors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        } else {
          Spacer(modifier = Modifier.height(16.dp))
          MessCard(contentPadding = PaddingValues(24.dp)) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = strings.requestSentTitle,
                tint = messColors.warningAmber,
                modifier = Modifier.size(56.dp),
              )
              Spacer(modifier = Modifier.height(16.dp))
              Text(
                text = strings.requestSentTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = strings.requestSentDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = messColors.secondaryText,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(24.dp))
              MessOutlinedButton(
                text = strings.backToHomeBtn,
                onClick = onBackClick,
                testTag = "join_waiting_back_button",
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun InvitationCodeBoxesInput(
  value: String,
  enabled: Boolean,
  onValueChange: (String) -> Unit,
) {
  val messColors = LocalMessColors.current

  BasicTextField(
    value = value,
    onValueChange = onValueChange,
    enabled = enabled,
    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
    singleLine = true,
    textStyle = TextStyle(color = MaterialTheme.colorScheme.background.copy(alpha = 0f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("join_code_input"),
    decorationBox = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        for (index in 0 until 10) {
          val char = value.getOrNull(index)?.toString() ?: ""
          val isActive = enabled && index == value.length && value.length < 10
          val borderColor = when {
            isActive -> MaterialTheme.colorScheme.primary
            char.isNotEmpty() -> messColors.textAccentGreen
            else -> messColors.border
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(if (isActive) 2.dp else 1.dp, borderColor),
            modifier = Modifier
              .weight(1f)
              .aspectRatio(0.75f),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = char,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    },
  )
}
