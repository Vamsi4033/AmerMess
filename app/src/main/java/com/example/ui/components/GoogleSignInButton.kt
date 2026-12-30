package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.amarmess.app.R
import com.example.ui.theme.LocalMessColors
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

@Composable
fun GoogleSignInButton(
  text: String,
  isLoading: Boolean,
  enabled: Boolean,
  errorFallbackMessage: String,
  onStart: () -> Unit,
  onCancel: () -> Unit,
  onIdToken: (String) -> Unit,
  onError: (String) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "google_sign_in_button",
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val messColors = LocalMessColors.current

  OutlinedButton(
    onClick = {
      if (!enabled || isLoading) return@OutlinedButton
      onStart()
      scope.launch {
        try {
          val activityContext = context.findActivity() ?: context
          val credentialManager = CredentialManager.create(activityContext)
          val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(
            context.getString(R.string.default_web_client_id)
          ).build()
          val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()
          val result = credentialManager.getCredential(
            context = activityContext,
            request = request,
          )
          val credential = result.credential
          if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
          ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            onIdToken(googleIdTokenCredential.idToken)
          } else {
            Log.e("GoogleSignIn", "Unexpected credential type: ${credential.type}")
            onError(errorFallbackMessage)
          }
        } catch (e: GetCredentialCancellationException) {
          Log.w("GoogleSignIn", "User cancelled Google Sign-In", e)
          onCancel()
        } catch (e: GetCredentialException) {
          Log.e("GoogleSignIn", "Google Sign-In failed: ${e.type}", e)
          onError(errorFallbackMessage)
        } catch (e: Exception) {
          Log.e("GoogleSignIn", "Unexpected error during Google Sign-In", e)
          onError(errorFallbackMessage)
        }
      }
    },
    enabled = enabled && !isLoading,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, messColors.border),
    colors = ButtonDefaults.outlinedButtonColors(
      containerColor = MaterialTheme.colorScheme.surface,
      contentColor = MaterialTheme.colorScheme.onSurface,
      disabledContainerColor = MaterialTheme.colorScheme.surface,
      disabledContentColor = messColors.secondaryText,
    ),
    modifier = modifier
      .fillMaxWidth()
      .height(50.dp)
      .testTag(testTag),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(18.dp),
          strokeWidth = 2.dp,
          color = MaterialTheme.colorScheme.primary,
        )
      } else {
        GoogleGLogo(modifier = Modifier.size(20.dp))
      }
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
fun GoogleGLogo(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val stroke = size.minDimension * 0.19f
    val inset = stroke / 2f
    val arcSize = Size(size.width - stroke, size.height - stroke)
    val topLeft = Offset(inset, inset)

    // Blue top-right & horizontal bar
    drawArc(
      color = Color(0xFF4285F4),
      startAngle = -35f,
      sweepAngle = 80f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Butt),
    )
    // Green bottom
    drawArc(
      color = Color(0xFF34A853),
      startAngle = 45f,
      sweepAngle = 105f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Butt),
    )
    // Yellow left
    drawArc(
      color = Color(0xFFFBBC05),
      startAngle = 150f,
      sweepAngle = 60f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Butt),
    )
    // Red top
    drawArc(
      color = Color(0xFFEA4335),
      startAngle = 210f,
      sweepAngle = 105f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = stroke, cap = StrokeCap.Butt),
    )
    // Blue horizontal bar from center to right edge
    drawLine(
      color = Color(0xFF4285F4),
      start = Offset(size.width * 0.50f, size.height * 0.50f),
      end = Offset(size.width - inset * 0.35f, size.height * 0.50f),
      strokeWidth = stroke,
      cap = StrokeCap.Butt,
    )
  }
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
