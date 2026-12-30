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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AuthRepository
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.HouseBowlLogo
import com.example.ui.components.MessPrimaryButton
import com.example.ui.components.MessTextField
import com.example.ui.strings.AppStrings
import com.example.ui.theme.LocalMessColors
import com.example.viewmodel.AuthViewModel

@Composable
fun LoginScreen(
  strings: AppStrings,
  onLoginSuccess: () -> Unit,
  onNavigateToRegister: () -> Unit,
) {
  val authViewModel: AuthViewModel = viewModel(
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY])
        AuthViewModel(AuthRepository(app))
      }
    }
  )
  val authState by authViewModel.uiState.collectAsStateWithLifecycle()
  val messColors = LocalMessColors.current
  val snackbarHostState = remember { SnackbarHostState() }

  var email by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var showForgotDialog by remember { mutableStateOf(false) }
  var resetEmail by rememberSaveable { mutableStateOf("") }

  LaunchedEffect(authState.isAuthenticated) {
    if (authState.isAuthenticated) {
      onLoginSuccess()
    }
  }

  LaunchedEffect(authState.infoMessage) {
    val msg = authState.infoMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    authViewModel.clearMessages()
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    contentWindowInsets = WindowInsets.navigationBars,
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(innerPadding)
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 24.dp),
      verticalArrangement = Arrangement.Center,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        HouseBowlLogo(
          modifier = Modifier.size(36.dp),
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = strings.appName,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = messColors.textAccentGreen,
        )
      }

      Spacer(modifier = Modifier.height(28.dp))

      Text(
        text = strings.loginTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = strings.loginSub,
        style = MaterialTheme.typography.bodyMedium,
        color = messColors.secondaryText,
      )

      Spacer(modifier = Modifier.height(24.dp))

      MessTextField(
        value = email,
        onValueChange = {
          email = it
          if (authState.errorMessage != null) authViewModel.clearMessages()
        },
        label = strings.emailLabel,
        placeholder = strings.emailHint,
        leadingIcon = Icons.Outlined.Email,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        enabled = !authState.isBusy,
        testTag = "login_email_input",
      )

      Spacer(modifier = Modifier.height(14.dp))

      MessTextField(
        value = password,
        onValueChange = {
          password = it
          if (authState.errorMessage != null) authViewModel.clearMessages()
        },
        label = strings.passwordLabel,
        leadingIcon = Icons.Outlined.Lock,
        visualTransformation =
          if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        enabled = !authState.isBusy,
        trailingIcon = {
          IconButton(
            onClick = { passwordVisible = !passwordVisible },
            modifier = Modifier.testTag("login_password_toggle"),
          ) {
            Icon(
              imageVector =
                if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
              contentDescription = strings.passwordLabel,
              tint = messColors.secondaryText,
            )
          }
        },
        testTag = "login_password_input",
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(
          onClick = {
            resetEmail = email
            showForgotDialog = true
          },
          enabled = !authState.isBusy,
          modifier = Modifier.testTag("forgot_password_button"),
        ) {
          Text(
            text = strings.forgotPassword,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      if (authState.errorMessage != null) {
        Surface(
          color = messColors.dueRedSoft,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.25f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .testTag("login_error_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
              text = authState.errorMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = messColors.dueRed,
              fontWeight = FontWeight.Medium,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      MessPrimaryButton(
        text = strings.loginBtn,
        onClick = { authViewModel.loginWithEmail(email, password, strings) },
        enabled = !authState.isBusy,
        isLoading = authState.isEmailLoading,
        testTag = "login_submit_button",
      )

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = messColors.border)
        Text(
          text = strings.orDivider,
          style = MaterialTheme.typography.bodySmall,
          color = messColors.secondaryText,
          modifier = Modifier.padding(horizontal = 12.dp),
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = messColors.border)
      }

      Spacer(modifier = Modifier.height(16.dp))

      GoogleSignInButton(
        text = strings.continueWithGoogle,
        isLoading = authState.isGoogleLoading,
        enabled = !authState.isBusy,
        errorFallbackMessage = strings.errorGoogleSignInFailed,
        onStart = authViewModel::onGoogleSignInStarted,
        onCancel = authViewModel::onGoogleSignInCancelled,
        onIdToken = { idToken -> authViewModel.completeGoogleSignIn(idToken, strings) },
        onError = authViewModel::onGoogleSignInFailed,
        testTag = "login_google_button",
      )

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
      ) {
        TextButton(
          onClick = onNavigateToRegister,
          enabled = !authState.isBusy,
          modifier = Modifier.testTag("go_to_register_button"),
        ) {
          Text(
            text = strings.noAccountRegister,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = messColors.textAccentGreen,
          )
        }
      }
    }
  }

  if (showForgotDialog) {
    AlertDialog(
      onDismissRequest = { showForgotDialog = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = {
        Text(
          text = strings.resetPasswordTitle,
          style = MaterialTheme.typography.titleMedium,
        )
      },
      text = {
        Column {
          Text(
            text = strings.resetPasswordDesc,
            style = MaterialTheme.typography.bodyMedium,
            color = messColors.secondaryText,
          )
          Spacer(modifier = Modifier.height(12.dp))
          MessTextField(
            value = resetEmail,
            onValueChange = { resetEmail = it },
            label = strings.emailLabel,
            placeholder = strings.emailHint,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            showForgotDialog = false
            authViewModel.sendPasswordReset(resetEmail, strings)
          },
        ) {
          Text(strings.sendResetLink, color = MaterialTheme.colorScheme.primary)
        }
      },
      dismissButton = {
        TextButton(onClick = { showForgotDialog = false }) {
          Text(strings.cancelBtn, color = messColors.secondaryText)
        }
      },
    )
  }
}
