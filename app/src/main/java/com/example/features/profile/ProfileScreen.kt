package com.example.features.profile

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MessRepository
import com.example.model.AppLanguage
import com.example.model.UserRole
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.StatusPillChip
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliMealCount
import com.example.ui.strings.formatMealCount
import com.example.ui.strings.formatSignedTaka
import com.example.ui.strings.formatTaka
import com.example.ui.theme.LocalMessColors
import com.example.viewmodel.MessUiState

@Composable
fun ProfileScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onLeaveMess: () -> Unit,
  onEditProfile: () -> Unit = {},
  onOpenMyWallet: () -> Unit = {},
  onOpenMyBazar: () -> Unit = {},
  onOpenAllMembersBazar: () -> Unit = {},
  onOpenTransferManager: () -> Unit = {},
  onOpenNotices: () -> Unit = {},
  onOpenReports: () -> Unit = {},
  onOpenMealRateGraph: () -> Unit = {},
  onOpenDocuments: () -> Unit = {},
  onOpenSettings: () -> Unit = {},
  onLogout: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER
  val profile = uiState.userProfile
  val displayName = uiState.realUserDisplayName().ifBlank {
    if (isBn) "ব্যবহারকারী" else "User"
  }
  val displayPhone = profile?.phone?.trim().orEmpty()
  val displayEmail = profile?.email?.trim().orEmpty()
  val currentPhotoData = profile?.photoData?.trim()?.takeIf { it.isNotEmpty() }
    ?: uiState.currentMember?.photoData?.trim().orEmpty()
  val currentPhotoUrl = profile?.resolvedPhoto()?.takeIf { it.isNotEmpty() }
    ?: uiState.currentMember?.resolvedPhoto().orEmpty()
  val avatarInitials = MessRepository.computeInitials(displayName)
  val messName = if (uiState.hasMess) {
    if (isBn) uiState.messNameBn else uiState.messNameEn
  } else {
    ""
  }
  val headerSubtitle = listOf(displayPhone, displayEmail, messName)
    .filter { it.isNotBlank() }
    .joinToString(" • ")

  var showLeaveConfirmDialog by remember { mutableStateOf(false) }
  var showManagerCannotLeaveDialog by remember { mutableStateOf(false) }

  LaunchedEffect(uiState.hasMess) {
    if (!uiState.hasMess) {
      showLeaveConfirmDialog = false
      showManagerCannotLeaveDialog = false
    }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("profile_screen"),
    contentPadding = PaddingValues(bottom = 24.dp),
  ) {
    item {
      DeepGreenHeaderBand(
        title = displayName,
        subtitle = headerSubtitle,
        badgeText = if (isManager) strings.managerBadge else strings.memberBadge,
        leadingAvatar = {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(56.dp)
              .semantics {
                role = Role.Button
                contentDescription = strings.editProfileBtn
              }
              .clickable(onClick = onEditProfile)
              .testTag("profile_header_avatar"),
          ) {
            MemberAvatar(
              initials = avatarInitials,
              photoUrl = currentPhotoUrl,
              photoData = currentPhotoData,
              size = 54.dp,
              modifier = Modifier
                .align(Alignment.Center)
                .border(1.5.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.65f), CircleShape),
            )
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 2.dp, y = 2.dp)
                .size(22.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Outlined.Edit,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(13.dp),
                )
              }
            }
          }
        },
      )
      Spacer(modifier = Modifier.height(20.dp))
    }

    // Account Snapshot & Menu Rows
    item {
      Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        if (uiState.hasMess) {
          val own = uiState.ownAccountSnapshot
          val isOwnAdvance = own.balance >= 0
          val ownStatusText = when {
            own.hasPendingSettlement && own.balance > 0 -> strings.walletWillReceiveLabel
            own.hasPendingSettlement && own.balance < 0 -> strings.walletDueExistsLabel
            isOwnAdvance -> strings.advanceLabel
            else -> strings.dueLabel
          }
          MessCard(
            contentPadding = PaddingValues(16.dp),
            onClick = onOpenMyWallet,
            modifier = Modifier.testTag("profile_my_account_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = strings.myAccountTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              StatusPillChip(
                text = ownStatusText,
                isDue = !isOwnAdvance,
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = formatSignedTaka(own.balance),
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = if (isOwnAdvance) MaterialTheme.colorScheme.primary else messColors.dueRed,
              modifier = Modifier.testTag("profile_own_balance_text"),
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = messColors.border, thickness = 1.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.ownDepositsThisMonthLabel,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = formatTaka(own.totalDeposits),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.ownMealsThisMonthLabel,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = if (isBn) formatBengaliMealCount(own.actualMeals) else formatMealCount(own.actualMeals),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.ownEstimatedBillLabel,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = formatTaka(own.estimatedBill),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(14.dp))
        MessCard(contentPadding = PaddingValues(vertical = 4.dp)) {
          if (uiState.hasMess) {
            ProfileMenuRow(
              icon = Icons.Outlined.AccountBalanceWallet,
              title = strings.myWalletProfileRow,
              onClick = onOpenMyWallet,
              testTag = "profile_my_wallet_row",
            )
            HorizontalDivider(color = messColors.border, modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
              icon = Icons.Outlined.ShoppingBag,
              title = strings.myBazarTitle,
              onClick = onOpenMyBazar,
              testTag = "profile_my_bazar_row",
            )
            HorizontalDivider(color = messColors.border, modifier = Modifier.padding(horizontal = 16.dp))
          }
          if (isManager && uiState.hasMess) {
            ProfileMenuRow(
              icon = Icons.Outlined.Groups,
              title = strings.bazarMemberTotalsTitle,
              onClick = onOpenAllMembersBazar,
              testTag = "profile_all_members_bazar_row",
            )
            HorizontalDivider(color = messColors.border, modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
              icon = Icons.Outlined.SwapHoriz,
              title = strings.transferManagerTitle,
              onClick = onOpenTransferManager,
              testTag = "profile_transfer_manager_row",
            )
            HorizontalDivider(color = messColors.border, modifier = Modifier.padding(horizontal = 16.dp))
          }
          ProfileMenuRow(
            icon = Icons.Outlined.Notifications,
            title = strings.noticesRow,
            onClick = onOpenNotices,
            testTag = "profile_notices_row",
          )
          HorizontalDivider(color = messColors.border, modifier = Modifier.padding(horizontal = 16.dp))
          ProfileMenuRow(
            icon = Icons.Outlined.Assessment,
            title = strings.reportsRow,
            onClick = onOpenReports,
            testTag = "profile_reports_row",
          )
          if (uiState.hasMess) {
            HorizontalDivider(color = messColors.border, modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
              icon = Icons.AutoMirrored.Outlined.ShowChart,
              title = strings.mealRateGraphRow,
              onClick = onOpenMealRateGraph,
              testTag = "profile_meal_rate_graph_row",
            )
          }
          HorizontalDivider(color = messColors.border, modifier = Modifier.padding(horizontal = 16.dp))
          ProfileMenuRow(
            icon = Icons.Outlined.Description,
            title = strings.documentsRow,
            onClick = onOpenDocuments,
            testTag = "profile_documents_row",
          )
          HorizontalDivider(color = messColors.border, modifier = Modifier.padding(horizontal = 16.dp))
          ProfileMenuRow(
            icon = Icons.Outlined.Settings,
            title = strings.settingsRow,
            onClick = onOpenSettings,
            testTag = "profile_settings_row",
          )
          if (uiState.hasMess) {
            HorizontalDivider(color = messColors.border, modifier = Modifier.padding(horizontal = 16.dp))
            ProfileMenuRow(
              icon = Icons.AutoMirrored.Outlined.ExitToApp,
              title = strings.leaveMessRow,
              tint = messColors.dueRed,
              onClick = {
                if (!uiState.messActionLoading) {
                  if (isManager) {
                    showManagerCannotLeaveDialog = true
                  } else {
                    showLeaveConfirmDialog = true
                  }
                }
              },
              testTag = "profile_leave_mess_row",
            )
          }
          HorizontalDivider(color = messColors.border, modifier = Modifier.padding(horizontal = 16.dp))
          ProfileMenuRow(
            icon = Icons.AutoMirrored.Outlined.Logout,
            title = strings.logoutRow,
            tint = messColors.dueRed,
            onClick = onLogout,
            testTag = "profile_logout_row",
          )
        }
      }
    }
  }

  if (showManagerCannotLeaveDialog) {
    AlertDialog(
      onDismissRequest = { showManagerCannotLeaveDialog = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = {
        Text(
          text = strings.leaveMessConfirmTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = strings.managerCannotLeaveMsg,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      },
      confirmButton = {
        TextButton(
          onClick = { showManagerCannotLeaveDialog = false },
          modifier = Modifier.testTag("manager_cannot_leave_ok_button"),
        ) {
          Text(
            text = strings.okBtn,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
      },
    )
  }

  if (showLeaveConfirmDialog) {
    AlertDialog(
      onDismissRequest = { if (!uiState.messActionLoading) showLeaveConfirmDialog = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = {
        Text(
          text = strings.leaveMessConfirmTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = strings.leaveMessConfirmMsg,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      },
      confirmButton = {
        TextButton(
          enabled = !uiState.messActionLoading,
          onClick = onLeaveMess,
          modifier = Modifier.testTag("confirm_leave_mess_button"),
        ) {
          if (uiState.messActionLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = messColors.dueRed,
            )
          } else {
            Text(
              text = strings.transferManagerConfirmBtn,
              color = messColors.dueRed,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      },
      dismissButton = {
        TextButton(
          enabled = !uiState.messActionLoading,
          onClick = { showLeaveConfirmDialog = false },
          modifier = Modifier.testTag("cancel_leave_mess_button"),
        ) {
          Text(strings.cancelBtn, color = messColors.secondaryText)
        }
      },
    )
  }
}

@Composable
private fun ProfileMenuRow(
  icon: ImageVector,
  title: String,
  tint: Color = MaterialTheme.colorScheme.onSurface,
  isLoading: Boolean = false,
  onClick: () -> Unit,
  testTag: String,
) {
  val messColors = LocalMessColors.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(enabled = !isLoading, onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 15.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = if (tint == messColors.dueRed) tint else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(22.dp),
      )
      Spacer(modifier = Modifier.width(14.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = tint,
      )
    }
    if (isLoading) {
      CircularProgressIndicator(
        modifier = Modifier.size(18.dp),
        strokeWidth = 2.dp,
        color = MaterialTheme.colorScheme.primary,
      )
    } else {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = messColors.secondaryText,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}
