package com.example.features.bazar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.model.UserRole
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.MessPrimaryButton
import com.example.ui.components.MessTextField
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.isoDateToUtcMillis
import com.example.ui.strings.utcMillisToIsoDate
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BazarDutyScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onOpenAssignDuty: () -> Unit = {},
  onDeleteDuty: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER
  val membersById = remember(uiState.members) { uiState.members.associateBy { it.id } }

  val upcomingDuties = remember(uiState.bazarDuties, uiState.todayDateIso) {
    uiState.bazarDuties.sortedBy { it.date }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("bazar_duty_screen"),
  ) {
    DeepGreenHeaderBand(
      title = if (isBn) "বাজারের পালা" else "Bazar Duty Schedule",
      subtitle = if (isBn) uiState.messNameBn else uiState.messNameEn,
      onBackClick = onBackClick,
    )

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .navigationBarsPadding(),
      contentPadding = PaddingValues(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (isManager) {
        item {
          MessPrimaryButton(
            text = if (isBn) "নতুন বাজারের পালা দিন" else "Assign Bazar Duty",
            onClick = onOpenAssignDuty,
            testTag = "bazar_duty_add_btn",
          )
        }
      }

      if (upcomingDuties.isEmpty()) {
        item {
          MessCard(contentPadding = PaddingValues(24.dp)) {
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
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = if (isBn) "এখনো কোনো বাজারের পালা নির্ধারণ করা হয়নি।" else "No bazar duty assigned yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = messColors.secondaryText,
              )
            }
          }
        }
      } else {
        items(upcomingDuties, key = { it.id }) { duty ->
          val isToday = duty.date == uiState.todayDateIso
          val names = duty.assignedUserIds.mapNotNull { uid ->
            membersById[uid]?.let { if (isBn) it.nameBn else it.nameEn }
          }.joinToString(", ").ifBlank { if (isBn) "সদস্য" else "Member" }
          val isDeleting = uiState.deletingBazarDutyId == duty.id

          MessCard(
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.testTag("bazar_duty_card_${duty.date}"),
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
                Icon(
                  imageVector = Icons.Outlined.CalendarToday,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = formatBengaliHandoverDate(duty.date),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (isToday) {
                  Spacer(modifier = Modifier.width(8.dp))
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = messColors.advanceGreenSoft,
                  ) {
                    Text(
                      text = strings.todayTag,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = messColors.textAccentGreen,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
              }
              if (isManager) {
                IconButton(
                  enabled = !isDeleting && uiState.deletingBazarDutyId == null,
                  onClick = { onDeleteDuty(duty.id) },
                  modifier = Modifier.size(48.dp),
                ) {
                  if (isDeleting) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      strokeWidth = 2.dp,
                      color = messColors.dueRed,
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Outlined.Delete,
                      contentDescription = strings.deleteBtn,
                      tint = messColors.dueRed,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              val firstMember = duty.assignedUserIds.firstOrNull()?.let { membersById[it] }
              if (firstMember != null) {
                val photoUrl = uiState.memberPhotoUrls[firstMember.id]?.takeIf { it.isNotBlank() }
                  ?: firstMember.resolvedPhoto()
                MemberAvatar(
                  initials = firstMember.initials,
                  photoUrl = photoUrl,
                  photoData = firstMember.photoData,
                  size = 34.dp,
                )
              } else {
                Icon(
                  imageVector = Icons.Outlined.Group,
                  contentDescription = null,
                  tint = messColors.secondaryText,
                  modifier = Modifier.size(20.dp),
                )
              }
              Text(
                text = names,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (duty.note.isNotBlank()) {
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = duty.note,
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssignBazarDutyScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onSaveDuty: (dateIso: String, assignedUserIds: List<String>, note: String, onSuccess: () -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn

  var showDatePicker by remember { mutableStateOf(false) }
  var selectedDateIso by remember(uiState.todayDateIso) { mutableStateOf(uiState.todayDateIso) }
  var noteInput by remember { mutableStateOf("") }
  val selectedMemberIds = remember { mutableStateListOf<String>() }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("assign_bazar_duty_screen"),
  ) {
    DeepGreenHeaderBand(
      title = if (isBn) "বাজারের পালা নির্ধারণ" else "Assign Bazar Duty",
      subtitle = messName,
      onBackClick = onBackClick,
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .imePadding()
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      MessCard(contentPadding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Text(
            text = strings.bazarDateLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = messColors.secondaryText,
          )
          Surface(
            shape = flatCornerShape(8, 12),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, messColors.border),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .clickable(enabled = !uiState.isSavingBazarDuty) { showDatePicker = true }
              .testTag("assign_duty_date_btn"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = formatBengaliHandoverDate(selectedDateIso),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          Text(
            text = if (isBn) "সদস্য নির্বাচন করুন (সর্বোচ্চ ৫ জন)" else "Select members (max 5)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = messColors.secondaryText,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            uiState.members.forEach { member ->
              val selected = member.id in selectedMemberIds
              FilterChip(
                selected = selected,
                onClick = {
                  if (!uiState.isSavingBazarDuty) {
                    if (selected) {
                      selectedMemberIds.remove(member.id)
                    } else if (selectedMemberIds.size < 5) {
                      selectedMemberIds.add(member.id)
                    }
                  }
                },
                label = { Text(if (isBn) member.nameBn else member.nameEn) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = messColors.advanceGreenSoft,
                  selectedLabelColor = messColors.textAccentGreen,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
              )
            }
          }

          MessTextField(
            value = noteInput,
            onValueChange = { noteInput = it.take(200) },
            label = if (isBn) "নোট (ঐচ্ছিক)" else "Note (optional)",
            placeholder = if (isBn) "যেমন: মাছ ও সবজি আনবেন" else "e.g. Fish and vegetables",
            enabled = !uiState.isSavingBazarDuty,
            testTag = "assign_duty_note_input",
          )
        }
      }

      MessPrimaryButton(
        text = strings.saveBtn,
        isLoading = uiState.isSavingBazarDuty,
        enabled = !uiState.isSavingBazarDuty && selectedMemberIds.isNotEmpty(),
        onClick = {
          onSaveDuty(selectedDateIso, selectedMemberIds.toList(), noteInput, onBackClick)
        },
        testTag = "assign_duty_save_btn",
      )
    }
  }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = isoDateToUtcMillis(selectedDateIso),
    )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              selectedDateIso = utcMillisToIsoDate(millis)
            }
            showDatePicker = false
          },
        ) {
          Text(strings.saveBtn, color = MaterialTheme.colorScheme.primary)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text(strings.cancelBtn, color = messColors.secondaryText)
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}
