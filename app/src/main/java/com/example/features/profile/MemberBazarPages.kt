package com.example.features.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.BazarMemberSummaryCalculator
import com.example.model.UserRole
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliDayMonth
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatTaka
import com.example.ui.strings.formatTakaExact
import com.example.ui.strings.shiftMonthId
import com.example.ui.strings.localizedDigits
import com.example.ui.theme.LocalMessColors
import com.example.viewmodel.MessUiState

@Composable
fun MemberBazarDetailScreen(
  memberId: String,
  initialMonthId: String,
  isSelf: Boolean,
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER
  val canView = isSelf || isManager

  LaunchedEffect(canView) {
    if (!canView) {
      onBackClick()
    }
  }
  if (!canView) return

  val targetMemberId = if (isSelf) uiState.currentMemberId else memberId
  val targetMember = remember(uiState.members, targetMemberId) {
    uiState.members.firstOrNull { it.id == targetMemberId }
  }
  val targetDisplayName = remember(targetMember, isSelf, isBn, uiState.userProfile) {
    when {
      isSelf -> uiState.realUserDisplayName().ifBlank {
        if (isBn) "আমার বাজার" else "My Bazar"
      }
      targetMember != null -> (if (isBn) targetMember.nameBn else targetMember.nameEn)
        .ifBlank { targetMember.nameBn }
        .ifBlank { targetMember.nameEn }
      else -> if (isBn) "সদস্য" else "Member"
    }
  }

  var selectedMonthId by rememberSaveable(targetMemberId, initialMonthId) {
    mutableStateOf(initialMonthId.ifBlank { uiState.currentMonthId })
  }
  val monthLabel = remember(selectedMonthId, isBn) { formatBengaliMonthYear(selectedMonthId) }

  val entries = remember(selectedMonthId, targetMemberId, uiState.bazarEntries) {
    BazarMemberSummaryCalculator.myEntriesForMonth(
      monthId = selectedMonthId,
      currentUserId = targetMemberId,
      bazarEntries = uiState.bazarEntries,
    )
  }
  val monthlyTotalExact = remember(entries) { entries.sumOf { it.shareAmountExact } }
  val countLabel = "${localizedDigits(entries.size.toString())} ${strings.bazarEntryCountSuffix}"

  val screenTestTag = if (isSelf) "my_bazar_screen" else "member_bazar_detail_screen"

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag(screenTestTag),
  ) {
    DeepGreenHeaderBand(
      title = if (isSelf) strings.myBazarTitle else targetDisplayName,
      subtitle = if (isSelf) targetDisplayName else strings.bazarMemberTotalsTitle,
      onBackClick = onBackClick,
      leadingAvatar = if (!isSelf && targetMember != null) {
        {
          val photoUrl = uiState.memberPhotoUrls[targetMember.id]?.takeIf { it.isNotBlank() }
            ?: targetMember.resolvedPhoto()
          MemberAvatar(
            initials = targetMember.initials.ifBlank { targetDisplayName.trim().take(1).ifBlank { if (isBn) "স" else "M" } },
            photoUrl = photoUrl,
            photoData = targetMember.photoData,
            size = 42.dp,
          )
        }
      } else {
        null
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        MonthSelectorBar(
          monthLabel = monthLabel,
          strings = strings,
          onPreviousMonth = { selectedMonthId = shiftMonthId(selectedMonthId, -1) },
          onNextMonth = { selectedMonthId = shiftMonthId(selectedMonthId, 1) },
          testTagPrefix = if (isSelf) "my_bazar" else "member_bazar",
        )
      }

      item {
        MessCard(
          contentPadding = PaddingValues(16.dp),
          modifier = Modifier.testTag(if (isSelf) "my_bazar_total_card" else "member_bazar_total_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = strings.myBazarMonthTotalLabel,
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = countLabel,
                style = MaterialTheme.typography.labelMedium,
                color = messColors.textAccentGreen,
                fontWeight = FontWeight.Medium,
              )
            }
            Text(
              text = formatTakaExact(monthlyTotalExact),
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag(if (isSelf) "my_bazar_total_amount" else "member_bazar_total_amount"),
            )
          }
        }
      }

      if (entries.isEmpty()) {
        item {
          MessCard(
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier.testTag(if (isSelf) "my_bazar_empty" else "member_bazar_empty"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Outlined.ShoppingBag,
                contentDescription = null,
                tint = messColors.secondaryText,
                modifier = Modifier.size(32.dp),
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = if (isSelf) strings.myBazarEmptyMsg else strings.memberBazarEmptyMsg,
                style = MaterialTheme.typography.bodyMedium,
                color = messColors.secondaryText,
              )
            }
          }
        }
      } else {
        items(entries, key = { it.entry.id }) { item ->
          val entry = item.entry
          val dateText = when {
            entry.date.isNotBlank() && isBn -> formatBengaliHandoverDate(entry.date)
            entry.date.isNotBlank() -> entry.date
            entry.dateTextBn.isNotBlank() && isBn -> entry.dateTextBn
            entry.dateTextEn.isNotBlank() -> entry.dateTextEn
            else -> formatBengaliDayMonth(entry.createdAtMillis)
          }
          val itemsText = (if (isBn) entry.itemsBn else entry.itemsEn)
            .ifBlank { entry.itemsBn }
            .ifBlank { entry.itemsEn }
            .ifBlank { strings.myBazarTitle }
          val sharedNote = if (item.isShared) {
            val countStr = localizedDigits(item.buyerCount.toString())
            "${strings.myBazarSharedTotalPrefix} ${formatTaka(entry.amount)} • $countStr ${strings.myBazarSharedSplitSuffix}"
          } else {
            null
          }

          MessCard(
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.testTag("member_bazar_entry_row_${entry.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = itemsText,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 3,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = dateText,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                )
                if (sharedNote != null) {
                  Spacer(modifier = Modifier.height(6.dp))
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = messColors.advanceGreenSoft,
                  ) {
                    Text(
                      text = sharedNote,
                      style = MaterialTheme.typography.labelSmall,
                      color = messColors.textAccentGreen,
                      fontWeight = FontWeight.Medium,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = formatTakaExact(item.shareAmountExact),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("member_bazar_entry_amount_${entry.id}"),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun AllMembersBazarScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onMemberClick: (memberId: String, monthId: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER

  LaunchedEffect(isManager) {
    if (!isManager) {
      onBackClick()
    }
  }
  if (!isManager) return

  var selectedMonthId by rememberSaveable { mutableStateOf(uiState.currentMonthId) }
  val monthLabel = remember(selectedMonthId, isBn) { formatBengaliMonthYear(selectedMonthId) }

  val monthEntries = remember(selectedMonthId, uiState.bazarEntries) {
    BazarMemberSummaryCalculator.entriesForMonth(uiState.bazarEntries, selectedMonthId)
  }
  val monthlyTotalBazar = remember(monthEntries) { monthEntries.sumOf { it.amount } }

  val summaries = remember(
    selectedMonthId,
    uiState.members,
    uiState.bazarEntries,
    uiState.currentMemberId,
  ) {
    BazarMemberSummaryCalculator.compute(
      monthId = selectedMonthId,
      members = uiState.members,
      bazarEntries = uiState.bazarEntries,
      isManager = true,
      currentUserId = uiState.currentMemberId,
    )
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("all_members_bazar_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.bazarMemberTotalsTitle,
      subtitle = monthLabel,
      onBackClick = onBackClick,
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        MonthSelectorBar(
          monthLabel = monthLabel,
          strings = strings,
          onPreviousMonth = { selectedMonthId = shiftMonthId(selectedMonthId, -1) },
          onNextMonth = { selectedMonthId = shiftMonthId(selectedMonthId, 1) },
          testTagPrefix = "all_members_bazar",
        )
      }

      item {
        MessCard(
          contentPadding = PaddingValues(16.dp),
          modifier = Modifier.testTag("all_members_bazar_month_total_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = strings.totalBazar,
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
              Spacer(modifier = Modifier.height(2.dp))
              val countText = "${localizedDigits(monthEntries.size.toString())} ${strings.bazarEntryCountSuffix}"
              Text(
                text = countText,
                style = MaterialTheme.typography.labelMedium,
                color = messColors.textAccentGreen,
                fontWeight = FontWeight.Medium,
              )
            }
            Text(
              text = formatTaka(monthlyTotalBazar),
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      items(summaries, key = { it.memberId }) { summary ->
        val member = summary.member
        val displayName = (if (isBn) member.nameBn else member.nameEn)
          .ifBlank { member.nameBn }
          .ifBlank { member.nameEn }
        val photoUrl = uiState.memberPhotoUrls[member.id]?.takeIf { it.isNotBlank() }
          ?: member.resolvedPhoto()
        val countText = "${localizedDigits(summary.entryCount.toString())} ${strings.bazarEntryCountSuffix}"
        val hasBazar = summary.totalAmountExact > 0.0 || summary.entryCount > 0

        MessCard(
          onClick = { onMemberClick(member.id, selectedMonthId) },
          contentPadding = PaddingValues(14.dp),
          modifier = Modifier.testTag("all_members_bazar_row_${member.id}"),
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
              MemberAvatar(
                initials = member.initials.ifBlank { displayName.trim().take(1).ifBlank { if (isBn) "স" else "M" } },
                photoUrl = photoUrl,
                photoData = member.photoData,
                size = 42.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = displayName,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = countText,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                  modifier = Modifier.testTag("all_members_bazar_count_${member.id}"),
                )
              }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = formatTakaExact(summary.totalAmountExact),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (hasBazar) MaterialTheme.colorScheme.primary else messColors.secondaryText,
                modifier = Modifier.testTag("all_members_bazar_amount_${member.id}"),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = messColors.secondaryText,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MonthSelectorBar(
  monthLabel: String,
  strings: AppStrings,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  testTagPrefix: String,
) {
  val messColors = LocalMessColors.current
  MessCard(contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      IconButton(
        onClick = onPreviousMonth,
        modifier = Modifier.testTag("${testTagPrefix}_prev_month_btn"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
          contentDescription = strings.previousMonthCd,
          tint = MaterialTheme.colorScheme.primary,
        )
      }
      Text(
        text = monthLabel,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = messColors.textAccentGreen,
        modifier = Modifier.testTag("${testTagPrefix}_month_label"),
      )
      IconButton(
        onClick = onNextMonth,
        modifier = Modifier.testTag("${testTagPrefix}_next_month_btn"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = strings.nextMonthCd,
          tint = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}
