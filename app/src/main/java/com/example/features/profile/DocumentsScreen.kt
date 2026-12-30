package com.example.features.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.MealOffCutoffHelper
import com.example.model.UserRole
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MessCard
import com.example.ui.strings.AppStrings
import com.example.ui.strings.localizedDigits
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState

@Composable
fun DocumentsScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onSaveMessRules: (String, () -> Unit) -> Unit,
  onCopyInviteCode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER
  val context = LocalContext.current

  val messName = if (uiState.hasMess) {
    if (isBn) uiState.messNameBn else uiState.messNameEn
  } else {
    strings.appName
  }
  val defaultRules = MealOffCutoffHelper.defaultRulesText(isBn)
  val currentRules = uiState.messRules.ifBlank { defaultRules }

  var isEditingRules by remember { mutableStateOf(false) }
  var rulesDraft by remember(currentRules) { mutableStateOf(currentRules) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("documents_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.documentsRow,
      subtitle = messName,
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
      // Mess Info & Invite Code (Manager only for invite code)
      if (uiState.hasMess) {
        item {
          MessCard(contentPadding = PaddingValues(18.dp)) {
            DocSectionHeader(
              icon = Icons.Outlined.Home,
              title = if (isBn) "মেস পরিচিতি ও নীতিমালা" else "Mess Overview & Policy",
            )
            Spacer(modifier = Modifier.height(12.dp))
            DocInfoRow(
              label = strings.messInfoLabel,
              value = if (uiState.messAddress.isNotBlank()) {
                "$messName (${uiState.messAddress})"
              } else {
                messName
              },
            )
            HorizontalDivider(
              color = messColors.border,
              modifier = Modifier.padding(vertical = 10.dp),
            )
            DocInfoRow(
              label = strings.totalMembers,
              value = localizedDigits(uiState.totalMembersCount.toString()),
            )
            HorizontalDivider(
              color = messColors.border,
              modifier = Modifier.padding(vertical = 10.dp),
            )
            DocInfoRow(
              label = strings.minimumMealSettingFieldLabel,
              value = if (uiState.minimumMeal > 0) {
                localizedDigits(uiState.minimumMeal.toString())
              } else {
                if (isBn) "নির্ধারিত নয় (০)" else "Not set (0)"
              },
            )

            if (isManager && uiState.invitationCode.isNotBlank()) {
              HorizontalDivider(
                color = messColors.border,
                modifier = Modifier.padding(vertical = 12.dp),
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Outlined.QrCode2,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = strings.invitationCodeLabel,
                  style = MaterialTheme.typography.labelMedium,
                  color = messColors.secondaryText,
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Surface(
                shape = flatCornerShape(8, 12),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, messColors.border),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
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
                    modifier = Modifier.testTag("documents_invite_code_text"),
                  )
                  IconButton(
                    onClick = {
                      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                      cm?.setPrimaryClip(ClipData.newPlainText("Invite Code", uiState.invitationCode))
                      onCopyInviteCode()
                    },
                    modifier = Modifier
                      .size(48.dp)
                      .testTag("documents_copy_invite_btn"),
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
            }
          }
        }
      }

      // Mess Rules Card (Editable on-page for manager)
      item {
        MessCard(
          contentPadding = PaddingValues(18.dp),
          modifier = Modifier.testTag("documents_rules_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            DocSectionHeader(
              icon = Icons.Outlined.Description,
              title = if (isBn) "মেসের নিয়মাবলি" else "Mess Rules",
            )
            if (isManager && uiState.hasMess && !isEditingRules) {
              TextButton(
                onClick = {
                  rulesDraft = currentRules
                  isEditingRules = true
                },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("documents_edit_rules_btn"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Edit,
                  contentDescription = if (isBn) "সম্পাদনা" else "Edit",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = if (isBn) "সম্পাদনা" else "Edit",
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
          Spacer(modifier = Modifier.height(10.dp))

          if (isEditingRules && isManager) {
            OutlinedTextField(
              value = rulesDraft,
              onValueChange = { rulesDraft = it.take(2000) },
              label = { Text(if (isBn) "নিয়মাবলি লিখুন" else "Write mess rules") },
              minLines = 6,
              maxLines = 14,
              enabled = !uiState.isSavingMessRules,
              shape = flatCornerShape(8, 12),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("documents_rules_input"),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                enabled = !uiState.isSavingMessRules,
                onClick = {
                  rulesDraft = currentRules
                  isEditingRules = false
                },
                shape = flatCornerShape(8, 12),
                border = BorderStroke(1.dp, messColors.border),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("documents_cancel_rules_btn"),
              ) {
                Text(strings.cancelBtn, color = messColors.secondaryText)
              }
              Button(
                enabled = !uiState.isSavingMessRules,
                onClick = {
                  onSaveMessRules(rulesDraft) {
                    isEditingRules = false
                  }
                },
                shape = flatCornerShape(8, 12),
                elevation = flatButtonElevation(),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("documents_save_rules_btn"),
              ) {
                if (uiState.isSavingMessRules) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                } else {
                  Text(strings.saveBtn, fontWeight = FontWeight.SemiBold)
                }
              }
            }
          } else {
            Text(
              text = currentRules,
              style = MaterialTheme.typography.bodyMedium,
              lineHeight = 22.sp,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("documents_rules_body"),
            )
          }
        }
      }

      // Meal-Off Cutoff Schedule Card
      item {
        MessCard(contentPadding = PaddingValues(18.dp)) {
          DocSectionHeader(
            icon = Icons.Outlined.Schedule,
            title = if (isBn) "মিল অফের সময়সীমা" else "Meal-Off Cutoff Times",
          )
          Spacer(modifier = Modifier.height(10.dp))
          val noLimitText = if (isBn) "কোনো সীমা নেই" else "No limit"
          DocInfoRow(
            label = strings.breakfastCol,
            value = uiState.breakfastCutoff.ifBlank { noLimitText },
          )
          HorizontalDivider(color = messColors.border, modifier = Modifier.padding(vertical = 8.dp))
          DocInfoRow(
            label = strings.lunchCol,
            value = uiState.lunchCutoff.ifBlank { noLimitText },
          )
          HorizontalDivider(color = messColors.border, modifier = Modifier.padding(vertical = 8.dp))
          DocInfoRow(
            label = strings.dinnerCol,
            value = uiState.dinnerCutoff.ifBlank { noLimitText },
          )
        }
      }

      // Account & Settlement Policy Reference Card
      item {
        MessCard(contentPadding = PaddingValues(18.dp)) {
          DocSectionHeader(
            icon = Icons.Outlined.AccountBalanceWallet,
            title = if (isBn) "হিসাব ও সেটেলমেন্ট নীতিমালা" else "Accounting & Settlement Guide",
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = if (isBn) {
              "১. মিল রেট = মাসের মোট বাজার ÷ মাসের মোট মিল।\n" +
                "২. মাস শেষে নির্ধারিত তারিখের আগে সেটেলমেন্ট সম্পন্ন হলে অবশিষ্ট জমা বা বকেয়া পরিষ্কার করা হয়।\n" +
                "৩. প্রতিটি জমার ডিজিটাল রিসিট এবং মাসিক হিসাবের PDF রিপোর্ট অ্যাপ থেকে সংরক্ষণ ও শেয়ার করা যায়।"
            } else {
              "1. Meal Rate = Total Monthly Bazar ÷ Total Monthly Meals.\n" +
                "2. At month-end, balances are settled and cleared cleanly against deposits, deductions, and extra shared bills.\n" +
                "3. Digital deposit receipts and A4 monthly PDF statements can be saved or shared directly."
            },
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 22.sp,
            color = messColors.secondaryText,
          )
        }
      }
    }
  }
}

@Composable
private fun DocSectionHeader(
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
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun DocInfoRow(
  label: String,
  value: String,
) {
  val messColors = LocalMessColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = messColors.secondaryText,
      modifier = Modifier.weight(1f),
    )
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
