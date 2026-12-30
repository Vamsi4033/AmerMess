package com.example.features.auth

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import coil.compose.AsyncImage
import com.example.data.AuthRepository
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.HouseBowlLogo
import com.example.ui.components.MessPrimaryButton
import com.example.ui.components.MessTextField
import com.example.ui.theme.flatCornerShape
import com.example.ui.strings.AppStrings
import com.example.ui.theme.LocalMessColors
import com.example.viewmodel.AuthViewModel

@Composable
fun RegistrationScreen(
  strings: AppStrings,
  onRegisterSuccess: () -> Unit,
  onNavigateToLogin: () -> Unit,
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

  var fullName by rememberSaveable { mutableStateOf("") }
  var phone by rememberSaveable { mutableStateOf("") }
  var email by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var selectedPhotoUri by rememberSaveable { mutableStateOf<Uri?>(null) }

  val context = LocalContext.current
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri ->
      if (uri != null) {
        selectedPhotoUri = uri
      }
    },
  )

  LaunchedEffect(authState.isAuthenticated) {
    if (authState.isAuthenticated) {
      authState.registrationPhotoWarning?.let { warning ->
        Toast.makeText(context, warning, Toast.LENGTH_LONG).show()
      }
      onRegisterSuccess()
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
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
      Spacer(modifier = Modifier.height(20.dp))
      Text(
        text = strings.registerTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = strings.registerSub,
        style = MaterialTheme.typography.bodyMedium,
        color = messColors.secondaryText,
      )
      Spacer(modifier = Modifier.height(20.dp))

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 20.dp),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .clip(flatCornerShape(10, 16))
            .clickable(enabled = !authState.isBusy) {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            }
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("register_photo_picker"),
        ) {
          Surface(
            shape = CircleShape,
            color = messColors.advanceGreenSoft,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.size(88.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.fillMaxSize(),
            ) {
              if (selectedPhotoUri != null) {
                AsyncImage(
                  model = selectedPhotoUri,
                  contentDescription = strings.addPhotoLabel,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                )
              } else {
                Icon(
                  imageVector = Icons.Outlined.CameraAlt,
                  contentDescription = strings.addPhotoLabel,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(30.dp),
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = strings.addPhotoLabel,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = messColors.textAccentGreen,
          )
        }
      }

      MessTextField(
        value = fullName,
        onValueChange = {
          fullName = it
          if (authState.errorMessage != null) authViewModel.clearMessages()
        },
        label = strings.fullNameLabel,
        leadingIcon = Icons.Outlined.Person,
        enabled = !authState.isBusy,
        testTag = "register_name_input",
      )
      Spacer(modifier = Modifier.height(14.dp))

      MessTextField(
        value = phone,
        onValueChange = {
          phone = it
          if (authState.errorMessage != null) authViewModel.clearMessages()
        },
        label = strings.phoneLabel,
        placeholder = strings.phoneHint,
        leadingIcon = Icons.Outlined.Phone,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        enabled = !authState.isBusy,
        testTag = "register_phone_input",
      )
      Spacer(modifier = Modifier.height(14.dp))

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
        testTag = "register_email_input",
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
          IconButton(onClick = { passwordVisible = !passwordVisible }) {
            Icon(
              imageVector =
                if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
              contentDescription = strings.passwordLabel,
              tint = messColors.secondaryText,
            )
          }
        },
        testTag = "register_password_input",
      )

      Spacer(modifier = Modifier.height(16.dp))

      if (authState.errorMessage != null) {
        Surface(
          color = messColors.dueRedSoft,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.25f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .testTag("register_error_banner"),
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

      MessPrimaryButton(
        text = strings.registerBtn,
        onClick = {
          authViewModel.registerWithEmail(
            fullName = fullName,
            phone = phone,
            email = email,
            password = password,
            confirmPassword = null,
            photoUri = selectedPhotoUri,
            strings = strings,
          )
        },
        enabled = !authState.isBusy,
        isLoading = authState.isEmailLoading,
        testTag = "register_submit_button",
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
        testTag = "register_google_button",
      )

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
      ) {
        TextButton(
          onClick = onNavigateToLogin,
          enabled = !authState.isBusy,
          modifier = Modifier.testTag("back_to_login_button"),
        ) {
          Text(
            text = strings.alreadyHaveAccount,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = messColors.textAccentGreen,
          )
        }
      }
    }
  }
}
