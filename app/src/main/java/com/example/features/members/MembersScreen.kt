package com.example.features.members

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.UserRole
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.RolePillChip
import com.example.ui.components.StatusPillChip
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatSignedTaka
import com.example.ui.strings.formatTaka
import com.example.ui.theme.LocalMessColors
import com.example.viewmodel.MessUiState

@Composable
fun MembersScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onOpenTransferManager: () -> Unit = {},
  onMemberClick: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("members_screen"),
    contentPadding = PaddingValues(bottom = 24.dp),
  ) {
    item {
      DeepGreenHeaderBand(
        title = strings.membersScreenTitle,
        subtitle = if (isBn) uiState.messNameBn else uiState.messNameEn,
        badgeText = "${uiState.totalMembersCount}",
      )
      if (isManager) {
        Spacer(modifier = Modifier.height(14.dp))
        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
          OutlinedButton(
            onClick = onOpenTransferManager,
            enabled = !uiState.messActionLoading,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = MaterialTheme.colorScheme.surface,
              contentColor = messColors.textAccentGreen,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("members_transfer_manager_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.SwapHoriz,
              contentDescription = strings.transferManagerTitle,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.transferManagerTitle,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
    }

    items(uiState.members, key = { it.id }) { member ->
      val balance = uiState.effectiveMemberBalance(member)
      val isDue = balance < 0
      val statusText = if (isDue) {
        "${strings.dueLabel} ${formatTaka(balance)}"
      } else {
        "${strings.advanceLabel} ${formatSignedTaka(balance)}"
      }
      val memberSubtitle = listOf(member.phone, member.roomNumber)
        .filter { it.isNotBlank() }
        .joinToString(" • ")

      Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
        MessCard(
          onClick = if (isManager) {
            { onMemberClick(member.id) }
          } else null,
          contentPadding = PaddingValues(14.dp),
          modifier = Modifier.testTag("member_row_${member.id}"),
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
                initials = member.initials,
                photoUrl = member.photoUrl,
                photoData = member.photoData,
                size = 44.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = if (isBn) member.nameBn else member.nameEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  if (member.isManager) {
                    RolePillChip(text = strings.managerBadge)
                  }
                }
                if (memberSubtitle.isNotBlank()) {
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = memberSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = messColors.secondaryText,
                  )
                }
              }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              StatusPillChip(text = statusText, isDue = isDue)
              if (isManager) {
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
        }
      }
    }
  }
}
