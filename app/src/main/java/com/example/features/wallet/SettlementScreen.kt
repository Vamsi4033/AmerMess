package com.example.features.wallet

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.DepositLedgerCalculator
import com.example.model.SettlementCalculator
import com.example.model.SettlementEntry
import com.example.model.SettlementMemberDraft
import com.example.model.SettlementStatuses
import com.example.model.UserRole
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.MessPrimaryButton
import com.example.ui.components.MessTextField
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliDayMonth
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.formatBengaliMealCount
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatIsoDateFromMillis
import com.example.ui.strings.formatMealCount
import com.example.ui.strings.formatSignedTaka
import com.example.ui.strings.formatTaka
import com.example.ui.strings.parseLocalizedInt
import com.example.ui.strings.localizedDigits
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettlementScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onSubmitSettlement: (
    handoverDate: String,
    billInputs: Map<String, String>,
    mealInputs: Map<String, String>,
  ) -> Unit,
  onCompleteMemberSettlement: (SettlementEntry) -> Unit,
  onSendDueReminder: (SettlementEntry) -> Unit = {},
  onViewStatement: (SettlementEntry) -> Unit,
  onResetMonth: () -> Unit = {},
  onViewSavedReport: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn
  val monthBn = formatBengaliMonthYear(uiState.currentMonthId)
  val monthSettlements = uiState.currentMonthSettlements

  val billInputs = remember(uiState.activeMessId, uiState.currentMonthId) {
    mutableStateMapOf<String, String>()
  }
  val mealInputs = remember(uiState.activeMessId, uiState.currentMonthId) {
    mutableStateMapOf<String, String>()
  }
  val manuallyEditedBills = remember(uiState.activeMessId, uiState.currentMonthId) {
    mutableStateMapOf<String, Boolean>()
  }
  val manuallyEditedMeals = remember(uiState.activeMessId, uiState.currentMonthId) {
    mutableStateMapOf<String, Boolean>()
  }

  val monthlyCalculation = uiState.monthlyCalculation
  LaunchedEffect(monthlyCalculation, uiState.members) {
    val activeIds = uiState.members.map { it.id }.toSet()
    billInputs.keys.toList().filter { it !in activeIds }.forEach { billInputs.remove(it) }
    mealInputs.keys.toList().filter { it !in activeIds }.forEach { mealInputs.remove(it) }
    monthlyCalculation.memberRows.forEach { row ->
      if (manuallyEditedBills[row.memberId] != true) {
        billInputs[row.memberId] = row.totalBill.toString()
      }
      if (manuallyEditedMeals[row.memberId] != true) {
        mealInputs[row.memberId] = formatMealCount(row.actualMeals)
      }
    }
  }

  var handoverDateIso by remember {
    mutableStateOf(formatIsoDateFromMillis(System.currentTimeMillis()))
  }
  var showDatePicker by remember { mutableStateOf(false) }
  var showConfirmSettlementDialog by remember { mutableStateOf(false) }
  var showConfirmResetDialog by remember { mutableStateOf(false) }
  var settlementToComplete by remember { mutableStateOf<SettlementEntry?>(null) }
  var lastDiagnosticError by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(uiState.messActionError) {
    val err = uiState.messActionError
    if (!err.isNullOrBlank()) {
      lastDiagnosticError = err
    }
  }
  LaunchedEffect(uiState.isSubmittingSettlement) {
    if (uiState.isSubmittingSettlement) {
      lastDiagnosticError = null
    }
  }

  val membersById = remember(uiState.members) {
    uiState.members.associateBy { it.id }
  }

  val allBillsEntered = uiState.members.isNotEmpty() && uiState.members.all { member ->
    val raw = if (billInputs.containsKey(member.id)) {
      billInputs[member.id].orEmpty()
    } else {
      monthlyCalculation.rowFor(member.id)?.totalBill?.toString().orEmpty()
    }
    val parsed = parseLocalizedInt(raw)
    parsed != null && parsed >= 0
  }

  val draftList = remember(
    uiState.members,
    uiState.deposits,
    monthlyCalculation,
    billInputs.toMap(),
    mealInputs.toMap(),
  ) {
    uiState.members.map { member ->
      val (cycleDep, cycleDed) = DepositLedgerCalculator.memberCurrentCycleDepositsAndDeductions(
        userId = member.id,
        entries = uiState.deposits,
      )
      val currentBal = DepositLedgerCalculator.memberWalletBalance(member.id, uiState.deposits)
      val autoRow = monthlyCalculation.rowFor(member.id)
      val billRaw = if (billInputs.containsKey(member.id)) {
        billInputs[member.id].orEmpty()
      } else {
        autoRow?.totalBill?.toString().orEmpty()
      }
      val mealRaw = if (mealInputs.containsKey(member.id)) {
        mealInputs[member.id].orEmpty()
      } else {
        autoRow?.let { formatMealCount(it.actualMeals) }.orEmpty()
      }
      val bill = parseLocalizedInt(billRaw) ?: 0
      SettlementMemberDraft(
        userId = member.id,
        memberName = member.nameBn.ifBlank { member.nameEn },
        totalDeposits = cycleDep,
        deductionsTotal = cycleDed,
        balanceBefore = currentBal,
        billAmount = bill,
        totalMeals = mealRaw.trim(),
      )
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("settlement_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.settlementScreenTitle,
      subtitle = "$messName • $monthBn",
      onBackClick = onBackClick,
    )

    if (monthSettlements.isEmpty()) {
      // SETTLEMENT FORM MODE
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(uiState.members, key = { it.id }) { member ->
          val currentBalance = remember(uiState.deposits, member.id) {
            DepositLedgerCalculator.memberWalletBalance(member.id, uiState.deposits)
          }
          val autoRow = monthlyCalculation.rowFor(member.id)
          val billRaw = if (billInputs.containsKey(member.id)) {
            billInputs[member.id].orEmpty()
          } else {
            autoRow?.totalBill?.toString().orEmpty()
          }
          val mealRaw = if (mealInputs.containsKey(member.id)) {
            mealInputs[member.id].orEmpty()
          } else {
            autoRow?.let { formatMealCount(it.actualMeals) }.orEmpty()
          }
          val parsedBill = parseLocalizedInt(billRaw)
          val memberName = if (isBn) member.nameBn else member.nameEn
          val photoUrl = uiState.memberPhotoUrls[member.id]?.takeIf { it.isNotBlank() }
            ?: member.resolvedPhoto()

          MessCard(
            modifier = Modifier.testTag("settlement_form_member_${member.id}"),
            contentPadding = PaddingValues(16.dp),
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
                  size = 42.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = memberName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = "${strings.currentBalanceLabel}: ${formatSignedTaka(currentBalance)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (currentBalance < 0) messColors.dueRed else MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))
            MessTextField(
              value = billRaw,
              onValueChange = { input ->
                manuallyEditedBills[member.id] = true
                billInputs[member.id] = input.filter { it.isDigit() }
              },
              label = strings.billAmountLabel,
              placeholder = "0",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              enabled = !uiState.isSubmittingSettlement,
              testTag = "settlement_bill_input_${member.id}",
            )
            if (autoRow != null) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "${strings.autoCalculatedHint} (${strings.mealBillLabel}: ${formatTaka(autoRow.mealBill)} + ${strings.extraShareCol}: ${formatTaka(autoRow.extraShare)})",
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
              if (autoRow.minimumMealApplied) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = if (isBn) {
                    "${strings.minimumMealLabel} (${localizedDigits(monthlyCalculation.minimumMeal.toString())}) প্রযোজ্য • ${strings.chargeableMealsCol}: ${formatBengaliMealCount(autoRow.chargeableMeals)}"
                  } else {
                    "${strings.minimumMealLabel} (${localizedDigits(monthlyCalculation.minimumMeal.toString())}) applied • ${strings.chargeableMealsCol}: ${formatBengaliMealCount(autoRow.chargeableMeals)}"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = messColors.warningAmber,
                  modifier = Modifier.testTag("settlement_min_meal_applied_${member.id}"),
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            MessTextField(
              value = mealRaw,
              onValueChange = { input ->
                manuallyEditedMeals[member.id] = true
                val filtered = input.filter { it.isDigit() || it == '.' }
                mealInputs[member.id] = filtered
              },
              label = strings.totalMealsOptionalLabel,
              placeholder = "35",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              enabled = !uiState.isSubmittingSettlement,
              testTag = "settlement_meal_input_${member.id}",
            )

            if (parsedBill != null) {
              val resultVal = currentBalance - parsedBill
              Spacer(modifier = Modifier.height(12.dp))
              HorizontalDivider(color = messColors.border, thickness = 1.dp)
              Spacer(modifier = Modifier.height(10.dp))

              val (resultLabel, resultColor, resultBg) = when {
                resultVal > 0 -> Triple(
                  "${formatSignedTaka(resultVal)} — ${strings.willReceiveLabel}",
                  MaterialTheme.colorScheme.primary,
                  messColors.advanceGreenSoft,
                )
                resultVal < 0 -> Triple(
                  "−${formatTaka(resultVal)} — ${strings.willPayLabel}",
                  messColors.dueRed,
                  messColors.dueRedSoft,
                )
                else -> Triple(
                  strings.settledEvenLabel,
                  messColors.textAccentGreen,
                  messColors.advanceGreenSoft,
                )
              }

              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(resultBg)
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = strings.settlementResultLabel,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                )
                Text(
                  text = resultLabel,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = resultColor,
                  modifier = Modifier.testTag("settlement_live_result_${member.id}"),
                )
              }
            }
          }
        }

        // Handover Date Picker Card
        item {
          MessCard(contentPadding = PaddingValues(16.dp)) {
            Text(
              text = strings.handoverDateLabel,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Outlined.CalendarToday,
                  contentDescription = strings.handoverDateLabel,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = formatBengaliHandoverDate(handoverDateIso),
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.testTag("settlement_handover_date_value"),
                )
              }
              OutlinedButton(
                onClick = { showDatePicker = true },
                enabled = !uiState.isSubmittingSettlement,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("settlement_pick_date_button"),
              ) {
                Text(
                  text = strings.selectHandoverDateBtn,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        val activeError = lastDiagnosticError
        if (!activeError.isNullOrBlank()) {
          item {
            Surface(
              color = messColors.dueRedSoft,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, messColors.dueRed),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("settlement_diagnostic_error_card"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = activeError,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium,
                  color = messColors.dueRed,
                  modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp, end = 4.dp),
                )
                IconButton(
                  onClick = { lastDiagnosticError = null },
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = strings.closeBtn,
                    tint = messColors.dueRed,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }

        item {
          Spacer(modifier = Modifier.height(4.dp))
          MessPrimaryButton(
            text = strings.confirmSettlementBtn,
            enabled = allBillsEntered,
            isLoading = uiState.isSubmittingSettlement,
            onClick = { showConfirmSettlementDialog = true },
            testTag = "confirm_settlement_button",
          )
        }
      }
    } else {
      // SETTLEMENT STATUS & CASH ZEROING MODE
      val settledCount = monthSettlements.count { it.status == SettlementStatuses.COMPLETED }
      val totalCount = monthSettlements.size
      val handoverDate = monthSettlements.firstOrNull()?.handoverDate.orEmpty()

      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          MessCard(contentPadding = PaddingValues(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(
                  text = monthBn,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (handoverDate.isNotBlank()) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "${strings.handoverDateLabel}: ${formatBengaliHandoverDate(handoverDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = messColors.secondaryText,
                  )
                }
              }
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(messColors.advanceGreenSoft)
                  .padding(horizontal = 12.dp, vertical = 6.dp),
              ) {
                Text(
                  text = "${strings.settlementProgressLabel}: ${localizedDigits(settledCount.toString())}/${localizedDigits(totalCount.toString())} ${strings.settlementCompletedBadge.substringAfter(" ").ifBlank { if (isBn) "সম্পন্ন" else "completed" }}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = messColors.textAccentGreen,
                  modifier = Modifier.testTag("settlement_progress_badge"),
                )
              }
            }
          }
        }

        items(monthSettlements, key = { it.id }) { settlement ->
          val member = membersById[settlement.userId]
          val memberName = member?.let { if (isBn) it.nameBn else it.nameEn }
            ?.takeIf { it.isNotBlank() } ?: if (isBn) "সদস্য" else "Member"
          val photoUrl = uiState.memberPhotoUrls[settlement.userId]?.takeIf { it.isNotBlank() }
            ?: member?.resolvedPhoto().orEmpty()
          val isCompleted = settlement.status == SettlementStatuses.COMPLETED
          val isCompleting = uiState.completingSettlementId == settlement.id
          val resolved = remember(settlement, uiState.deposits) {
            DepositLedgerCalculator.resolveEffectiveSettlement(settlement, uiState.deposits)
          }
          val effectiveResult = resolved.result
          val effectiveTotalDeposits = resolved.totalDeposits
          val isDue = effectiveResult < 0

          val resultText = when {
            effectiveResult > 0 -> "${formatSignedTaka(effectiveResult)} — ${strings.willReceiveLabel}"
            effectiveResult < 0 -> "−${formatTaka(effectiveResult)} — ${strings.willPayLabel}"
            else -> strings.settledEvenLabel
          }

          MessCard(
            modifier = Modifier.testTag("settlement_status_card_${settlement.id}"),
            contentPadding = PaddingValues(16.dp),
            onClick = { onViewStatement(settlement) },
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
                  initials = member?.initials ?: if (isBn) "স" else "M",
                  photoUrl = photoUrl,
                  photoData = member?.photoData.orEmpty(),
                  size = 40.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = memberName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${strings.totalDeposit}: ${formatTaka(effectiveTotalDeposits)} • ${strings.totalBillSummaryLabel}: ${formatTaka(settlement.billAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = messColors.secondaryText,
                  )
                  if (settlement.totalMeals.isNotBlank()) {
                    Text(
                      text = "${strings.myMeals}: ${localizedDigits(settlement.totalMeals)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = messColors.secondaryText,
                    )
                  }
                }
              }

              if (isCompleted) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(messColors.advanceGreenSoft)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = strings.settlementCompletedBadge,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = strings.settlementCompletedBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = messColors.textAccentGreen,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (isDue) messColors.dueRedSoft else messColors.advanceGreenSoft)
                .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = strings.settlementResultLabel,
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
              Text(
                text = if (isCompleted) "$resultText (৳0)" else resultText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isDue) messColors.dueRed else MaterialTheme.colorScheme.primary,
              )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = { onViewStatement(settlement) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .testTag("settlement_view_statement_btn_${settlement.id}"),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Receipt,
                  contentDescription = strings.viewStatementBtn,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = strings.viewStatementBtn,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                )
              }

              if (!isCompleted) {
                Button(
                  onClick = { settlementToComplete = settlement },
                  enabled = !isCompleting && uiState.completingSettlementId == null,
                  shape = flatCornerShape(8, 10),
                  elevation = flatButtonElevation(),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("complete_settlement_btn_${settlement.id}"),
                ) {
                  if (isCompleting) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(18.dp),
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.onPrimary,
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Outlined.CheckCircle,
                      contentDescription = strings.markSettledCompletedBtn,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = strings.markSettledCompletedBtn,
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }
              }

              if (isManager && isDue && !isCompleted) {
                val isSendingReminder = uiState.sendingReminderSettlementId == settlement.id
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  OutlinedButton(
                    onClick = { onSendDueReminder(settlement) },
                    enabled = !isSendingReminder && uiState.sendingReminderSettlementId == null,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.dueRed),
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(min = 48.dp)
                      .testTag("send_due_reminder_btn_${settlement.id}"),
                  ) {
                    if (isSendingReminder) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = messColors.dueRed,
                      )
                    } else {
                      Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = strings.sendDueReminderBtn,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = strings.sendDueReminderBtn,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }

                  val lastReminderText = formatBengaliDayMonth(settlement.lastReminderAtMillis)
                  if (lastReminderText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = "${strings.lastReminderPrefix}: $lastReminderText",
                      style = MaterialTheme.typography.bodySmall,
                      color = messColors.secondaryText,
                      modifier = Modifier.testTag("settlement_last_reminder_${settlement.id}"),
                    )
                  }
                }
              }
            }
          }
        }

        if (isManager) {
          item {
            Spacer(modifier = Modifier.height(6.dp))
            if (uiState.isCurrentMonthClosed) {
              val savedReportId = uiState.currentMonthReport?.id
                ?: "${uiState.activeMessId}_${uiState.currentMonthId}"
              MessCard(
                modifier = Modifier.testTag("settlement_month_closed_card"),
                contentPadding = PaddingValues(16.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = strings.monthClosedBannerTitle,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = strings.monthClosedBannerTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = strings.monthClosedBannerDesc,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                  onClick = { onViewSavedReport(savedReportId) },
                  shape = RoundedCornerShape(10.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("view_saved_report_button"),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Assessment,
                    contentDescription = strings.viewSavedReportBtn,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = strings.viewSavedReportBtn,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
              Spacer(modifier = Modifier.height(10.dp))
            }

            Button(
              onClick = { showConfirmResetDialog = true },
              enabled = uiState.canResetCurrentMonth,
              shape = flatCornerShape(8, 12),
              elevation = flatButtonElevation(),
              colors = ButtonDefaults.buttonColors(
                containerColor = messColors.dueRed,
                contentColor = MaterialTheme.colorScheme.onError,
                disabledContainerColor = messColors.dueRed.copy(alpha = 0.25f),
                disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
              ),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("reset_month_button"),
            ) {
              if (uiState.isResettingMonth) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onError,
                )
              } else {
                Icon(
                  imageVector = Icons.Outlined.RestartAlt,
                  contentDescription = strings.resetAllAccountsBtn,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = strings.resetAllAccountsBtn,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
              }
            }

            if (!uiState.isCurrentMonthClosed && !uiState.areAllActiveMembersSettledForCurrentMonth) {
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = strings.resetRequiresAllCompletedHint,
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
                modifier = Modifier.testTag("reset_month_disabled_hint"),
              )
            }
          }
        }
      }
    }
  }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            val selectedMillis = datePickerState.selectedDateMillis
            if (selectedMillis != null) {
              val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
              }
              handoverDateIso = fmt.format(Date(selectedMillis))
            }
            showDatePicker = false
          },
        ) {
          Text(strings.okBtn, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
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

  if (showConfirmSettlementDialog) {
    val totalBills = SettlementCalculator.totalBill(draftList)
    val totalReceivable = SettlementCalculator.totalReceivable(draftList)
    val totalPayable = SettlementCalculator.totalPayable(draftList)

    AlertDialog(
      onDismissRequest = { if (!uiState.isSubmittingSettlement) showConfirmSettlementDialog = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = {
        Text(
          text = strings.settlementConfirmDialogTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SettlementSummaryRow(strings.totalBillSummaryLabel, formatTaka(totalBills), MaterialTheme.colorScheme.onSurface)
          HorizontalDivider(color = messColors.border)
          SettlementSummaryRow(strings.totalReceivableSummaryLabel, "+${formatTaka(totalReceivable)}", MaterialTheme.colorScheme.primary)
          HorizontalDivider(color = messColors.border)
          SettlementSummaryRow(strings.totalPayableSummaryLabel, "−${formatTaka(totalPayable)}", messColors.dueRed)
          HorizontalDivider(color = messColors.border)
          SettlementSummaryRow(strings.handoverDateLabel, formatBengaliHandoverDate(handoverDateIso), MaterialTheme.colorScheme.onSurface)
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            showConfirmSettlementDialog = false
            onSubmitSettlement(handoverDateIso, billInputs.toMap(), mealInputs.toMap())
          },
          enabled = !uiState.isSubmittingSettlement,
          modifier = Modifier.testTag("dialog_confirm_settlement_button"),
        ) {
          Text(strings.confirmBtn, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showConfirmSettlementDialog = false },
          enabled = !uiState.isSubmittingSettlement,
        ) {
          Text(strings.cancelBtn, color = messColors.secondaryText)
        }
      },
    )
  }

  val targetComplete = settlementToComplete
  if (targetComplete != null) {
    AlertDialog(
      onDismissRequest = { settlementToComplete = null },
      containerColor = MaterialTheme.colorScheme.surface,
      title = {
        Text(
          text = strings.markSettledConfirmTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = strings.markSettledConfirmMsg,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            val s = targetComplete
            settlementToComplete = null
            onCompleteMemberSettlement(s)
          },
          modifier = Modifier.testTag("dialog_confirm_complete_settlement_button"),
        ) {
          Text(strings.confirmBtn, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { settlementToComplete = null }) {
          Text(strings.cancelBtn, color = messColors.secondaryText)
        }
      },
    )
  }

  if (showConfirmResetDialog) {
    AlertDialog(
      onDismissRequest = { if (!uiState.isResettingMonth) showConfirmResetDialog = false },
      containerColor = MaterialTheme.colorScheme.surface,
      title = {
        Text(
          text = strings.resetMonthConfirmTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = strings.resetMonthConfirmMsg,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showConfirmResetDialog = false
            onResetMonth()
          },
          enabled = !uiState.isResettingMonth,
          modifier = Modifier.testTag("dialog_confirm_reset_month_button"),
        ) {
          Text(
            text = strings.confirmBtn,
            color = messColors.dueRed,
            fontWeight = FontWeight.Bold,
          )
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showConfirmResetDialog = false },
          enabled = !uiState.isResettingMonth,
        ) {
          Text(strings.cancelBtn, color = messColors.secondaryText)
        }
      },
    )
  }
}

@Composable
private fun SettlementSummaryRow(
  label: String,
  value: String,
  valueColor: androidx.compose.ui.graphics.Color,
) {
  val messColors = LocalMessColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = messColors.secondaryText,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = valueColor,
    )
  }
}
