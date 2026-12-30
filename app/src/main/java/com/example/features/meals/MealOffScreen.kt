package com.example.features.meals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.MealOffCutoffHelper
import com.example.model.MealOffEntry
import com.example.model.MealOffHelper
import com.example.model.MealOffSlots
import com.example.model.MessMember
import com.example.model.UserRole
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.SectionTitle
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.isoDateToUtcMillis
import com.example.ui.strings.localizedDigits
import com.example.ui.strings.utcMillisToIsoDate
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MealOffScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onSaveMealOff: (dateIso: String, mealsOff: List<String>, onSuccess: () -> Unit) -> Unit,
  onDeleteMealOff: (MealOffEntry) -> Unit,
  onTogglePermanentMealOff: (slotKey: String, turnOff: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER
  val todayIso = uiState.todayDateIso
  val membersById = remember(uiState.members) { uiState.members.associateBy { it.id } }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("meal_off_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.mealOffTitle,
      subtitle = if (isManager) strings.mealOffSubtitleManager else strings.mealOffSubtitleMember,
      onBackClick = onBackClick,
    )

    if (isManager) {
      ManagerMealOffContent(
        uiState = uiState,
        strings = strings,
        membersById = membersById,
        isBn = isBn,
        todayIso = todayIso,
      )
    } else {
      MemberMealOffContent(
        uiState = uiState,
        strings = strings,
        todayIso = todayIso,
        onSaveMealOff = onSaveMealOff,
        onDeleteMealOff = onDeleteMealOff,
        onTogglePermanentMealOff = onTogglePermanentMealOff,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MemberMealOffContent(
  uiState: MessUiState,
  strings: AppStrings,
  todayIso: String,
  onSaveMealOff: (dateIso: String, mealsOff: List<String>, onSuccess: () -> Unit) -> Unit,
  onDeleteMealOff: (MealOffEntry) -> Unit,
  onTogglePermanentMealOff: (slotKey: String, turnOff: Boolean) -> Unit,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val currentMember = uiState.currentMember
  val permanentOffSet = remember(currentMember?.permanentMealOff) {
    currentMember?.permanentMealOff?.map { it.trim().lowercase() }?.toSet().orEmpty()
  }
  val myEntries = remember(uiState.mealOffEntries, uiState.currentMemberId, todayIso) {
    uiState.mealOffEntries
      .filter { it.userId == uiState.currentMemberId && it.date >= todayIso }
      .sortedBy { it.date }
  }

  var selectedDateIso by rememberSaveable { mutableStateOf(todayIso) }
  var showDatePicker by remember { mutableStateOf(false) }
  var selectedMeals by remember(selectedDateIso) { mutableStateOf<Set<String>>(emptySet()) }

  // Pre-fill selected meals if this date already has an off entry
  LaunchedEffect(selectedDateIso, myEntries) {
    val existing = myEntries.firstOrNull { it.date == selectedDateIso }
    selectedMeals = existing?.mealsOff?.map { it.trim().lowercase() }?.toSet().orEmpty()
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("member_meal_off_content"),
    contentPadding = PaddingValues(20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Permanent Meal Off Card
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(title = strings.permanentMealOffTitle)
        MessCard(
          modifier = Modifier.testTag("permanent_meal_off_card"),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
          Text(
            text = strings.permanentMealOffHint,
            style = MaterialTheme.typography.bodySmall,
            color = messColors.secondaryText,
          )
          Spacer(modifier = Modifier.height(8.dp))

          MealOffSlots.ALL.forEachIndexed { index, slotKey ->
            if (index > 0) {
              HorizontalDivider(color = messColors.border, thickness = 1.dp)
            }
            val isOff = slotKey in permanentOffSet
            val isUpdating = uiState.updatingPermanentMealOffSlot == slotKey
            val anyUpdating = uiState.updatingPermanentMealOffSlot != null
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(vertical = 6.dp),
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
                    .background(if (isOff) messColors.dueRedSoft else messColors.advanceGreenSoft),
                ) {
                  Icon(
                    imageVector = mealSlotIcon(slotKey),
                    contentDescription = null,
                    tint = if (isOff) messColors.dueRed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = MealOffHelper.slotLabel(slotKey, isBn),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  if (isOff) {
                    Text(
                      text = strings.permanentMealOffActiveLabel,
                      style = MaterialTheme.typography.labelSmall,
                      color = messColors.dueRed,
                      fontWeight = FontWeight.Medium,
                    )
                  }
                }
              }
              if (isUpdating) {
                CircularProgressIndicator(
                  modifier = Modifier
                    .padding(end = 12.dp)
                    .size(20.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.primary,
                )
              } else {
                Switch(
                  checked = isOff,
                  onCheckedChange = { checked ->
                    onTogglePermanentMealOff(slotKey, checked)
                  },
                  enabled = !anyUpdating,
                  colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = messColors.dueRed,
                  ),
                  modifier = Modifier.testTag("permanent_meal_off_switch_$slotKey"),
                )
              }
            }
          }
        }
      }
    }

    // 2. Temporary Meal Off Card
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(title = strings.temporaryMealOffTitle)
        MessCard(
          modifier = Modifier.testTag("temporary_meal_off_card"),
          contentPadding = PaddingValues(16.dp),
        ) {
          Text(
            text = strings.selectMealOffDateLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Surface(
            onClick = { showDatePicker = true },
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, messColors.border),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("meal_off_date_picker_btn"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Outlined.CalendarToday,
                  contentDescription = strings.selectMealOffDateLabel,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = formatBengaliHandoverDate(selectedDateIso),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              if (selectedDateIso == todayIso) {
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
          }

          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = strings.selectMealsToTurnOffLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(8.dp))

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MealOffSlots.ALL.forEach { slotKey ->
              val isSelected = slotKey in selectedMeals
              val cutoffTime = MealOffCutoffHelper.cutoffForSlot(uiState.messSettings, slotKey)
              val isCutoffPassed = cutoffTime.isNotBlank() &&
                MealOffCutoffHelper.isSlotCutoffPassedNow(selectedDateIso, todayIso, cutoffTime)
              Surface(
                shape = flatCornerShape(8, 10),
                color = when {
                  isCutoffPassed -> messColors.border.copy(alpha = 0.4f)
                  isSelected -> messColors.dueRedSoft
                  else -> MaterialTheme.colorScheme.background
                },
                border = BorderStroke(
                  width = if (isSelected && !isCutoffPassed) 1.5.dp else 1.dp,
                  color = when {
                    isCutoffPassed -> messColors.border
                    isSelected -> messColors.dueRed
                    else -> messColors.border
                  },
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .clip(flatCornerShape(8, 10))
                  .clickable(enabled = !isCutoffPassed) {
                    selectedMeals = if (isSelected) {
                      selectedMeals - slotKey
                    } else {
                      selectedMeals + slotKey
                    }
                  }
                  .testTag("meal_off_chip_$slotKey"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = mealSlotIcon(slotKey),
                      contentDescription = null,
                      tint = when {
                        isCutoffPassed -> messColors.secondaryText.copy(alpha = 0.55f)
                        isSelected -> messColors.dueRed
                        else -> messColors.secondaryText
                      },
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                      Text(
                        text = MealOffHelper.slotLabel(slotKey, isBn),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                          isCutoffPassed -> messColors.secondaryText
                          isSelected -> messColors.dueRed
                          else -> MaterialTheme.colorScheme.onSurface
                        },
                      )
                      if (cutoffTime.isNotBlank()) {
                        Text(
                          text = if (isCutoffPassed) {
                            if (isBn) "সময় শেষ (${localizedDigits(cutoffTime)})" else "Cutoff passed ($cutoffTime)"
                          } else {
                            if (isBn) "শেষ সময়: ${localizedDigits(cutoffTime)}" else "Cutoff: $cutoffTime"
                          },
                          style = MaterialTheme.typography.labelSmall,
                          color = if (isCutoffPassed) messColors.dueRed else messColors.secondaryText,
                        )
                      }
                    }
                  }
                  if (isSelected && !isCutoffPassed) {
                    Icon(
                      imageVector = Icons.Filled.Check,
                      contentDescription = strings.mealOffShortBadge,
                      tint = messColors.dueRed,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
          Button(
            onClick = {
              onSaveMealOff(selectedDateIso, MealOffHelper.normalizeSlots(selectedMeals)) {}
            },
            enabled = !uiState.isSavingMealOff && selectedMeals.isNotEmpty(),
            shape = flatCornerShape(8, 10),
            elevation = flatButtonElevation(),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("save_meal_off_btn"),
          ) {
            if (uiState.isSavingMealOff) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Text(
                text = strings.saveMealOffBtn,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }
    }

    // 3. My Scheduled Off Entries
    item {
      SectionTitle(title = strings.myMealOffListTitle)
    }

    if (myEntries.isEmpty()) {
      item {
        MessCard(contentPadding = PaddingValues(20.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.EventBusy,
              contentDescription = null,
              tint = messColors.secondaryText,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.noTemporaryMealOffMsg,
              style = MaterialTheme.typography.bodyMedium,
              color = messColors.secondaryText,
            )
          }
        }
      }
    } else {
      items(myEntries, key = { it.id }) { entry ->
        val isDeleting = uiState.deletingMealOffId == entry.id
        MessCard(
          modifier = Modifier.testTag("my_meal_off_entry_${entry.id}"),
          contentPadding = PaddingValues(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = formatBengaliHandoverDate(entry.date),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (entry.date == todayIso) {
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
              Spacer(modifier = Modifier.height(6.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                MealOffHelper.normalizeSlots(entry.mealsOff).forEach { slotKey ->
                  MealOffPill(text = MealOffHelper.slotLabel(slotKey, isBn))
                }
              }
            }
            IconButton(
              onClick = { onDeleteMealOff(entry) },
              enabled = !isDeleting && uiState.deletingMealOffId == null,
              modifier = Modifier
                .size(48.dp)
                .testTag("delete_meal_off_btn_${entry.id}"),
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
      }
    }
  }

  if (showDatePicker) {
    val todayUtcMillis = remember(todayIso) { isoDateToUtcMillis(todayIso) ?: 0L }
    val initialUtcMillis = remember(selectedDateIso, todayUtcMillis) {
      val parsed = isoDateToUtcMillis(selectedDateIso) ?: todayUtcMillis
      maxOf(parsed, todayUtcMillis)
    }
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = initialUtcMillis,
      selectableDates = object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long): Boolean {
          return utcTimeMillis >= todayUtcMillis
        }
      },
    )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              val picked = utcMillisToIsoDate(millis)
              if (MealOffHelper.isDateAllowedForOff(picked, todayIso)) {
                selectedDateIso = picked
              }
            }
            showDatePicker = false
          },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(strings.okBtn, fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showDatePicker = false },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(strings.cancelBtn)
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManagerMealOffContent(
  uiState: MessUiState,
  strings: AppStrings,
  membersById: Map<String, MessMember>,
  isBn: Boolean,
  todayIso: String,
) {
  val messColors = LocalMessColors.current
  val permanentMembers = remember(uiState.members) {
    uiState.members.filter { it.permanentMealOff.isNotEmpty() }
  }
  val temporaryEntries = remember(uiState.mealOffEntries, todayIso) {
    uiState.mealOffEntries
      .filter { it.date >= todayIso }
      .sortedWith(compareBy<MealOffEntry> { it.date }.thenBy { it.userId })
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("manager_meal_off_content"),
    contentPadding = PaddingValues(20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Permanent Meal Off Members
    item {
      SectionTitle(title = strings.permanentMealOffTitle)
    }

    if (permanentMembers.isEmpty()) {
      item {
        MessCard(contentPadding = PaddingValues(20.dp)) {
          Text(
            text = strings.noPermanentMealOffMsg,
            style = MaterialTheme.typography.bodyMedium,
            color = messColors.secondaryText,
          )
        }
      }
    } else {
      items(permanentMembers, key = { "perm_${it.id}" }) { member ->
        val displayName = if (isBn) member.nameBn else member.nameEn
        val photoUrl = uiState.memberPhotoUrls[member.id]?.takeIf { it.isNotBlank() }
          ?: member.resolvedPhoto()
        MessCard(
          modifier = Modifier.testTag("manager_permanent_meal_off_${member.id}"),
          contentPadding = PaddingValues(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            MemberAvatar(
              initials = member.initials,
              photoUrl = photoUrl,
              photoData = member.photoData,
              size = 38.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = displayName,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Surface(
                  shape = RoundedCornerShape(50),
                  color = messColors.dueRedSoft,
                ) {
                  Text(
                    text = strings.permanentMealOffBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = messColors.dueRed,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                MealOffHelper.normalizeSlots(member.permanentMealOff).forEach { slotKey ->
                  MealOffPill(text = MealOffHelper.slotLabel(slotKey, isBn))
                }
              }
            }
          }
        }
      }
    }

    // 2. Temporary Date-Specific Off Entries
    item {
      Spacer(modifier = Modifier.height(6.dp))
      SectionTitle(title = strings.temporaryMealOffTitle)
    }

    if (temporaryEntries.isEmpty()) {
      item {
        MessCard(contentPadding = PaddingValues(20.dp)) {
          Text(
            text = strings.noTemporaryMealOffMsg,
            style = MaterialTheme.typography.bodyMedium,
            color = messColors.secondaryText,
          )
        }
      }
    } else {
      items(temporaryEntries, key = { it.id }) { entry ->
        val member = membersById[entry.userId]
        val displayName = member?.let { if (isBn) it.nameBn else it.nameEn }.orEmpty()
          .ifBlank { if (isBn) "সদস্য" else "Member" }
        val photoUrl = uiState.memberPhotoUrls[entry.userId]?.takeIf { it.isNotBlank() }
          ?: member?.resolvedPhoto().orEmpty()
        MessCard(
          modifier = Modifier.testTag("manager_temp_meal_off_${entry.id}"),
          contentPadding = PaddingValues(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            MemberAvatar(
              initials = member?.initials?.ifBlank { if (isBn) "স" else "M" } ?: if (isBn) "স" else "M",
              photoUrl = photoUrl,
              photoData = member?.photoData.orEmpty(),
              size = 38.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = displayName,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = formatBengaliHandoverDate(entry.date),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = if (entry.date == todayIso) MaterialTheme.colorScheme.primary else messColors.secondaryText,
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                MealOffHelper.normalizeSlots(entry.mealsOff).forEach { slotKey ->
                  MealOffPill(text = MealOffHelper.slotLabel(slotKey, isBn))
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MealOffPill(text: String) {
  val messColors = LocalMessColors.current
  Surface(
    shape = RoundedCornerShape(50),
    color = messColors.dueRedSoft,
    border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.25f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = messColors.dueRed,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

private fun mealSlotIcon(slotKey: String): ImageVector = when (slotKey) {
  MealOffSlots.BREAKFAST -> Icons.Outlined.WbSunny
  MealOffSlots.LUNCH -> Icons.Outlined.Restaurant
  MealOffSlots.DINNER -> Icons.Outlined.DarkMode
  else -> Icons.Outlined.Restaurant
}
