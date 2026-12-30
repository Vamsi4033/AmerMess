package com.example.features.mess

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MessCard
import com.example.ui.components.MessOutlinedButton
import com.example.ui.components.MessPrimaryButton
import com.example.ui.components.MessTextField
import com.example.ui.strings.AppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMessColors
import kotlinx.coroutines.launch

@Composable
fun CreateMessScreen(
  strings: AppStrings,
  language: AppLanguage,
  invitationCode: String,
  isCodeGenerated: Boolean,
  createdMessName: String,
  isLoading: Boolean,
  errorMessage: String?,
  onBackClick: () -> Unit,
  onCreateMess: (name: String, address: String) -> Unit,
  onClearError: () -> Unit,
  onGoToDashboard: () -> Unit,
) {
  val messColors = LocalMessColors.current
  val snackbarHostState = remember { SnackbarHostState() }
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var messName by rememberSaveable { mutableStateOf("") }
  var messAddress by rememberSaveable { mutableStateOf("") }

  BackHandler(enabled = isCodeGenerated) {
    onGoToDashboard()
  }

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
        title = if (isCodeGenerated) strings.messCreatedTitle else strings.createMessTitle,
        onBackClick = {
          if (isCodeGenerated) {
            onGoToDashboard()
          } else if (!isLoading) {
            onBackClick()
          }
        },
      )

      Column(
        modifier = Modifier
          .fillMaxSize()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
      ) {
        if (!isCodeGenerated) {
          MessTextField(
            value = messName,
            onValueChange = {
              messName = it
              if (errorMessage != null) onClearError()
            },
            label = strings.messNameLabel,
            placeholder = if (language == AppLanguage.BN) "যেমন: আনন্দ নিবাস মেস" else "e.g. Ananda Nibash Mess",
            leadingIcon = Icons.Outlined.Home,
            enabled = !isLoading,
            testTag = "create_mess_name_input",
          )
          Spacer(modifier = Modifier.height(14.dp))
          MessTextField(
            value = messAddress,
            onValueChange = {
              messAddress = it
              if (errorMessage != null) onClearError()
            },
            label = strings.messAddressLabel,
            placeholder = if (language == AppLanguage.BN) "যেমন: মিরপুর ১০, ঢাকা" else "e.g. Mirpur 10, Dhaka",
            leadingIcon = Icons.Outlined.LocationOn,
            enabled = !isLoading,
            testTag = "create_mess_address_input",
          )

          if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = messColors.dueRedSoft,
              border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.35f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("create_mess_error_banner"),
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

          Spacer(modifier = Modifier.height(16.dp))

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = messColors.advanceGreenSoft,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = strings.creatorBecomesManagerNote,
                style = MaterialTheme.typography.bodySmall,
                color = messColors.textAccentGreen,
              )
            }
          }

          Spacer(modifier = Modifier.height(24.dp))
          MessPrimaryButton(
            text = strings.createMessSubmitBtn,
            isLoading = isLoading,
            onClick = { onCreateMess(messName, messAddress) },
            testTag = "create_mess_submit_button",
          )
        } else {
          Spacer(modifier = Modifier.height(12.dp))
          MessCard(contentPadding = PaddingValues(20.dp)) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = strings.messCreatedTitle,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
              )
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = createdMessName.ifBlank { messName },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = strings.invitationCodeLabel,
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
              Spacer(modifier = Modifier.height(16.dp))
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.5.dp, messColors.border),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = invitationCode,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 26.sp,
                  letterSpacing = 2.sp,
                  color = messColors.textAccentGreen,
                  textAlign = TextAlign.Center,
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
                    .testTag("generated_invitation_code"),
                )
              }
              Spacer(modifier = Modifier.height(20.dp))
              MessOutlinedButton(
                text = strings.copyCodeBtn,
                onClick = {
                  val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                  cm?.setPrimaryClip(ClipData.newPlainText("invite_code", invitationCode))
                  scope.launch { snackbarHostState.showSnackbar(strings.codeCopiedToast) }
                },
                testTag = "copy_invite_code_button",
              )
              Spacer(modifier = Modifier.height(10.dp))
              MessPrimaryButton(
                text = strings.goToDashboardBtn,
                onClick = onGoToDashboard,
                testTag = "go_to_manager_dashboard_button",
              )
            }
          }
        }
      }
    }
  }
}
