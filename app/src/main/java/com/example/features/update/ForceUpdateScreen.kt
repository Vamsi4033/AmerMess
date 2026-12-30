package com.example.features.update

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AppUpdateConfig
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MessCard
import com.example.ui.strings.AppStrings
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import kotlinx.coroutines.launch

@Composable
fun ForceUpdateScreen(
  strings: AppStrings,
  currentVersionName: String,
  currentVersionCode: Int,
  updateConfig: AppUpdateConfig,
  isCheckingUpdate: Boolean,
  onCheckAgain: () -> Unit,
  onLogout: () -> Unit,
) {
  // Block system Back so signed-in users cannot bypass the mandatory update gate.
  BackHandler(enabled = true) {}

  val context = LocalContext.current
  val messColors = LocalMessColors.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val releaseNotes = if (strings.isBn) {
    updateConfig.releaseNotesBn.ifBlank { updateConfig.releaseNotesEn }
  } else {
    updateConfig.releaseNotesEn.ifBlank { updateConfig.releaseNotesBn }
  }

  val targetVersionLabel = buildString {
    append("v")
    append(updateConfig.latestVersionName.ifBlank { updateConfig.latestVersionCode.toString() })
    if (updateConfig.latestVersionCode > 0) {
      append(" (")
      append(updateConfig.latestVersionCode)
      append(")")
    }
  }
  val currentVersionDisplay = "v${currentVersionName.ifBlank { currentVersionCode.toString() }} ($currentVersionCode)"

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
      DeepGreenHeaderBand(
        title = strings.appName,
        subtitle = strings.tagline,
        badgeText = strings.forceUpdateBadge,
      )

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 20.dp),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp),
        ) {
          MessCard(contentPadding = PaddingValues(20.dp)) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(72.dp)
                  .clip(CircleShape)
                  .background(messColors.advanceGreenSoft),
              ) {
                Icon(
                  imageVector = Icons.Filled.SystemUpdate,
                  contentDescription = strings.forceUpdateTitle,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(36.dp),
                )
              }

              Spacer(modifier = Modifier.height(14.dp))

              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(messColors.warningAmberSoft)
                  .padding(horizontal = 12.dp, vertical = 6.dp),
              ) {
                Text(
                  text = strings.forceUpdateBadge,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = messColors.warningAmber,
                )
              }

              Spacer(modifier = Modifier.height(12.dp))

              Text(
                text = strings.forceUpdateTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
              )

              Spacer(modifier = Modifier.height(8.dp))

              Text(
                text = strings.forceUpdateSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = messColors.secondaryText,
                textAlign = TextAlign.Center,
              )

              Spacer(modifier = Modifier.height(18.dp))
              HorizontalDivider(color = messColors.border)
              Spacer(modifier = Modifier.height(14.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = strings.currentVersionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = messColors.secondaryText,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = currentVersionDisplay,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("force_update_current_version"),
                  )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                  horizontalAlignment = Alignment.End,
                  modifier = Modifier.weight(1f),
                ) {
                  Text(
                    text = strings.newVersionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = messColors.secondaryText,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = targetVersionLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = messColors.textAccentGreen,
                    modifier = Modifier.testTag("force_update_new_version"),
                  )
                }
              }
            }
          }

          if (releaseNotes.isNotBlank()) {
            MessCard(contentPadding = PaddingValues(16.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Outlined.NewReleases,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = strings.releaseNotesTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = releaseNotes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("force_update_release_notes"),
              )
            }
          }

          Button(
            onClick = {
              try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateConfig.downloadUrl.trim()))
                context.startActivity(intent)
              } catch (_: Exception) {
                scope.launch {
                  snackbarHostState.showSnackbar(strings.downloadLinkOpenError)
                }
              }
            },
            shape = flatCornerShape(classicDp = 14),
            elevation = flatButtonElevation(),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 52.dp)
              .testTag("force_update_download_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Download,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.downloadUpdateBtn,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }

          OutlinedButton(
            onClick = onCheckAgain,
            enabled = !isCheckingUpdate,
            shape = flatCornerShape(classicDp = 14),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("force_update_check_again_button"),
          ) {
            if (isCheckingUpdate) {
              CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.checkingUpdateLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
            } else {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.checkAgainBtn,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          Text(
            text = strings.mandatoryUpdateBlockedHint,
            style = MaterialTheme.typography.bodySmall,
            color = messColors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
          )

          TextButton(
            onClick = onLogout,
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("force_update_logout_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = null,
              tint = messColors.dueRed,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = strings.logoutRow,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = messColors.dueRed,
            )
          }
        }
      }
    }
  }
}
