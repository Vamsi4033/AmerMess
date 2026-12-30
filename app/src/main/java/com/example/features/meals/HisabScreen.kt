package com.example.features.meals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.features.reports.MonthlyPdfExporter
import com.example.model.AppLanguage
import com.example.model.DailyMealRow
import com.example.model.DepositLedgerCalculator
import com.example.model.MealOffReason
import com.example.model.MealSlot
import com.example.model.TrendChartHelper
import com.example.model.UserRole
import com.example.ui.components.DailyBazarBarChartCard
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.SectionTitle
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliMealCount
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatMealRate
import com.example.ui.strings.formatTaka
import com.example.ui.strings.localizedDigits
import com.example.ui.strings.shiftMonthId
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState

@Composable
fun HisabScreen(
  uiState: MessUiState,
  strings: AppStrings,
  dateLabel: String,
  onShiftDate: (Int) -> Unit,
  onStepMeal: (memberId: String, slot: MealSlot, delta: Int) -> Unit,
  onOpenExtraExpenses: () -> Unit = {},
  onOpenMealOff: () -> Unit = {},
  onShareError: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Daily Meals, 1 = Monthly Automatic Calculation

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("hisab_screen"),
  ) {
    DeepGreenHeaderBand(
      title = if (selectedTab == 0) strings.mealsScreenTitle else strings.monthlyAccountsTab,
      subtitle = if (uiState.language == AppLanguage.BN) uiState.messNameBn else uiState.messNameEn,
    )

    // Clean segmented tab bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SegmentButton(
        text = strings.dailyMealsTab,
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        modifier = Modifier.weight(1f),
        testTag = "tab_daily_meals",
      )
      SegmentButton(
        text = strings.monthlyAccountsTab,
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        modifier = Modifier.weight(1f),
        testTag = "tab_monthly_summary",
      )
    }

    if (selectedTab == 0) {
      MealsContent(
        uiState = uiState,
        strings = strings,
        dateLabel = dateLabel,
        onShiftDate = onShiftDate,
        onStepMeal = onStepMeal,
        onOpenMealOff = onOpenMealOff,
      )
    } else {
      MonthlyCalculationContent(
        uiState = uiState,
        strings = strings,
        onOpenExtraExpenses = onOpenExtraExpenses,
        onShareError = onShareError,
      )
    }
  }
}

@Composable
private fun SegmentButton(
  text: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String,
) {
  val messColors = LocalMessColors.current
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else messColors.border),
    modifier = modifier
      .height(48.dp)
      .testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun MealsContent(
  uiState: MessUiState,
  strings: AppStrings,
  dateLabel: String,
  onShiftDate: (Int) -> Unit,
  onStepMeal: (memberId: String, slot: MealSlot, delta: Int) -> Unit,
  onOpenMealOff: () -> Unit = {},
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER
  val isToday = uiState.selectedMealDateIso == uiState.todayDateIso

  val rowsByMember = uiState.dailyMeals.associateBy { it.memberId }
  val visibleMembers = uiState.visibleMembersForMealViews()
  val activeRows = visibleMembers.map { member ->
    rowsByMember[member.id] ?: DailyMealRow(member.id, 0.0, 0.0, 0.0, 0.0)
  }
  val totalBreakfast = activeRows.sumOf { it.breakfast }
  val totalLunch = activeRows.sumOf { it.lunch }
  val totalDinner = activeRows.sumOf { it.dinner }
  val totalGuest = activeRows.sumOf { it.guest }
  val grandTotal = activeRows.sumOf { it.total }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("meals_screen"),
    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Date Selector Header Card
    item {
      MessCard(contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(
            onClick = { onShiftDate(-1) },
            modifier = Modifier
              .size(48.dp)
              .testTag("meal_prev_day"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
              contentDescription = if (isBn) "পূর্বের দিন" else "Previous day",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Outlined.CalendarToday,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = dateLabel,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("meal_selected_date_label"),
            )
            if (isToday) {
              Spacer(modifier = Modifier.width(8.dp))
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(messColors.advanceGreenSoft)
                  .padding(horizontal = 8.dp, vertical = 2.dp),
              ) {
                Text(
                  text = strings.todayTag,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = messColors.textAccentGreen,
                )
              }
            }
          }
          IconButton(
            onClick = { onShiftDate(1) },
            modifier = Modifier
              .size(48.dp)
              .testTag("meal_next_day"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = if (isBn) "পরের দিন" else "Next day",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }

    val isSelectedMonthClosed = uiState.isMonthClosed(uiState.selectedMealDateIso.take(7))
    if (isSelectedMonthClosed) {
      item {
        Surface(
          color = messColors.dueRedSoft,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.25f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("meal_month_closed_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.Lock,
              contentDescription = strings.monthClosedBannerTitle,
              tint = messColors.dueRed,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.monthClosedBannerDesc,
              style = MaterialTheme.typography.bodySmall,
              color = messColors.dueRed,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    // Read-only notice for non-manager members
    if (!isManager) {
      item {
        Surface(
          color = messColors.advanceGreenSoft,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("meal_readonly_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.Info,
              contentDescription = null,
              tint = messColors.textAccentGreen,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = strings.readOnlyMealSheetHint,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.Medium,
              color = messColors.textAccentGreen,
            )
          }
        }
      }
    }

    // Meal Off quick entry button (Member: manage own off, Manager: view all offs)
    item {
      OutlinedButton(
        onClick = onOpenMealOff,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("daily_meals_meal_off_btn"),
      ) {
        Icon(
          imageVector = Icons.Outlined.EventBusy,
          contentDescription = strings.mealOffTitle,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = strings.mealOffTitle,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    // Member Rows
    if (visibleMembers.isEmpty()) {
      item {
        MessCard(contentPadding = PaddingValues(20.dp)) {
          Text(
            text = strings.noOtherMembersToTransferMsg,
            style = MaterialTheme.typography.bodyMedium,
            color = messColors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    } else {
      itemsIndexed(visibleMembers, key = { _, m -> m.id }) { _, member ->
        val mealRow = rowsByMember[member.id] ?: DailyMealRow(member.id, 0.0, 0.0, 0.0, 0.0)
        val photoUrl = uiState.memberPhotoUrls[member.id]?.takeIf { it.isNotBlank() }
          ?: member.resolvedPhoto()
        val displayName = if (isBn) member.nameBn else member.nameEn
        val isSavingMember = uiState.savingMealMemberId == member.id

        MessCard(
          modifier = Modifier.testTag("meal_member_card_${member.id}"),
          contentPadding = PaddingValues(14.dp),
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
                photoUrl = photoUrl,
                photoData = member.photoData,
                size = 38.dp,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (isSavingMember) {
                Spacer(modifier = Modifier.width(8.dp))
                CircularProgressIndicator(
                  modifier = Modifier.size(14.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(messColors.advanceGreenSoft)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
              Text(
                text = "${strings.totalCol}: ${formatBengaliMealCount(mealRow.total)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("meal_row_total_${member.id}"),
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          val selectedDateIso = uiState.selectedMealDateIso
          val breakfastOff = uiState.mealOffReasonFor(member.id, selectedDateIso, MealSlot.BREAKFAST)
          val lunchOff = uiState.mealOffReasonFor(member.id, selectedDateIso, MealSlot.LUNCH)
          val dinnerOff = uiState.mealOffReasonFor(member.id, selectedDateIso, MealSlot.DINNER)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            MealSlotStepper(
              label = strings.breakfastCol,
              value = mealRow.breakfast,
              isManager = isManager,
              canDecrement = breakfastOff == null && mealRow.breakfast > 0.0,
              canIncrement = breakfastOff == null && mealRow.breakfast < 2.0,
              offReason = breakfastOff,
              offBadgeText = strings.mealOffShortBadge,
              onDecrement = { onStepMeal(member.id, MealSlot.BREAKFAST, -1) },
              onIncrement = { onStepMeal(member.id, MealSlot.BREAKFAST, 1) },
              modifier = Modifier.weight(1f),
              testTagPrefix = "meal_stepper_breakfast_${member.id}",
            )
            MealSlotStepper(
              label = strings.lunchCol,
              value = mealRow.lunch,
              isManager = isManager,
              canDecrement = lunchOff == null && mealRow.lunch > 0.0,
              canIncrement = lunchOff == null && mealRow.lunch < 2.0,
              offReason = lunchOff,
              offBadgeText = strings.mealOffShortBadge,
              onDecrement = { onStepMeal(member.id, MealSlot.LUNCH, -1) },
              onIncrement = { onStepMeal(member.id, MealSlot.LUNCH, 1) },
              modifier = Modifier.weight(1f),
              testTagPrefix = "meal_stepper_lunch_${member.id}",
            )
            MealSlotStepper(
              label = strings.dinnerCol,
              value = mealRow.dinner,
              isManager = isManager,
              canDecrement = dinnerOff == null && mealRow.dinner > 0.0,
              canIncrement = dinnerOff == null && mealRow.dinner < 2.0,
              offReason = dinnerOff,
              offBadgeText = strings.mealOffShortBadge,
              onDecrement = { onStepMeal(member.id, MealSlot.DINNER, -1) },
              onIncrement = { onStepMeal(member.id, MealSlot.DINNER, 1) },
              modifier = Modifier.weight(1f),
              testTagPrefix = "meal_stepper_dinner_${member.id}",
            )
          }

          Spacer(modifier = Modifier.height(8.dp))

          GuestMealStepperRow(
            label = strings.guestCol,
            value = mealRow.guest,
            isManager = isManager,
            canDecrement = mealRow.guest > 0.0,
            onDecrement = { onStepMeal(member.id, MealSlot.GUEST, -1) },
            onIncrement = { onStepMeal(member.id, MealSlot.GUEST, 1) },
            testTagPrefix = "meal_stepper_guest_${member.id}",
          )
        }
      }
    }

    // Bottom Total Card for Selected Day
    item {
      MessCard(
        modifier = Modifier.testTag("meal_day_total_card"),
        contentPadding = PaddingValues(18.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.RestaurantMenu,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (isManager) strings.todaysTotalMealsLabel else strings.myMeals,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "${strings.breakfastCol} ${formatBengaliMealCount(totalBreakfast)} • " +
                "${strings.lunchCol} ${formatBengaliMealCount(totalLunch)} • " +
                "${strings.dinnerCol} ${formatBengaliMealCount(totalDinner)} • " +
                "${strings.guestCol} ${formatBengaliMealCount(totalGuest)}",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = formatBengaliMealCount(grandTotal),
            style = MaterialTheme.typography.headlineMedium,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("meal_day_grand_total"),
          )
        }
      }
    }
  }
}

@Composable
private fun MealSlotStepper(
  label: String,
  value: Double,
  isManager: Boolean,
  canDecrement: Boolean,
  canIncrement: Boolean,
  offReason: MealOffReason? = null,
  offBadgeText: String = "Off",
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  modifier: Modifier = Modifier,
  testTagPrefix: String,
) {
  val messColors = LocalMessColors.current
  val isOff = offReason != null
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(6.dp),
        color = when {
          isOff -> messColors.dueRedSoft.copy(alpha = 0.7f)
          value > 0.0 -> messColors.advanceGreenSoft
          else -> MaterialTheme.colorScheme.background
        },
        border = BorderStroke(
          width = 1.dp,
          color = when {
            isOff -> messColors.dueRed.copy(alpha = 0.25f)
            value > 0.0 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
            else -> messColors.border
          },
        ),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = when {
            isOff -> messColors.dueRed
            value > 0.0 -> messColors.textAccentGreen
            else -> MaterialTheme.colorScheme.onSurface
          },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }
      if (isOff) {
        Surface(
          shape = RoundedCornerShape(4.dp),
          color = messColors.dueRedSoft,
        ) {
          Text(
            text = offBadgeText,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = messColors.dueRed,
            modifier = Modifier
              .padding(horizontal = 4.dp, vertical = 1.dp)
              .testTag("${testTagPrefix}_off_badge"),
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    if (isManager) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isOff) messColors.border.copy(alpha = 0.45f) else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, messColors.border),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clickable(enabled = !isOff && canDecrement, onClick = onDecrement)
              .testTag("${testTagPrefix}_dec"),
          ) {
            Text(
              text = "−",
              fontSize = 17.sp,
              fontWeight = FontWeight.Bold,
              color = if (!isOff && canDecrement) MaterialTheme.colorScheme.onSurface else messColors.secondaryText.copy(alpha = 0.42f),
            )
          }
          Text(
            text = if (isOff) localizedDigits("0") else formatBengaliMealCount(value),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = when {
              isOff -> messColors.secondaryText.copy(alpha = 0.7f)
              value > 0.0 -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.onSurface
            },
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("${testTagPrefix}_val"),
          )
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clickable(enabled = !isOff && canIncrement, onClick = onIncrement)
              .testTag("${testTagPrefix}_inc"),
          ) {
            Text(
              text = "+",
              fontSize = 17.sp,
              fontWeight = FontWeight.Bold,
              color = if (!isOff && canIncrement) MaterialTheme.colorScheme.primary else messColors.secondaryText.copy(alpha = 0.42f),
            )
          }
        }
      }
    } else {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isOff) messColors.border.copy(alpha = 0.45f) else MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, messColors.border),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = if (isOff) offBadgeText else formatBengaliMealCount(value),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = when {
              isOff -> messColors.dueRed
              value > 0.0 -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.testTag("${testTagPrefix}_val"),
          )
        }
      }
    }
  }
}

@Composable
private fun GuestMealStepperRow(
  label: String,
  value: Double,
  isManager: Boolean,
  canDecrement: Boolean,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  testTagPrefix: String,
) {
  val messColors = LocalMessColors.current
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.background,
    border = BorderStroke(1.dp, messColors.border),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (isManager) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, messColors.border),
            modifier = Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(6.dp))
              .clickable(enabled = canDecrement, onClick = onDecrement)
              .testTag("${testTagPrefix}_dec"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "−",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (canDecrement) MaterialTheme.colorScheme.onSurface else messColors.secondaryText.copy(alpha = 0.42f),
              )
            }
          }
          Text(
            text = formatBengaliMealCount(value),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (value > 0.0) messColors.warningAmber else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
              .width(40.dp)
              .testTag("${testTagPrefix}_val"),
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, messColors.border),
            modifier = Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(6.dp))
              .clickable(onClick = onIncrement)
              .testTag("${testTagPrefix}_inc"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "+",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      } else {
        Text(
          text = formatBengaliMealCount(value),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = if (value > 0.0) messColors.warningAmber else MaterialTheme.colorScheme.onSurface,
          modifier = Modifier
            .padding(vertical = 8.dp)
            .testTag("${testTagPrefix}_val"),
        )
      }
    }
  }
}

@Composable
private fun MonthlyCalculationContent(
  uiState: MessUiState,
  strings: AppStrings,
  onOpenExtraExpenses: () -> Unit,
  onShareError: (String) -> Unit,
) {
  val context = LocalContext.current
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER
  var selectedMonthId by rememberSaveable(uiState.currentMonthId) {
    mutableStateOf(uiState.currentMonthId)
  }
  val monthLabel = formatBengaliMonthYear(selectedMonthId)
  val calc = remember(
    selectedMonthId,
    uiState.members,
    uiState.bazarEntries,
    uiState.mealRecords,
    uiState.extraExpenses,
    uiState.minimumMeal,
  ) {
    uiState.monthlyCalculationFor(selectedMonthId)
  }
  val selectedMonthExtraCount = remember(uiState.extraExpenses, selectedMonthId) {
    uiState.extraExpenses.count { it.date.startsWith(selectedMonthId) }
  }
  val dailyBazarPoints = remember(uiState.bazarEntries, selectedMonthId) {
    TrendChartHelper.dailyBazarPointsForMonth(uiState.bazarEntries, selectedMonthId)
  }
  val depositsByMember = remember(uiState.members, uiState.deposits, selectedMonthId, uiState.currentMonthId) {
    val monthDeposits = uiState.deposits.filter { it.date.startsWith(selectedMonthId) }
    uiState.members.associate { member ->
      val dep = if (selectedMonthId == uiState.currentMonthId) {
        member.totalDeposit
      } else {
        DepositLedgerCalculator.memberTotalDeposits(member.id, monthDeposits)
      }
      member.id to dep
    }
  }
  val myRow = calc.rowFor(uiState.currentMemberId)
  val visibleMembers = uiState.visibleMembersForMealViews()
  val messName = (if (isBn) uiState.messNameBn else uiState.messNameEn).ifBlank { strings.appName }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("monthly_meal_summary_tab"),
    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 0. Month Selector Bar
    item {
      MessCard(contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(
            onClick = { selectedMonthId = shiftMonthId(selectedMonthId, -1) },
            modifier = Modifier
              .size(48.dp)
              .testTag("monthly_calc_prev_month"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
              contentDescription = if (isBn) "পূর্বের মাস" else "Previous month",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Outlined.CalendarToday,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = monthLabel,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("monthly_calc_month_label"),
            )
          }
          IconButton(
            onClick = {
              if (selectedMonthId < uiState.currentMonthId) {
                selectedMonthId = shiftMonthId(selectedMonthId, 1)
              }
            },
            enabled = selectedMonthId < uiState.currentMonthId,
            modifier = Modifier
              .size(48.dp)
              .testTag("monthly_calc_next_month"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = if (isBn) "পরের মাস" else "Next month",
              tint = if (selectedMonthId < uiState.currentMonthId) {
                MaterialTheme.colorScheme.primary
              } else {
                messColors.secondaryText.copy(alpha = 0.35f)
              },
            )
          }
        }
      }
    }

    // 1. Mess-wide Automatic Monthly Calculation Card
    item {
      MessCard(
        modifier = Modifier.testTag("monthly_calc_summary_card"),
        contentPadding = PaddingValues(18.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = monthLabel,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(messColors.advanceGreenSoft)
              .padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Text(
              text = "${strings.minimumMealLabel}: ${localizedDigits(calc.minimumMeal.toString())}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = messColors.textAccentGreen,
              modifier = Modifier.testTag("monthly_calc_minimum_meal"),
            )
          }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.estimatedMealRateLabel,
              style = MaterialTheme.typography.bodySmall,
              color = messColors.secondaryText,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = formatMealRate(calc.mealRateExact),
              style = MaterialTheme.typography.headlineMedium,
              fontSize = 26.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("monthly_calc_meal_rate"),
            )
          }
          Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
            Text(
              text = strings.totalBazar,
              style = MaterialTheme.typography.bodySmall,
              color = messColors.secondaryText,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = formatTaka(calc.totalBazar),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = messColors.border, thickness = 1.dp)
        Spacer(modifier = Modifier.height(10.dp))
        if (isManager) {
          SummaryMetricLine(strings.totalActualMealsLabel, formatBengaliMealCount(calc.totalActualMeals))
          Spacer(modifier = Modifier.height(6.dp))
          SummaryMetricLine(strings.totalChargeableMealsLabel, formatBengaliMealCount(calc.totalChargeableMeals))
          Spacer(modifier = Modifier.height(6.dp))
        }
        SummaryMetricLine(strings.totalExtraExpensesLabel, formatTaka(calc.totalExtraExpenses))
        if (isManager) {
          Spacer(modifier = Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = {
                val text = MonthlyPdfExporter.buildSummaryText(
                  messName = messName,
                  monthId = selectedMonthId,
                  calculation = calc,
                  members = uiState.members,
                  depositsByMember = depositsByMember,
                  isBn = isBn,
                )
                MonthlyPdfExporter.shareTextSummary(
                  context = context,
                  subject = "$messName - $monthLabel",
                  text = text,
                  chooserTitle = if (isBn) "হিসাব শেয়ার করুন" else "Share summary",
                  onError = {
                    onShareError(if (isBn) "শেয়ার করা যায়নি।" else "Could not open share menu.")
                  },
                )
              },
              shape = flatCornerShape(8, 10),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("monthly_summary_share_text_btn"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = if (isBn) "শেয়ার" else "Share",
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (isBn) "শেয়ার" else "Share",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
              )
            }
            OutlinedButton(
              onClick = {
                MonthlyPdfExporter.exportAndSharePdf(
                  context = context,
                  messName = messName,
                  monthId = selectedMonthId,
                  calculation = calc,
                  members = uiState.members,
                  depositsByMember = depositsByMember,
                  isBn = isBn,
                  chooserTitle = if (isBn) "PDF রিপোর্ট শেয়ার করুন" else "Share PDF report",
                  onError = {
                    onShareError(if (isBn) "PDF তৈরি করা যায়নি।" else "Could not generate PDF.")
                  },
                )
              },
              shape = flatCornerShape(8, 10),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
              modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("monthly_summary_export_pdf_btn"),
            ) {
              Icon(
                imageVector = Icons.Outlined.PictureAsPdf,
                contentDescription = "PDF",
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "PDF",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // Daily Bazar Spending Trend Chart
    item {
      DailyBazarBarChartCard(
        title = if (isBn) "দৈনিক বাজার খরচের চিত্র" else "Daily Bazar Trend",
        points = dailyBazarPoints,
        emptyMessage = if (isBn) "এই মাসে বাজারের কোনো এন্ট্রি নেই।" else "No bazar entries in this month.",
        modifier = Modifier.testTag("monthly_daily_bazar_chart"),
      )
    }

    // 2. Extra Expenses Link Card
    item {
      MessCard(
        modifier = Modifier.testTag("hisab_extra_expenses_card"),
        contentPadding = PaddingValues(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Outlined.Receipt,
              contentDescription = strings.extraExpensesTitle,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = strings.extraExpensesTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "${localizedDigits(selectedMonthExtraCount.toString())} ${strings.bazarEntryCountSuffix} • ${formatTaka(calc.totalExtraExpenses)}",
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
            }
          }
          OutlinedButton(
            onClick = onOpenExtraExpenses,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("hisab_open_extra_expenses_btn"),
          ) {
            Text(
              text = strings.extraExpensesTitle,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    // 3. Current Member's Live Running Estimate Card (clearly labeled আনুমানিক)
    if (myRow != null) {
      item {
        MessCard(
          modifier = Modifier.testTag("hisab_member_estimate_card"),
          contentPadding = PaddingValues(16.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = strings.myAccountTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(messColors.advanceGreenSoft)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
              Text(
                text = if (isBn) "আনুমানিক" else "Estimated",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = messColors.textAccentGreen,
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          SummaryMetricLine(strings.myMeals, formatBengaliMealCount(myRow.actualMeals))
          Spacer(modifier = Modifier.height(6.dp))
          SummaryMetricLine(strings.estimatedMealRateLabel, formatMealRate(calc.mealRateExact))
          Spacer(modifier = Modifier.height(6.dp))
          SummaryMetricLine(
            "${strings.estimatedBillLabel} (${strings.mealBillLabel} ${formatTaka(myRow.mealBill)} + ${strings.extraShareCol} ${formatTaka(myRow.extraShare)})",
            formatTaka(myRow.totalBill),
            highlight = true,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = strings.estimateDisclaimerNote,
            style = MaterialTheme.typography.bodySmall,
            color = messColors.secondaryText,
          )
        }
      }
    }

    // 4. Per-Member Automatic Calculation Table / Cards (manager sees all; member sees own only)
    item {
      Spacer(modifier = Modifier.height(4.dp))
      SectionTitle(title = if (isManager) strings.memberTableTitle else strings.myAccountTitle)
    }

    if (visibleMembers.isEmpty()) {
      item {
        MessCard(contentPadding = PaddingValues(20.dp)) {
          Text(
            text = strings.noOtherMembersToTransferMsg,
            style = MaterialTheme.typography.bodyMedium,
            color = messColors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    } else {
      itemsIndexed(visibleMembers, key = { _, m -> m.id }) { _, member ->
        val row = calc.rowFor(member.id)
        val photoUrl = uiState.memberPhotoUrls[member.id]?.takeIf { it.isNotBlank() }
          ?: member.resolvedPhoto()
        val displayName = if (isBn) member.nameBn else member.nameEn

        MessCard(
          modifier = Modifier.testTag("monthly_member_meal_card_${member.id}"),
          contentPadding = PaddingValues(14.dp),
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
                photoUrl = photoUrl,
                photoData = member.photoData,
                size = 38.dp,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = displayName,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (row?.minimumMealApplied == true) {
                  Text(
                    text = if (isBn) {
                      "${strings.minimumMealLabel} (${localizedDigits(calc.minimumMeal.toString())}) প্রযোজ্য"
                    } else {
                      "${strings.minimumMealLabel} (${localizedDigits(calc.minimumMeal.toString())}) applied"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = messColors.warningAmber,
                  )
                }
              }
            }
            if (row != null) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(messColors.advanceGreenSoft)
                  .padding(horizontal = 10.dp, vertical = 5.dp),
              ) {
                Text(
                  text = "${strings.totalBillCol}: ${formatTaka(row.totalBill)}",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          if (row != null) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = messColors.border, thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              MemberStatPair(
                label = if (isManager) strings.actualMealsCol else strings.myMeals,
                value = formatBengaliMealCount(row.actualMeals),
                modifier = Modifier.weight(1f),
              )
              MemberStatPair(
                label = strings.chargeableMealsCol,
                value = formatBengaliMealCount(row.chargeableMeals),
                modifier = Modifier.weight(1f),
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              MemberStatPair(
                label = strings.mealBillLabel,
                value = if (calc.totalChargeableMeals > 0.0) formatTaka(row.mealBill) else if (isBn) "৳০" else "৳0",
                modifier = Modifier.weight(1f),
              )
              MemberStatPair(
                label = strings.extraShareCol,
                value = formatTaka(row.extraShare),
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SummaryMetricLine(
  label: String,
  value: String,
  highlight: Boolean = false,
) {
  val messColors = LocalMessColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = if (highlight) MaterialTheme.colorScheme.onSurface else messColors.secondaryText,
      fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
      modifier = Modifier.weight(1f),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = value,
      style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Bold,
      color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun MemberStatPair(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  Column(modifier = modifier) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = messColors.secondaryText,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
