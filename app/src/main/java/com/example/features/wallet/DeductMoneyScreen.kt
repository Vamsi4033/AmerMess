package com.example.features.wallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.MessTextField
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.formatSignedTaka
import com.example.ui.strings.isFutureIsoDate
import com.example.ui.strings.isoDateToUtcMillis
import com.example.ui.strings.utcMillisToIsoDate
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeductMoneyScreen(
  memberId: String,
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onConfirmDeduct: (amountText: String, reason: String, dateIso: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val member = remember(uiState.members, memberId) {
    uiState.members.firstOrNull { it.id == memberId }
  }
  val memberName = member?.let { if (isBn) it.nameBn else it.nameEn }.orEmpty()
    .ifBlank { if (isBn) "সদস্য" else "Member" }
  val walletBalance = member?.let { uiState.effectiveMemberBalance(it) } ?: 0
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn
  val todayDateIso = uiState.todayDateIso
  val isSettled = memberId.isNotBlank() && uiState.isMemberSettledForMonth(memberId)

  var amountText by rememberSaveable { mutableStateOf("") }
  var reasonText by rememberSaveable { mutableStateOf("") }
  var selectedDateIso by rememberSaveable(todayDateIso) { mutableStateOf(todayDateIso) }
  var showDatePicker by rememberSaveable { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("deduct_money_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.deductMoneyTitle,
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
      if (uiState.isCurrentMonthClosed || isSettled) {
        Surface(
          color = messColors.dueRedSoft,
          shape = flatCornerShape(10, 12),
          border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.25f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.Lock,
              contentDescription = null,
              tint = messColors.dueRed,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isSettled) strings.memberAlreadySettledError else strings.monthClosedBannerDesc,
              style = MaterialTheme.typography.bodySmall,
              color = messColors.dueRed,
            )
          }
        }
      }

      if (member != null) {
        MessCard(contentPadding = PaddingValues(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            MemberAvatar(
              initials = member.initials,
              photoUrl = uiState.memberPhotoUrls[member.id]?.takeIf { it.isNotBlank() }
                ?: member.resolvedPhoto(),
              photoData = member.photoData,
              size = 44.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = memberName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "${strings.currentBalanceLabel}: ${formatSignedTaka(walletBalance)}",
                style = MaterialTheme.typography.bodySmall,
                color = if (walletBalance < 0) messColors.dueRed else messColors.textAccentGreen,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }

      MessCard(contentPadding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          MessTextField(
            value = amountText,
            onValueChange = { input ->
              amountText = input.filter { it.isDigit() }
              validationError = null
            },
            label = strings.depositAmountLabel,
            placeholder = "500",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            enabled = !uiState.isSubmittingMoneyAction,
            testTag = "deduct_amount_input",
          )

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = strings.bazarDateLabel,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            val dateDisplayText = buildString {
              append(formatBengaliHandoverDate(selectedDateIso))
              if (selectedDateIso == todayDateIso) {
                append(" (${strings.todayTag})")
              }
            }
            OutlinedButton(
              onClick = { showDatePicker = true },
              enabled = !uiState.isSubmittingMoneyAction,
              shape = flatCornerShape(8, 12),
              border = BorderStroke(1.dp, messColors.border),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("deduct_date_picker_btn"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = strings.bazarDateLabel,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = dateDisplayText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Text(
                  text = strings.selectHandoverDateBtn,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          MessTextField(
            value = reasonText,
            onValueChange = { reasonText = it },
            label = strings.deductReasonLabel,
            placeholder = if (isBn) "যেমন: রুম ভাড়া বা বাজার সমন্বয়" else "e.g. Room rent or adjustment",
            enabled = !uiState.isSubmittingMoneyAction,
            testTag = "deduct_reason_input",
          )

          if (validationError != null) {
            Text(
              text = validationError!!,
              style = MaterialTheme.typography.bodySmall,
              color = messColors.dueRed,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.testTag("deduct_dialog_error"),
            )
          }
        }
      }

      Button(
        onClick = {
          if (isFutureIsoDate(selectedDateIso, todayDateIso)) {
            validationError = strings.futureDateNotAllowedError
            return@Button
          }
          val parsed = amountText.trim().toIntOrNull()
          if (parsed == null || parsed <= 0) {
            validationError = strings.invalidAmountError
          } else {
            onConfirmDeduct(amountText, reasonText, selectedDateIso)
          }
        },
        enabled = !uiState.isSubmittingMoneyAction && !uiState.isCurrentMonthClosed && !isSettled,
        shape = flatCornerShape(8, 12),
        elevation = flatButtonElevation(),
        colors = ButtonDefaults.buttonColors(
          containerColor = messColors.dueRed,
          contentColor = MaterialTheme.colorScheme.onError,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 50.dp)
          .testTag("confirm_deduct_button"),
      ) {
        if (uiState.isSubmittingMoneyAction) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onError,
          )
        } else {
          Icon(
            imageVector = Icons.Outlined.MoneyOff,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = strings.confirmBtn,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }

  if (showDatePicker) {
    val todayYear = todayDateIso.take(4).toIntOrNull() ?: 2026
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = isoDateToUtcMillis(selectedDateIso) ?: System.currentTimeMillis(),
      selectableDates = object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long): Boolean =
          utcMillisToIsoDate(utcTimeMillis) <= todayDateIso

        override fun isSelectableYear(year: Int): Boolean =
          year <= todayYear
      },
    )
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            val pickedMillis = datePickerState.selectedDateMillis
            if (pickedMillis != null) {
              val chosenIso = utcMillisToIsoDate(pickedMillis)
              if (isFutureIsoDate(chosenIso, todayDateIso)) {
                validationError = strings.futureDateNotAllowedError
              } else {
                selectedDateIso = chosenIso
                validationError = null
              }
            }
            showDatePicker = false
          },
          modifier = Modifier.testTag("deduct_date_picker_ok"),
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
}
