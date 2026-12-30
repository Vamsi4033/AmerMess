package com.example.features.mess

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.UserJoinRequestStatus
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MessOutlinedButton
import com.example.ui.components.MessPrimaryButton
import com.example.ui.strings.AppStrings
import com.example.ui.theme.LocalMessColors

@Composable
fun NoMessHomeScreen(
  strings: AppStrings,
  latestJoinRequestStatus: UserJoinRequestStatus? = null,
  onCreateMessClick: () -> Unit,
  onJoinMessClick: () -> Unit,
  onLogoutClick: (() -> Unit)? = null,
) {
  val messColors = LocalMessColors.current

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.navigationBars,
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      DeepGreenHeaderBand(
        title = strings.appName,
        subtitle = strings.tagline,
        trailingContent = if (onLogoutClick != null) {
          {
            IconButton(
              onClick = onLogoutClick,
              modifier = Modifier
                .size(48.dp)
                .testTag("no_mess_logout_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.Logout,
                contentDescription = strings.logoutRow,
                tint = MaterialTheme.colorScheme.onPrimary,
              )
            }
          }
        } else {
          null
        },
      )

      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.HomeWork,
          contentDescription = strings.noMessTitle,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(64.dp),
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
          text = strings.noMessTitle,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = strings.noMessSubtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = messColors.secondaryText,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )

        when (latestJoinRequestStatus?.status) {
          "rejected" -> {
            Spacer(modifier = Modifier.height(20.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = messColors.dueRedSoft,
              border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.35f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("no_mess_rejected_banner"),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Outlined.ErrorOutline,
                  contentDescription = null,
                  tint = messColors.dueRed,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = strings.joinRejectedBanner,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.dueRed,
                )
              }
            }
          }
          "pending" -> {
            Spacer(modifier = Modifier.height(20.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = messColors.warningAmberSoft,
              border = BorderStroke(1.dp, messColors.warningAmber.copy(alpha = 0.35f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("no_mess_pending_banner"),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Outlined.Schedule,
                  contentDescription = null,
                  tint = messColors.warningAmber,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = strings.joinPendingBanner,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(28.dp))
        MessPrimaryButton(
          text = strings.createNewMessBtn,
          onClick = onCreateMessClick,
          testTag = "no_mess_create_button",
        )
        Spacer(modifier = Modifier.height(12.dp))
        MessOutlinedButton(
          text = strings.joinWithCodeBtn,
          onClick = onJoinMessClick,
          testTag = "no_mess_join_button",
        )
      }
    }
  }
}
