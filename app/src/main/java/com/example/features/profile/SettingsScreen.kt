package com.example.features.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amarmess.app.BuildConfig
import com.example.model.AppLanguage
import com.example.model.UserRole
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MessCard
import com.example.ui.components.MessTextField
import com.example.ui.strings.AppStrings
import com.example.ui.theme.FLAT_2D_UI
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.viewmodel.MessUiState
import androidx.compose.ui.graphics.vector.ImageVector

@Composable
fun SettingsScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onSwitchLanguage: (AppLanguage) -> Unit,
  onUpdateMinimumMeal: (String) -> Unit,
  onSaveCutoffs: (String, String, String) -> Unit = { _, _, _ -> },
  onCopyInviteCode: () -> Unit,
  onRegenerateInviteCode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER
  val profile = uiState.userProfile
  val displayName = uiState.realUserDisplayName().ifBlank {
    if (isBn) "ব্যবহারকারী" else "User"
  }
  val displayEmail = profile?.email?.trim().orEmpty()
  val displayPhone = profile?.phone?.trim().orEmpty()
  val messName = if (uiState.hasMess) {
    if (isBn) uiState.messNameBn else uiState.messNameEn
  } else {
    ""
  }

  val context = LocalContext.current

  var minMealInput by remember(uiState.minimumMeal) {
    mutableStateOf(uiState.minimumMeal.toString())
  }
  var breakfastCutoffInput by remember(uiState.breakfastCutoff) { mutableStateOf(uiState.breakfastCutoff) }
  var lunchCutoffInput by remember(uiState.lunchCutoff) { mutableStateOf(uiState.lunchCutoff) }
  var dinnerCutoffInput by remember(uiState.dinnerCutoff) { mutableStateOf(uiState.dinnerCutoff) }
  var showRegenerateDialog by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("settings_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.settingsRow,
      subtitle = messName.ifBlank { strings.appName },
      onBackClick = onBackClick,
    )

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .navigationBarsPadding()
        .imePadding(),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Language Section
      item {
        MessCard(contentPadding = PaddingValues(18.dp)) {
          SettingsSectionHeader(
            icon = Icons.Outlined.Language,
            title = strings.activeLanguageLabel,
          )
          Spacer(modifier = Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            LanguageOptionChip(
              text = strings.bengaliLabel,
              selected = uiState.language == AppLanguage.BN,
              onClick = { onSwitchLanguage(AppLanguage.BN) },
              modifier = Modifier.weight(1f),
              testTag = "settings_lang_bn",
            )
            LanguageOptionChip(
              text = strings.englishLabel,
              selected = uiState.language == AppLanguage.EN,
              onClick = { onSwitchLanguage(AppLanguage.EN) },
              modifier = Modifier.weight(1f),
              testTag = "settings_lang_en",
            )
          }
        }
      }

      // Account & Mess Summary Section
      item {
        MessCard(contentPadding = PaddingValues(18.dp)) {
          SettingsSectionHeader(
            icon = Icons.Outlined.PersonOutline,
            title = if (isBn) "অ্যাকাউন্ট ও মেস তথ্য" else "Account & Mess Info",
          )
          Spacer(modifier = Modifier.height(12.dp))
          SettingsInfoRow(
            icon = Icons.Outlined.PersonOutline,
            label = strings.fullNameLabel,
            value = displayName,
          )
          if (displayEmail.isNotBlank()) {
            HorizontalDivider(
              color = messColors.border,
              modifier = Modifier.padding(vertical = 10.dp),
            )
            SettingsInfoRow(
              icon = Icons.Outlined.Email,
              label = strings.emailLabel,
              value = displayEmail,
            )
          }
          if (displayPhone.isNotBlank()) {
            HorizontalDivider(
              color = messColors.border,
              modifier = Modifier.padding(vertical = 10.dp),
            )
            SettingsInfoRow(
              icon = Icons.Outlined.Phone,
              label = strings.phoneLabel,
              value = displayPhone,
            )
          }
          if (uiState.hasMess && messName.isNotBlank()) {
            HorizontalDivider(
              color = messColors.border,
              modifier = Modifier.padding(vertical = 10.dp),
            )
            val messDetail = if (uiState.messAddress.isNotBlank()) {
              "$messName (${uiState.messAddress})"
            } else {
              messName
            }
            SettingsInfoRow(
              icon = Icons.Outlined.Home,
              label = strings.messInfoLabel,
              value = messDetail,
            )
          }
        }
      }

      // Manager-only Mess Settings
      if (uiState.hasMess && isManager) {
        item {
          MessCard(contentPadding = PaddingValues(18.dp)) {
            SettingsSectionHeader(
              icon = Icons.Outlined.Tune,
              title = strings.messSettingsTitle,
            )
            Spacer(modifier = Modifier.height(14.dp))
            MessTextField(
              value = minMealInput,
              onValueChange = { input -> minMealInput = input.filter { it.isDigit() } },
              label = strings.minimumMealSettingFieldLabel,
              placeholder = "0",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              enabled = !uiState.isSavingMinimumMeal,
              testTag = "profile_settings_min_meal_input",
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
              onClick = { onUpdateMinimumMeal(minMealInput) },
              enabled = !uiState.isSavingMinimumMeal,
              shape = RoundedCornerShape(if (FLAT_2D_UI) 8.dp else 12.dp),
              elevation = flatButtonElevation(),
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("profile_settings_min_meal_save_btn"),
            ) {
              if (uiState.isSavingMinimumMeal) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Text(
                  text = strings.saveBtn,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        // Manager-only Meal-Off Cutoff Times
        item {
          MessCard(contentPadding = PaddingValues(18.dp)) {
            SettingsSectionHeader(
              icon = Icons.Outlined.Schedule,
              title = if (isBn) "মিল অফের সময়সীমা (HH:mm)" else "Meal-Off Cutoff Times (HH:mm)",
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = if (isBn) {
                "আজকের তারিখে এই সময়ের পর সদস্যরা আর মিল অফ করতে পারবেন না। খালি রাখলে কোনো সীমা থাকবে না।"
              } else {
                "Members cannot turn off today's meals after these times. Leave blank for no limit."
              },
              style = MaterialTheme.typography.bodySmall,
              color = messColors.secondaryText,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MessTextField(
                value = breakfastCutoffInput,
                onValueChange = { breakfastCutoffInput = it.filter { c -> c.isDigit() || c == ':' }.take(5) },
                label = strings.breakfastCol,
                placeholder = "07:30",
                enabled = !uiState.isSavingMealOffCutoffs,
                modifier = Modifier.weight(1f),
              )
              MessTextField(
                value = lunchCutoffInput,
                onValueChange = { lunchCutoffInput = it.filter { c -> c.isDigit() || c == ':' }.take(5) },
                label = strings.lunchCol,
                placeholder = "11:00",
                enabled = !uiState.isSavingMealOffCutoffs,
                modifier = Modifier.weight(1f),
              )
              MessTextField(
                value = dinnerCutoffInput,
                onValueChange = { dinnerCutoffInput = it.filter { c -> c.isDigit() || c == ':' }.take(5) },
                label = strings.dinnerCol,
                placeholder = "18:00",
                enabled = !uiState.isSavingMealOffCutoffs,
                modifier = Modifier.weight(1f),
              )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
              onClick = { onSaveCutoffs(breakfastCutoffInput, lunchCutoffInput, dinnerCutoffInput) },
              enabled = !uiState.isSavingMealOffCutoffs,
              shape = RoundedCornerShape(if (FLAT_2D_UI) 8.dp else 12.dp),
              elevation = flatButtonElevation(),
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("settings_save_cutoffs_btn"),
            ) {
              if (uiState.isSavingMealOffCutoffs) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              } else {
                Text(
                  text = strings.saveBtn,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }

      // Manager-only Invitation Code Section
      if (uiState.hasMess && isManager && uiState.invitationCode.isNotBlank()) {
        item {
          MessCard(contentPadding = PaddingValues(18.dp)) {
            SettingsSectionHeader(
              icon = Icons.Outlined.QrCode2,
              title = strings.invitationCodeLabel,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
              shape = RoundedCornerShape(if (FLAT_2D_UI) 8.dp else 12.dp),
              color = MaterialTheme.colorScheme.background,
              border = BorderStroke(1.dp, messColors.border),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = uiState.invitationCode,
                  fontFamily = JetBrainsMonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 18.sp,
                  letterSpacing = 1.sp,
                  color = messColors.textAccentGreen,
                  modifier = Modifier.testTag("settings_invitation_code_value"),
                )
                IconButton(
                  onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Invite Code", uiState.invitationCode))
                    onCopyInviteCode()
                  },
                  modifier = Modifier.testTag("settings_copy_invite_code_btn"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = strings.copyCodeBtn,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
              onClick = { showRegenerateDialog = true },
              enabled = !uiState.messActionLoading,
              shape = RoundedCornerShape(if (FLAT_2D_UI) 8.dp else 12.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("settings_regenerate_invite_code_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.regenerateInviteCodeBtn,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }

      // App Version Info Card
      item {
        MessCard(contentPadding = PaddingValues(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (isBn) "অ্যাপ ভার্সন" else "App Version",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Text(
              text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = messColors.textAccentGreen,
              modifier = Modifier.testTag("settings_app_version_text"),
            )
          }
        }
      }
    }
  }

  if (showRegenerateDialog) {
    AlertDialog(
      onDismissRequest = { showRegenerateDialog = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = {
        Text(
          text = strings.regenerateInviteCodeConfirmTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = strings.regenerateInviteCodeConfirmMsg,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showRegenerateDialog = false
            onRegenerateInviteCode()
          },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(
            text = strings.transferManagerConfirmBtn,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showRegenerateDialog = false },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(strings.cancelBtn, color = messColors.secondaryText)
        }
      },
    )
  }
}

@Composable
private fun SettingsSectionHeader(
  icon: ImageVector,
  title: String,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(10.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun SettingsInfoRow(
  icon: ImageVector,
  label: String,
  value: String,
) {
  val messColors = LocalMessColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = messColors.secondaryText,
      modifier = Modifier
        .padding(top = 2.dp)
        .size(18.dp),
    )
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = messColors.secondaryText,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun LanguageOptionChip(
  text: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String,
) {
  val messColors = LocalMessColors.current
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(if (FLAT_2D_UI) 8.dp else 12.dp),
    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
    border = BorderStroke(
      width = 1.dp,
      color = if (selected) MaterialTheme.colorScheme.primary else messColors.border,
    ),
    modifier = modifier
      .heightIn(min = 48.dp)
      .testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
