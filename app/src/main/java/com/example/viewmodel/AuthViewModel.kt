package com.example.viewmodel

import android.net.Uri
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthRepository
import com.example.ui.strings.AppStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
  val isEmailLoading: Boolean = false,
  val isGoogleLoading: Boolean = false,
  val errorMessage: String? = null,
  val infoMessage: String? = null,
  val registrationPhotoWarning: String? = null,
  val isAuthenticated: Boolean = false,
) {
  val isBusy: Boolean
    get() = isEmailLoading || isGoogleLoading
}

class AuthViewModel(
  private val repository: AuthRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(AuthUiState())
  val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

  fun clearMessages() {
    _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
  }

  fun loginWithEmail(
    email: String,
    password: String,
    strings: AppStrings,
  ) {
    if (_uiState.value.isBusy) return
    val cleanEmail = email.trim()

    val validationError = when {
      cleanEmail.isEmpty() -> strings.errorEmptyEmail
      !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> strings.errorInvalidEmail
      password.isEmpty() -> strings.errorEmptyPassword
      else -> null
    }
    if (validationError != null) {
      _uiState.update { it.copy(errorMessage = validationError, infoMessage = null) }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isEmailLoading = true, errorMessage = null, infoMessage = null) }
      val result = repository.loginWithEmail(cleanEmail, password)
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(isEmailLoading = false, isAuthenticated = true, errorMessage = null)
          }
        },
        onFailure = { error ->
          _uiState.update {
            it.copy(
              isEmailLoading = false,
              errorMessage = mapLoginError(error, strings),
            )
          }
        },
      )
    }
  }

  fun registerWithEmail(
    fullName: String,
    phone: String,
    email: String,
    password: String,
    confirmPassword: String?,
    photoUri: Uri? = null,
    strings: AppStrings,
  ) {
    if (_uiState.value.isBusy) return
    val cleanName = fullName.trim()
    val cleanPhone = phone.trim()
    val cleanEmail = email.trim()

    val validationError = when {
      cleanName.isEmpty() -> strings.errorEmptyName
      cleanPhone.isEmpty() -> strings.errorEmptyPhone
      cleanEmail.isEmpty() -> strings.errorEmptyEmail
      !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() -> strings.errorInvalidEmail
      password.length < 6 -> strings.errorWeakPassword
      confirmPassword != null && password != confirmPassword -> strings.errorPasswordMismatch
      else -> null
    }
    if (validationError != null) {
      _uiState.update { it.copy(errorMessage = validationError, infoMessage = null) }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(isEmailLoading = true, errorMessage = null, infoMessage = null) }
      val result = repository.registerWithEmail(
        name = cleanName,
        phone = cleanPhone,
        email = cleanEmail,
        password = password,
        photoUri = photoUri,
      )
      result.fold(
        onSuccess = { outcome ->
          _uiState.update {
            it.copy(
              isEmailLoading = false,
              isAuthenticated = true,
              errorMessage = null,
              registrationPhotoWarning = if (outcome.photoSaveFailed) strings.photoUploadFailedError else null,
            )
          }
        },
        onFailure = { error ->
          _uiState.update {
            it.copy(
              isEmailLoading = false,
              errorMessage = mapRegistrationError(error, strings),
            )
          }
        },
      )
    }
  }

  fun onGoogleSignInStarted() {
    _uiState.update { it.copy(isGoogleLoading = true, errorMessage = null, infoMessage = null) }
  }

  fun onGoogleSignInCancelled() {
    _uiState.update { it.copy(isGoogleLoading = false) }
  }

  fun onGoogleSignInFailed(message: String) {
    _uiState.update { it.copy(isGoogleLoading = false, errorMessage = message) }
  }

  fun completeGoogleSignIn(idToken: String, strings: AppStrings) {
    viewModelScope.launch {
      _uiState.update { it.copy(isGoogleLoading = true, errorMessage = null, infoMessage = null) }
      val result = repository.signInWithGoogleIdToken(idToken)
      result.fold(
        onSuccess = {
          _uiState.update {
            it.copy(isGoogleLoading = false, isAuthenticated = true, errorMessage = null)
          }
        },
        onFailure = { error ->
          val msg = if (AuthRepository.isNetworkFailure(error)) {
            strings.errorNetworkProblem
          } else {
            strings.errorGoogleSignInFailed
          }
          _uiState.update { it.copy(isGoogleLoading = false, errorMessage = msg) }
        },
      )
    }
  }

  fun sendPasswordReset(email: String, strings: AppStrings) {
    val cleanEmail = email.trim()
    if (cleanEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
      _uiState.update { it.copy(errorMessage = strings.errorInvalidEmail) }
      return
    }
    viewModelScope.launch {
      val result = repository.sendPasswordReset(cleanEmail)
      result.fold(
        onSuccess = {
          _uiState.update { it.copy(infoMessage = strings.resetSentMsg, errorMessage = null) }
        },
        onFailure = { error ->
          _uiState.update { it.copy(errorMessage = mapLoginError(error, strings)) }
        },
      )
    }
  }

  private fun mapLoginError(error: Throwable, strings: AppStrings): String =
    when {
      AuthRepository.isNetworkFailure(error) -> strings.errorNetworkProblem
      AuthRepository.isUserNotFound(error) -> strings.errorUserNotFound
      AuthRepository.isInvalidEmail(error) -> strings.errorInvalidEmail
      AuthRepository.isWrongPassword(error) -> strings.errorWrongPassword
      else -> strings.errorGenericLogin
    }

  private fun mapRegistrationError(error: Throwable, strings: AppStrings): String =
    when {
      AuthRepository.isNetworkFailure(error) -> strings.errorNetworkProblem
      AuthRepository.isEmailAlreadyInUse(error) -> strings.errorEmailInUse
      AuthRepository.isWeakPassword(error) -> strings.errorWeakPassword
      AuthRepository.isInvalidEmail(error) -> strings.errorInvalidEmail
      else -> strings.errorGenericRegister
    }
}
