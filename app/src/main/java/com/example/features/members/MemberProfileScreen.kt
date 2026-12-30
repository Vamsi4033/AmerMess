package com.example.features.members

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DepositEntry
import com.example.model.DepositLedgerCalculator
import com.example.model.MemberProfileUiState
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.DepositHistoryItemCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.MessOutlinedButton
import com.example.ui.components.ReverseConfirmDialog
import com.example.ui.components.RolePillChip
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusPillChip
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliDate
import com.example.ui.strings.formatIsoDateFromMillis
import com.example.ui.strings.formatSignedTaka
import com.example.ui.strings.formatTaka
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.canShowKickMemberButton

@Composable
fun MemberProfileScreen(
  profileState: MemberProfileUiState,
  deposits: List<DepositEntry> = emptyList(),
  reversedDepositIds: Set<String> = emptySet(),
  viewerIsManager: Boolean = false,
  currentMemberId: String = "",
  isKickingMember: Boolean = false,
  isSubmittingMoneyAction: Boolean = false,
  reversingDepositId: String? = null,
  isSettledForCurrentMonth: Boolean = false,
  isBn: Boolean = true,
  isSendingDueReminder: Boolean = false,
  todayDateIso: String = formatIsoDateFromMillis(System.currentTimeMillis()),
  strings: AppStrings,
  onBackClick: () -> Unit,
  onRetry: () -> Unit,
  onDialerError: (String) -> Unit,
  onRecordDepositClick: (String) -> Unit = {},
  onOpenDeductMoney: (String) -> Unit = {},
  onSendDueReminder: (memberId: String, dueAmount: Int) -> Unit = { _, _ -> },
  onViewReceipt: (DepositEntry) -> Unit = {},
  onReverseEntry: (DepositEntry) -> Unit = {},
  onKickMember: (memberId: String, onDone: () -> Unit) -> Unit = { _, _ -> },
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val context = LocalContext.current
  var entryToReverse by remember { mutableStateOf<DepositEntry?>(null) }
  var showKickDialog by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("member_profile_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.memberProfileTitle,
      onBackClick = onBackClick,
    )

    when (profileState) {
      is MemberProfileUiState.Loading -> {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        ) {
          CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .size(36.dp)
              .testTag("member_profile_loading"),
          )
        }
      }

      is MemberProfileUiState.Error -> {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        ) {
          MessCard(contentPadding = PaddingValues(20.dp)) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = messColors.dueRed,
                modifier = Modifier.size(36.dp),
              )
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = profileState.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
              )
              Spacer(modifier = Modifier.height(16.dp))
              MessOutlinedButton(
                text = strings.okBtn,
                onClick = onRetry,
                testTag = "member_profile_retry_button",
              )
            }
          }
        }
      }

      is MemberProfileUiState.Success -> {
        val profile = profileState.profile
        val displayName = profile.name.trim().ifEmpty { strings.notProvidedLabel }
        val displayPhone = profile.phone.trim()
        val displayEmail = profile.email.trim().ifEmpty { strings.notProvidedLabel }
        val displayJoinedDate = formatBengaliDate(profile.joinedAtMillis).ifEmpty {
          strings.notProvidedLabel
        }
        val roleLabel = if (profile.isManager) {
          strings.memberRoleManagerLabel
        } else {
          strings.memberRoleMemberLabel
        }
        val walletBalance = remember(deposits, profile.userId) {
          DepositLedgerCalculator.memberWalletBalance(profile.userId, deposits)
        }
        val totalDeposited = remember(deposits, profile.userId) {
          DepositLedgerCalculator.memberTotalDeposits(profile.userId, deposits)
        }
        val isDue = walletBalance < 0

        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          MessCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp)) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              MemberAvatar(
                initials = profile.initials,
                photoUrl = profile.photoUrl,
                photoData = profile.photoData,
                size = 104.dp,
                modifier = Modifier
                  .border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    shape = CircleShape,
                  )
                  .testTag("member_profile_avatar"),
              )
              Spacer(modifier = Modifier.height(14.dp))
              Text(
                text = displayName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("member_profile_name"),
              )
              Spacer(modifier = Modifier.height(10.dp))
              if (profile.isManager) {
                RolePillChip(
                  text = roleLabel,
                  modifier = Modifier.testTag("member_profile_role_chip"),
                )
              } else {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.background)
                    .border(BorderStroke(1.dp, messColors.border), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("member_profile_role_chip"),
                ) {
                  Text(
                    text = roleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = messColors.secondaryText,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }

          // Wallet Summary & Manager Actions
          val memberDeposits = remember(deposits, profile.userId) {
            deposits.filter { it.userId == profile.userId }
          }
          val entriesById = remember(deposits) { deposits.associateBy { it.id } }

          MessCard(contentPadding = PaddingValues(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(
                  text = strings.currentBalanceLabel,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = formatSignedTaka(walletBalance),
                  style = MaterialTheme.typography.headlineSmall,
                  fontSize = 24.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (isDue) messColors.dueRed else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.testTag("member_profile_wallet_balance"),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "${strings.totalDeposit}: ${formatTaka(totalDeposited)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                )
              }
              StatusPillChip(
                text = if (isDue) strings.dueLabel else strings.advanceLabel,
                isDue = isDue,
              )
            }

            if (isSettledForCurrentMonth) {
              Spacer(modifier = Modifier.height(12.dp))
              Surface(
                color = messColors.dueRedSoft,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.25f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("member_profile_settled_banner"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = strings.memberAlreadySettledError,
                    tint = messColors.dueRed,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = strings.memberAlreadySettledError,
                    style = MaterialTheme.typography.bodySmall,
                    color = messColors.dueRed,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = { onRecordDepositClick(profile.userId) },
                enabled = !isSettledForCurrentMonth,
                shape = flatCornerShape(8, 10),
                elevation = flatButtonElevation(),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("member_profile_record_deposit_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.AccountBalanceWallet,
                  contentDescription = strings.recordDepositBtn,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = strings.recordDepositBtn,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                )
              }

              OutlinedButton(
                onClick = { onOpenDeductMoney(profile.userId) },
                enabled = !isSettledForCurrentMonth,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                  1.dp,
                  if (isSettledForCurrentMonth) {
                    messColors.border
                  } else {
                    messColors.dueRed.copy(alpha = 0.6f)
                  },
                ),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.dueRed),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("member_profile_deduct_button"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.RemoveCircleOutline,
                  contentDescription = strings.deductMoneyBtn,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = strings.deductMoneyBtn,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }

            if (viewerIsManager && isDue) {
              Spacer(modifier = Modifier.height(10.dp))
              OutlinedButton(
                onClick = { onSendDueReminder(profile.userId, -walletBalance) },
                enabled = !isSendingDueReminder,
                shape = flatCornerShape(8, 10),
                border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.dueRed),
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .testTag("member_profile_due_reminder_btn"),
              ) {
                if (isSendingDueReminder) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = messColors.dueRed,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = if (isBn) "বকেয়া তাগাদা পাঠান" else "Send Due Reminder",
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (isBn) "বকেয়া তাগাদা পাঠান" else "Send Due Reminder",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }

          MessCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
            // Phone row + Call button
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                ProfileDetailIcon(
                  icon = Icons.Outlined.Phone,
                  contentDescription = strings.memberPhoneLabel,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = strings.memberPhoneLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = messColors.secondaryText,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = displayPhone.ifEmpty { strings.notProvidedLabel },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (displayPhone.isNotEmpty()) {
                      MaterialTheme.colorScheme.onSurface
                    } else {
                      messColors.secondaryText
                    },
                    modifier = Modifier.testTag("member_profile_phone"),
                  )
                }
              }

              if (displayPhone.isNotEmpty()) {
                Spacer(modifier = Modifier.width(10.dp))
                Button(
                  onClick = {
                    val dialIntent = Intent(
                      Intent.ACTION_DIAL,
                      Uri.parse("tel:${Uri.encode(displayPhone)}"),
                    )
                    try {
                      context.startActivity(dialIntent)
                    } catch (_: ActivityNotFoundException) {
                      onDialerError(strings.dialerUnavailableMsg)
                    }
                  },
                  shape = flatCornerShape(8, 10),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = messColors.advanceGreenSoft,
                    contentColor = messColors.textAccentGreen,
                  ),
                  elevation = flatButtonElevation(),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("member_profile_call_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Call,
                    contentDescription = strings.callBtn,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = strings.callBtn,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }

            HorizontalDivider(color = messColors.border, thickness = 1.dp)

            MemberProfileInfoRow(
              icon = Icons.Outlined.Email,
              label = strings.memberEmailLabel,
              value = displayEmail,
              isPlaceholder = profile.email.trim().isEmpty(),
              testTag = "member_profile_email",
            )

            HorizontalDivider(color = messColors.border, thickness = 1.dp)

            MemberProfileInfoRow(
              icon = Icons.Outlined.CalendarToday,
              label = strings.joinedDateLabel,
              value = displayJoinedDate,
              isPlaceholder = formatBengaliDate(profile.joinedAtMillis).isEmpty(),
              testTag = "member_profile_joined_date",
            )
          }

          // Member Wallet History
          val memberHistory = remember(deposits, profile.userId) {
            DepositLedgerCalculator.sortHistoryNewestFirst(
              deposits.filter { it.userId == profile.userId },
            )
          }
          val historyById = remember(deposits) { deposits.associateBy { it.id } }

          SectionTitle(title = strings.depositHistoryTitle)
          if (memberHistory.isEmpty()) {
            MessCard(contentPadding = PaddingValues(16.dp)) {
              Text(
                text = strings.noDepositHistoryMsg,
                style = MaterialTheme.typography.bodyMedium,
                color = messColors.secondaryText,
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              memberHistory.forEach { entry ->
                DepositHistoryItemCard(
                  entry = entry,
                  entriesById = historyById,
                  isReversed = entry.id in reversedDepositIds,
                  showMemberInfo = false,
                  memberName = displayName,
                  memberPhotoUrl = profile.resolvedPhoto(),
                  isManager = true,
                  isReversing = reversingDepositId == entry.id,
                  strings = strings,
                  onViewReceipt = onViewReceipt,
                  onReverse = { entryToReverse = it },
                )
              }
            }
          }

          val showKickButton = canShowKickMemberButton(
            viewerIsManager = viewerIsManager,
            viewerUserId = currentMemberId,
            targetUserId = profile.userId,
            targetIsManager = profile.isManager,
          )
          if (showKickButton) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
              onClick = { showKickDialog = true },
              enabled = !isKickingMember,
              shape = flatCornerShape(8, 14),
              elevation = flatButtonElevation(),
              colors = ButtonDefaults.buttonColors(
                containerColor = messColors.dueRed,
                contentColor = MaterialTheme.colorScheme.onError,
              ),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("member_profile_kick_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.PersonRemove,
                contentDescription = strings.kickMemberBtn,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.kickMemberBtn,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
          }
        }

        val targetReverse = entryToReverse
        if (targetReverse != null) {
          ReverseConfirmDialog(
            entry = targetReverse,
            strings = strings,
            isSubmitting = reversingDepositId == targetReverse.id,
            onDismiss = { entryToReverse = null },
            onConfirm = {
              onReverseEntry(targetReverse)
              entryToReverse = null
            },
          )
        }

        if (showKickDialog) {
          val balanceStatusLabel = if (isDue) strings.dueLabel else strings.advanceLabel
          AlertDialog(
            onDismissRequest = { if (!isKickingMember) showKickDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.testTag("kick_member_confirm_dialog"),
            title = {
              Text(
                text = strings.kickMemberConfirmTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            },
            text = {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                  color = if (isDue) messColors.dueRedSoft else messColors.advanceGreenSoft,
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(
                    width = 1.dp,
                    color = if (isDue) messColors.dueRed.copy(alpha = 0.3f) else messColors.border,
                  ),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = displayName,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.testTag("kick_dialog_member_name"),
                    )
                    Text(
                      text = "${strings.currentBalanceLabel}: $balanceStatusLabel ${formatSignedTaka(walletBalance)}",
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = if (isDue) messColors.dueRed else MaterialTheme.colorScheme.primary,
                      modifier = Modifier.testTag("kick_dialog_member_balance"),
                    )
                  }
                }
                Text(
                  text = strings.kickMemberWarningMsg,
                  style = MaterialTheme.typography.bodyMedium,
                  color = messColors.secondaryText,
                  modifier = Modifier.testTag("kick_dialog_warning"),
                )
              }
            },
            confirmButton = {
              Button(
                enabled = !isKickingMember,
                onClick = {
                  onKickMember(profile.userId) {
                    showKickDialog = false
                    onBackClick()
                  }
                },
                colors = ButtonDefaults.buttonColors(
                  containerColor = messColors.dueRed,
                  contentColor = MaterialTheme.colorScheme.onError,
                ),
                shape = flatCornerShape(8, 10),
                elevation = flatButtonElevation(),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("confirm_kick_member_button"),
              ) {
                if (isKickingMember) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onError,
                  )
                } else {
                  Text(
                    text = strings.kickMemberConfirmBtn,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            },
            dismissButton = {
              TextButton(
                enabled = !isKickingMember,
                onClick = { showKickDialog = false },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("cancel_kick_member_button"),
              ) {
                Text(
                  text = strings.cancelBtn,
                  color = messColors.secondaryText,
                )
              }
            },
          )
        }
      }
    }
  }
}

@Composable
private fun ProfileDetailIcon(
  icon: ImageVector,
  contentDescription: String,
) {
  val messColors = LocalMessColors.current
  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier
      .size(38.dp)
      .clip(CircleShape)
      .background(messColors.advanceGreenSoft),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(20.dp),
    )
  }
}

@Composable
private fun MemberProfileInfoRow(
  icon: ImageVector,
  label: String,
  value: String,
  isPlaceholder: Boolean,
  testTag: String,
) {
  val messColors = LocalMessColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    ProfileDetailIcon(icon = icon, contentDescription = label)
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = messColors.secondaryText,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = if (isPlaceholder) {
          messColors.secondaryText
        } else {
          MaterialTheme.colorScheme.onSurface
        },
        modifier = Modifier.testTag(testTag),
      )
    }
  }
}
