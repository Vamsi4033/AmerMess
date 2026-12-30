package com.example.features.dashboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MessRepository
import com.example.model.ActivityType
import com.example.model.AppLanguage
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.MessOutlinedButton
import com.example.ui.components.MessPrimaryButton
import com.example.ui.components.MessStatCard
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusPillChip
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatMealCount
import com.example.ui.strings.formatSignedTaka
import com.example.ui.strings.formatTaka
import com.example.ui.strings.localizedDigits
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState

@Composable
fun ManagerDashboardScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onApproveRequest: (String) -> Unit,
  onRejectRequest: (String) -> Unit,
  onRegenerateInviteCode: () -> Unit,
  onCopyInviteCode: () -> Unit,
  onMemberClick: (String) -> Unit,
  onOpenAllDeposits: () -> Unit = {},
  onRecordDepositClick: () -> Unit = {},
  onOpenSettlement: () -> Unit = {},
  onOpenExtraExpenses: () -> Unit = {},
  onOpenSettings: () -> Unit = {},
  onOpenNotifications: () -> Unit = {},
  onOpenNotices: () -> Unit = {},
  onOpenMealOff: () -> Unit = {},
  onSendMemberDueReminder: (memberId: String, dueAmount: Int) -> Unit = { _, _ -> },
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn
  val manager = uiState.currentManager
  val managerName = uiState.realUserDisplayName().ifBlank {
    manager?.let { if (isBn) it.nameBn else it.nameEn }.orEmpty()
  }
  val managerPhotoData = uiState.userProfile?.photoData?.trim()?.takeIf { it.isNotEmpty() }
    ?: manager?.photoData?.trim().orEmpty()
  val managerPhotoUrl = uiState.userProfile?.resolvedPhoto()?.takeIf { it.isNotEmpty() }
    ?: manager?.resolvedPhoto().orEmpty()
  val managerInitials = if (managerName.isNotBlank()) {
    MessRepository.computeInitials(managerName)
  } else {
    manager?.initials.orEmpty()
  }

  val context = LocalContext.current
  var showRegenerateDialog by remember { mutableStateOf(false) }

  val dueAdvanceMembers = uiState.members.take(3)
  val anyDeciding = uiState.decidingRequestId != null || uiState.messActionLoading

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("manager_dashboard_screen"),
    contentPadding = PaddingValues(bottom = 24.dp),
  ) {
    item {
      DeepGreenHeaderBand(
        title = messName,
        subtitle = managerName,
        badgeText = strings.managerBadge,
        trailingContent = {
          NotificationBellButton(
            unreadCount = uiState.unreadNotificationCount,
            contentDescription = strings.notificationsBellContentDesc,
            onClick = onOpenNotifications,
          )
        },
        leadingAvatar = {
          MemberAvatar(
            initials = managerInitials,
            photoUrl = managerPhotoUrl,
            photoData = managerPhotoData,
            size = 48.dp,
            modifier = Modifier
              .border(1.5.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f), CircleShape)
              .testTag("manager_dashboard_avatar"),
          )
        },
      )
    }

    // 2x2 Summary Stat Grid
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          MessStatCard(
            icon = Icons.Outlined.Group,
            label = strings.totalMembers,
            value = uiState.totalMembersCount.toString(),
            modifier = Modifier.weight(1f),
          )
          MessStatCard(
            icon = Icons.Outlined.Restaurant,
            label = strings.todaysMeals,
            value = formatMealCount(uiState.totalTodaysMeals),
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          MessStatCard(
            icon = Icons.Outlined.ShoppingBag,
            label = strings.totalBazar,
            value = formatTaka(uiState.totalBazarAmount),
            modifier = Modifier.weight(1f),
          )
          MessStatCard(
            icon = Icons.Outlined.AccountBalanceWallet,
            label = strings.totalDeposit,
            value = formatTaka(uiState.totalDepositAmount),
            onClick = onOpenAllDeposits,
            modifier = Modifier
              .weight(1f)
              .testTag("manager_total_deposit_card"),
          )
        }
        MessPrimaryButton(
          text = strings.recordDepositBtn,
          onClick = onRecordDepositClick,
          testTag = "manager_dashboard_record_deposit_btn",
        )
        MessOutlinedButton(
          text = strings.monthlySettlementBtn,
          onClick = onOpenSettlement,
          testTag = "manager_dashboard_settlement_btn",
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onOpenExtraExpenses,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("manager_dashboard_extra_expenses_btn"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Receipt,
              contentDescription = strings.extraExpensesTitle,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = strings.extraExpensesTitle,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          OutlinedButton(
            onClick = onOpenSettings,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("manager_dashboard_mess_settings_btn"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Settings,
              contentDescription = strings.messSettingsTitle,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = strings.messSettingsTitle,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        if (uiState.currentMonthTotalCount > 0) {
          val settledStr = if (isBn) {
            "${strings.settlementProgressLabel}: ${localizedDigits(uiState.currentMonthSettledCount.toString())}/${localizedDigits(uiState.currentMonthTotalCount.toString())} সম্পন্ন"
          } else {
            "${strings.settlementProgressLabel}: ${uiState.currentMonthSettledCount}/${uiState.currentMonthTotalCount} completed"
          }
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = messColors.advanceGreenSoft,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = settledStr,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              color = messColors.textAccentGreen,
              modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("manager_settlement_progress_text"),
            )
          }
        }
        val latestNotice = uiState.notices.firstOrNull()
        MessCard(
          onClick = onOpenNotices,
          contentPadding = PaddingValues(14.dp),
          modifier = Modifier.testTag("manager_dashboard_notices_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(messColors.advanceGreenSoft),
              ) {
                Icon(
                  imageVector = Icons.Outlined.NotificationsActive,
                  contentDescription = strings.noticeBoardTitle,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.noticeBoardTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = latestNotice?.let { if (isBn) it.titleBn else it.titleEn }
                    ?: strings.newNoticeBtn,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = strings.noticeBoardTitle,
              tint = messColors.secondaryText,
            )
          }
        }
        val permCount = uiState.members.count { it.permanentMealOff.isNotEmpty() }
        val tempCount = uiState.mealOffEntries.count { it.date >= uiState.todayDateIso }
        val totalOffCount = permCount + tempCount
        val mealOffSubtitle = if (totalOffCount > 0) {
          "${localizedDigits(totalOffCount.toString())} ${strings.mealOffCountSuffix}"
        } else {
          strings.mealOffSubtitleManager
        }
        MessCard(
          onClick = onOpenMealOff,
          contentPadding = PaddingValues(14.dp),
          modifier = Modifier.testTag("manager_dashboard_meal_off_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(if (totalOffCount > 0) messColors.dueRedSoft else messColors.advanceGreenSoft),
              ) {
                Icon(
                  imageVector = Icons.Outlined.EventBusy,
                  contentDescription = strings.mealOffTitle,
                  tint = if (totalOffCount > 0) messColors.dueRed else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.mealOffTitle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = mealOffSubtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = strings.mealOffTitle,
              tint = messColors.secondaryText,
            )
          }
        }
      }
    }

    // Manager Invitation Code Card
    if (uiState.invitationCode.isNotBlank()) {
      item {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
          MessCard(contentPadding = PaddingValues(16.dp)) {
            Text(
              text = strings.invitationCodeLabel,
              style = MaterialTheme.typography.bodySmall,
              color = messColors.secondaryText,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
              shape = RoundedCornerShape(10.dp),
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
                  letterSpacing = 1.5.sp,
                  color = messColors.textAccentGreen,
                  modifier = Modifier.testTag("manager_invite_code_value"),
                )
                IconButton(
                  onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("invite_code", uiState.invitationCode))
                    onCopyInviteCode()
                  },
                  modifier = Modifier
                    .size(48.dp)
                    .testTag("manager_copy_invite_code_button"),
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
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = { showRegenerateDialog = true },
              enabled = !uiState.messActionLoading,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
              modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("regenerate_invite_code_button"),
            ) {
              if (uiState.messActionLoading) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.primary,
                )
              } else {
                Icon(
                  imageVector = Icons.Outlined.Refresh,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = strings.regenerateInviteCodeBtn,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(20.dp))
      }
    }

    // Pending Join Requests
    item {
      Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        SectionTitle(title = strings.pendingRequestsTitle)
        Spacer(modifier = Modifier.height(10.dp))
        if (uiState.pendingRequests.isEmpty()) {
          MessCard(contentPadding = PaddingValues(16.dp)) {
            Text(
              text = strings.noPendingRequests,
              style = MaterialTheme.typography.bodyMedium,
              color = messColors.secondaryText,
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            uiState.pendingRequests.forEach { request ->
              val isDecidingThis = uiState.decidingRequestId == request.id
              val reqSubtitle = listOf(
                request.phone,
                if (isBn) request.requestedTimeBn else request.requestedTimeEn,
              ).filter { it.isNotBlank() }.joinToString(" • ")

              MessCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  MemberAvatar(
                    initials = request.initials,
                    photoUrl = request.photoUrl,
                    photoData = request.photoData,
                    size = 40.dp,
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = if (isBn) request.nameBn else request.nameEn,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (reqSubtitle.isNotBlank()) {
                      Text(
                        text = reqSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = messColors.secondaryText,
                      )
                    }
                  }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  OutlinedButton(
                    onClick = { onRejectRequest(request.id) },
                    enabled = !anyDeciding,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.dueRed),
                    modifier = Modifier
                      .weight(1f)
                      .height(42.dp)
                      .testTag("reject_request_${request.id}"),
                  ) {
                    Text(strings.rejectBtn, style = MaterialTheme.typography.labelMedium)
                  }
                  Button(
                    onClick = { onApproveRequest(request.id) },
                    enabled = !anyDeciding,
                    shape = flatCornerShape(8, 10),
                    elevation = flatButtonElevation(),
                    colors = ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                      .weight(1f)
                      .height(42.dp)
                      .testTag("approve_request_${request.id}"),
                  ) {
                    if (isDecidingThis) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                      )
                    } else {
                      Text(strings.approveBtn, style = MaterialTheme.typography.labelMedium)
                    }
                  }
                }
              }
            }
          }
        }
      }
      Spacer(modifier = Modifier.height(20.dp))
    }

    // Due & Advance Card
    if (dueAdvanceMembers.isNotEmpty()) {
      item {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
          SectionTitle(title = strings.dueAndAdvanceTitle)
          Spacer(modifier = Modifier.height(10.dp))
          MessCard(contentPadding = PaddingValues(vertical = 8.dp, horizontal = 16.dp)) {
            dueAdvanceMembers.forEachIndexed { index, member ->
              val balance = uiState.effectiveMemberBalance(member)
              val isDue = balance < 0
              val pillLabel = if (isDue) {
                "${strings.dueLabel} ${formatTaka(balance)}"
              } else {
                "${strings.advanceLabel} ${formatSignedTaka(balance)}"
              }
              val memberSub = member.roomNumber.ifBlank { member.phone }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onMemberClick(member.id) }
                  .padding(vertical = 10.dp)
                  .testTag("dashboard_member_row_${member.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  MemberAvatar(
                    initials = member.initials,
                    photoUrl = member.photoUrl,
                    photoData = member.photoData,
                    size = 40.dp,
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                  Column {
                    Text(
                      text = if (isBn) member.nameBn else member.nameEn,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (memberSub.isNotBlank()) {
                      Text(
                        text = memberSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = messColors.secondaryText,
                      )
                    }
                  }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                  StatusPillChip(text = pillLabel, isDue = isDue)
                  if (isDue) {
                    val isSending = uiState.sendingMemberReminderId == member.id
                    IconButton(
                      onClick = { onSendMemberDueReminder(member.id, -balance) },
                      enabled = !isSending,
                      modifier = Modifier
                        .size(48.dp)
                        .testTag("dashboard_due_reminder_btn_${member.id}"),
                    ) {
                      if (isSending) {
                        CircularProgressIndicator(
                          modifier = Modifier.size(16.dp),
                          strokeWidth = 2.dp,
                          color = messColors.dueRed,
                        )
                      } else {
                        Icon(
                          imageVector = Icons.Outlined.NotificationsActive,
                          contentDescription = if (isBn) "বকেয়া তাগাদা" else "Due Reminder",
                          tint = messColors.dueRed,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  } else {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                      contentDescription = strings.memberProfileTitle,
                      tint = messColors.secondaryText,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
              if (index < dueAdvanceMembers.lastIndex) {
                HorizontalDivider(color = messColors.border, thickness = 1.dp)
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(20.dp))
      }
    }

    // Recent Activity
    if (uiState.activities.isNotEmpty()) {
      item {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
          SectionTitle(title = strings.recentActivityTitle)
          Spacer(modifier = Modifier.height(10.dp))
          MessCard(contentPadding = PaddingValues(vertical = 6.dp, horizontal = 16.dp)) {
            uiState.activities.take(5).forEachIndexed { index, activity ->
              val icon = when (activity.type) {
                ActivityType.MEAL -> Icons.Outlined.Restaurant
                ActivityType.BAZAR -> Icons.Outlined.ShoppingBag
                ActivityType.DEPOSIT -> Icons.Outlined.Payments
              }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(messColors.advanceGreenSoft),
                ) {
                  Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isBn) activity.titleBn else activity.titleEn,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = if (isBn) activity.subtitleBn else activity.subtitleEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = messColors.secondaryText,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (isBn) activity.timeBn else activity.timeEn,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                )
              }
              if (index < uiState.activities.take(5).lastIndex) {
                HorizontalDivider(color = messColors.border, thickness = 1.dp)
              }
            }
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
          modifier = Modifier.testTag("confirm_regenerate_invite_code"),
        ) {
          Text(
            text = strings.transferManagerConfirmBtn,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
      },
      dismissButton = {
        TextButton(onClick = { showRegenerateDialog = false }) {
          Text(strings.cancelBtn, color = messColors.secondaryText)
        }
      },
    )
  }
}
