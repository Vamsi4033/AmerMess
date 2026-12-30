package com.example.features.dashboard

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MessRepository
import com.example.model.AppLanguage
import com.example.model.MealOffHelper
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.SectionTitle
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliMealCount
import com.example.ui.strings.formatMealCount
import com.example.ui.strings.formatMealRate
import com.example.ui.strings.formatSignedTaka
import com.example.ui.strings.formatTaka
import com.example.ui.strings.localizedDigits
import com.example.ui.theme.LocalMessColors
import com.example.viewmodel.MessUiState

@Composable
fun MemberDashboardScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onOpenMyWallet: () -> Unit = {},
  onOpenNotifications: () -> Unit = {},
  onOpenNotices: () -> Unit = {},
  onOpenMealOff: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val member = uiState.currentMember
  val memberName = uiState.realUserDisplayName().ifBlank {
    member?.let { if (isBn) it.nameBn else it.nameEn }.orEmpty()
  }
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn
  val memberPhotoData = uiState.userProfile?.photoData?.trim()?.takeIf { it.isNotEmpty() }
    ?: member?.photoData?.trim().orEmpty()
  val memberPhotoUrl = uiState.userProfile?.resolvedPhoto()?.takeIf { it.isNotEmpty() }
    ?: member?.resolvedPhoto().orEmpty()
  val memberInitials = if (memberName.isNotBlank()) {
    MessRepository.computeInitials(memberName)
  } else {
    member?.initials.orEmpty()
  }
  val pinnedNotice = uiState.notices.firstOrNull { it.isPinned } ?: uiState.notices.firstOrNull()
  val balance = member?.let { uiState.effectiveMemberBalance(it) } ?: 0
  val myDepositAmount = member?.let { uiState.effectiveMemberDeposit(it) } ?: 0
  val isAdvance = balance >= 0
  val calc = uiState.monthlyCalculation
  val myCalc = calc.rowFor(uiState.currentMemberId)
  val myActualMeals = if (uiState.isCurrentMonthClosed) {
    0.0
  } else {
    myCalc?.actualMeals ?: member?.totalMeals ?: 0.0
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("member_dashboard_screen"),
    contentPadding = PaddingValues(bottom = 24.dp),
  ) {
    item {
      DeepGreenHeaderBand(
        title = memberName,
        subtitle = messName,
        badgeText = strings.memberBadge,
        trailingContent = {
          NotificationBellButton(
            unreadCount = uiState.unreadNotificationCount,
            contentDescription = strings.notificationsBellContentDesc,
            onClick = onOpenNotifications,
          )
        },
        leadingAvatar = {
          MemberAvatar(
            initials = memberInitials,
            photoUrl = memberPhotoUrl,
            photoData = memberPhotoData,
            size = 48.dp,
            modifier = Modifier
              .border(1.5.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f), CircleShape)
              .testTag("member_dashboard_avatar"),
          )
        },
      )
    }

    // Personal Summary Card
    item {
      Column(modifier = Modifier.padding(20.dp)) {
        MessCard(
          contentPadding = PaddingValues(18.dp),
          onClick = onOpenMyWallet,
          modifier = Modifier.testTag("member_dashboard_wallet_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.myMeals,
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = if (isBn) formatBengaliMealCount(myActualMeals) else formatMealCount(myActualMeals),
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.myDeposit,
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = formatTaka(myDepositAmount),
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          HorizontalDivider(color = messColors.border, thickness = 1.dp)
          Spacer(modifier = Modifier.height(14.dp))

          val balanceStatusLabel = when {
            uiState.hasPendingSettlementForCurrentUser && balance > 0 -> strings.walletWillReceiveLabel
            uiState.hasPendingSettlementForCurrentUser && balance < 0 -> strings.walletDueExistsLabel
            isAdvance -> strings.advanceLabel
            else -> strings.dueLabel
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = strings.myBalance,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "${formatSignedTaka(balance)} ($balanceStatusLabel)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = if (isAdvance) MaterialTheme.colorScheme.primary else messColors.dueRed,
            )
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
          ) {
            Icon(
              imageVector = Icons.Outlined.AccountBalanceWallet,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = strings.viewWalletHint,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    // Meal Off Quick Card
    item {
      val permOff = member?.permanentMealOff.orEmpty()
      val myUpcomingCount = uiState.mealOffEntries.count {
        it.userId == uiState.currentMemberId && it.date >= uiState.todayDateIso
      }
      val mealOffSub = when {
        permOff.isNotEmpty() -> "${strings.permanentMealOffBadge}: ${MealOffHelper.formatMealsLabel(permOff, isBn)}"
        myUpcomingCount > 0 -> "${localizedDigits(myUpcomingCount.toString())} ${strings.mealOffCountSuffix}"
        else -> strings.mealOffSubtitleMember
      }
      Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 18.dp)) {
        MessCard(
          onClick = onOpenMealOff,
          contentPadding = PaddingValues(16.dp),
          modifier = Modifier.testTag("member_dashboard_meal_off_card"),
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
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(
                    if (permOff.isNotEmpty() || myUpcomingCount > 0) messColors.dueRedSoft
                    else messColors.advanceGreenSoft,
                  ),
              ) {
                Icon(
                  imageVector = Icons.Outlined.EventBusy,
                  contentDescription = strings.mealOffTitle,
                  tint = if (permOff.isNotEmpty() || myUpcomingCount > 0) messColors.dueRed else MaterialTheme.colorScheme.primary,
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
                  text = mealOffSub,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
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

    // My Account Breakdown (Live Estimate)
    item {
      Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          SectionTitle(title = strings.myAccountTitle)
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(messColors.advanceGreenSoft)
              .padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Text(
              text = if (isBn) "আনুমানিক" else "Estimated",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = messColors.textAccentGreen,
            )
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
        MessCard(
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          modifier = Modifier.testTag("member_dashboard_estimate_card"),
        ) {
          AccountDetailRow(
            label = strings.estimatedMealRateLabel,
            value = formatMealRate(calc.mealRateExact),
          )
          HorizontalDivider(color = messColors.border, thickness = 1.dp)
          AccountDetailRow(
            label = strings.mealBillLabel,
            value = if (calc.totalChargeableMeals > 0.0) formatTaka(myCalc?.mealBill ?: 0) else if (isBn) "৳০" else "৳0",
          )
          HorizontalDivider(color = messColors.border, thickness = 1.dp)
          AccountDetailRow(
            label = strings.extraShareCol,
            value = formatTaka(myCalc?.extraShare ?: 0),
          )
          HorizontalDivider(color = messColors.border, thickness = 1.dp)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = strings.estimatedBillLabel,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = formatTaka(myCalc?.totalBill ?: 0),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = strings.estimateDisclaimerNote,
            style = MaterialTheme.typography.bodySmall,
            color = messColors.secondaryText,
          )
          Spacer(modifier = Modifier.height(6.dp))
        }
      }
      Spacer(modifier = Modifier.height(20.dp))
    }

    // Notice Board Card (always reachable)
    item {
      Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        SectionTitle(title = strings.noticeBoardTitle)
        Spacer(modifier = Modifier.height(10.dp))
        MessCard(
          onClick = onOpenNotices,
          contentPadding = PaddingValues(16.dp),
          modifier = Modifier.testTag("member_dashboard_notices_card"),
        ) {
          if (pinnedNotice != null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Outlined.NotificationsActive,
                  contentDescription = strings.noticeBoardTitle,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = if (isBn) pinnedNotice.titleBn else pinnedNotice.titleEn,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = strings.noticeBoardTitle,
                tint = messColors.secondaryText,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = if (isBn) pinnedNotice.bodyBn else pinnedNotice.bodyEn,
              style = MaterialTheme.typography.bodyMedium,
              color = messColors.secondaryText,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = if (isBn) pinnedNotice.dateBn else pinnedNotice.dateEn,
              style = MaterialTheme.typography.bodySmall,
              color = messColors.secondaryText,
            )
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Outlined.NotificationsActive,
                  contentDescription = strings.noticeBoardTitle,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = strings.noNoticesMsg,
                  style = MaterialTheme.typography.bodyMedium,
                  color = messColors.secondaryText,
                )
              }
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = strings.noticeBoardTitle,
                tint = messColors.secondaryText,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AccountDetailRow(
  label: String,
  value: String,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 13.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
