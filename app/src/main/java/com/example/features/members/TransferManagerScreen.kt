package com.example.features.members

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.MessPrimaryButton
import com.example.ui.components.RolePillChip
import com.example.ui.strings.AppStrings
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState

@Composable
fun TransferManagerScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onConfirmTransfer: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn
  val eligibleMembers = remember(uiState.members, uiState.currentMemberId) {
    uiState.members.filter { it.id != uiState.currentMemberId }
  }
  val currentManager = uiState.currentMember
  val currentManagerName = uiState.realUserDisplayName().ifBlank {
    currentManager?.let { if (isBn) it.nameBn else it.nameEn }.orEmpty()
  }

  var selectedMemberId by remember(eligibleMembers) {
    mutableStateOf<String?>(null)
  }
  var isConfirmStep by remember { mutableStateOf(false) }

  val selectedMember = remember(eligibleMembers, selectedMemberId) {
    eligibleMembers.firstOrNull { it.id == selectedMemberId }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("transfer_manager_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.transferManagerTitle,
      subtitle = messName,
      onBackClick = {
        if (isConfirmStep && !uiState.messActionLoading) {
          isConfirmStep = false
        } else {
          onBackClick()
        }
      },
    )

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .navigationBarsPadding(),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Current Manager Card
      item {
        MessCard(contentPadding = PaddingValues(16.dp)) {
          Text(
            text = if (isBn) "বর্তমান ম্যানেজার" else "Current Manager",
            style = MaterialTheme.typography.labelMedium,
            color = messColors.secondaryText,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            MemberAvatar(
              initials = currentManager?.initials ?: "M",
              photoUrl = uiState.userProfile?.resolvedPhoto().orEmpty()
                .ifBlank { currentManager?.resolvedPhoto().orEmpty() },
              photoData = uiState.userProfile?.photoData.orEmpty()
                .ifBlank { currentManager?.photoData.orEmpty() },
              size = 44.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = currentManagerName.ifBlank { strings.managerBadge },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (!uiState.userProfile?.phone.isNullOrBlank()) {
                Text(
                  text = uiState.userProfile?.phone.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                )
              }
            }
            RolePillChip(text = strings.managerBadge)
          }
        }
      }

      if (isConfirmStep && selectedMember != null) {
        val targetName = if (isBn) selectedMember.nameBn else selectedMember.nameEn
        val targetSubtitle = listOf(selectedMember.roomNumber, selectedMember.phone)
          .filter { it.isNotBlank() }
          .joinToString(" • ")

        item {
          Surface(
            shape = flatCornerShape(10, 14),
            color = messColors.dueRedSoft,
            border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = messColors.dueRed,
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = if (isBn) {
                  "আপনি কি নিশ্চিত? দায়িত্ব হস্তান্তরের পর $targetName এই মেসের ম্যানেজার হবেন এবং আপনি সাধারণ সদস্য হয়ে যাবেন।"
                } else {
                  "Are you sure? After transferring the role, $targetName will become the manager of this mess and you will become a regular member."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        item {
          MessCard(contentPadding = PaddingValues(18.dp)) {
            Text(
              text = if (isBn) "নতুন ম্যানেজার" else "New Manager",
              style = MaterialTheme.typography.labelMedium,
              color = messColors.textAccentGreen,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              MemberAvatar(
                initials = selectedMember.initials,
                photoUrl = uiState.memberPhotoUrls[selectedMember.id]?.takeIf { it.isNotBlank() }
                  ?: selectedMember.resolvedPhoto(),
                photoData = selectedMember.photoData,
                size = 54.dp,
              )
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = targetName,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (targetSubtitle.isNotBlank()) {
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = targetSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = messColors.secondaryText,
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                enabled = !uiState.messActionLoading,
                onClick = { isConfirmStep = false },
                shape = flatCornerShape(8, 12),
                border = BorderStroke(1.dp, messColors.border),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("transfer_cancel_button"),
              ) {
                Text(strings.cancelBtn, color = messColors.secondaryText)
              }
              Button(
                enabled = !uiState.messActionLoading,
                onClick = { onConfirmTransfer(selectedMember.id) },
                shape = flatCornerShape(8, 12),
                elevation = flatButtonElevation(),
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("transfer_confirm_button"),
              ) {
                if (uiState.messActionLoading) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                } else {
                  Text(strings.transferManagerConfirmBtn, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      } else {
        // Info banner
        item {
          Surface(
            shape = flatCornerShape(10, 12),
            color = messColors.advanceGreenSoft,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = strings.transferManagerSelectMemberTitle,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = messColors.textAccentGreen,
              )
            }
          }
        }

        if (eligibleMembers.isEmpty()) {
          item {
            MessCard(contentPadding = PaddingValues(24.dp)) {
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(
                  imageVector = Icons.Outlined.Group,
                  contentDescription = null,
                  tint = messColors.secondaryText,
                  modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = strings.noOtherMembersToTransferMsg,
                  style = MaterialTheme.typography.bodyMedium,
                  color = messColors.secondaryText,
                )
              }
            }
          }
        } else {
          items(eligibleMembers, key = { it.id }) { member ->
            val isSelected = selectedMemberId == member.id
            val memberName = if (isBn) member.nameBn else member.nameEn
            val subtitle = listOf(member.roomNumber, member.phone)
              .filter { it.isNotBlank() }
              .joinToString(" • ")

            Surface(
              shape = flatCornerShape(10, 14),
              color = if (isSelected) messColors.advanceGreenSoft else MaterialTheme.colorScheme.surface,
              border = BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else messColors.border,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !uiState.messActionLoading) {
                  selectedMemberId = member.id
                }
                .testTag("transfer_select_${member.id}"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                RadioButton(
                  selected = isSelected,
                  onClick = { selectedMemberId = member.id },
                  colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary),
                )
                Spacer(modifier = Modifier.width(6.dp))
                MemberAvatar(
                  initials = member.initials,
                  photoUrl = uiState.memberPhotoUrls[member.id]?.takeIf { it.isNotBlank() }
                    ?: member.resolvedPhoto(),
                  photoData = member.photoData,
                  size = 40.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = memberName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (subtitle.isNotBlank()) {
                    Text(
                      text = subtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = messColors.secondaryText,
                    )
                  }
                }
              }
            }
          }

          item {
            Spacer(modifier = Modifier.height(6.dp))
            MessPrimaryButton(
              text = strings.transferManagerConfirmTitle,
              enabled = selectedMember != null && !uiState.messActionLoading,
              onClick = {
                if (selectedMember != null) {
                  isConfirmStep = true
                }
              },
              testTag = "transfer_continue_button",
            )
          }
        }
      }
    }
  }
}
