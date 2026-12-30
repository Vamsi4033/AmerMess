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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.DepositEntry
import com.example.model.DepositMethods
import com.example.model.DepositTypes
import com.example.model.RecordDepositResult
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.MessPrimaryButton
import com.example.ui.components.MessTextField
import com.example.ui.strings.AppStrings
import com.example.ui.strings.depositMethodLabelBn
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.formatSignedTaka
import com.example.ui.strings.formatTaka
import com.example.ui.strings.isFutureIsoDate
import com.example.ui.strings.isoDateToUtcMillis
import com.example.ui.strings.utcMillisToIsoDate
import com.example.ui.theme.LocalMessColors
import com.example.viewmodel.MessUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordDepositScreen(
  uiState: MessUiState,
  preselectedMemberId: String?,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onSubmitDeposit: (memberId: String, amountText: String, method: String, note: String, dateIso: String) -> Unit,
  onViewReceipt: (DepositEntry) -> Unit,
  onClearResult: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn

  var selectedMemberId by remember(preselectedMemberId, uiState.members) {
    mutableStateOf(
      preselectedMemberId?.takeIf { it.isNotBlank() }
        ?: uiState.members.firstOrNull()?.id.orEmpty(),
    )
  }
  var amountText by remember { mutableStateOf("") }
  var selectedMethod by remember { mutableStateOf(DepositMethods.CASH) }
  var noteText by remember { mutableStateOf("") }
  var selectedDateIso by rememberSaveable { mutableStateOf(uiState.todayDateIso) }
  var showDatePicker by rememberSaveable { mutableStateOf(false) }
  var localError by remember { mutableStateOf<String?>(null) }

  DisposableEffect(Unit) {
    onDispose { onClearResult() }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("record_deposit_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.recordDepositTitle,
      subtitle = messName,
      onBackClick = {
        onClearResult()
        onBackClick()
      },
    )

    val result = uiState.lastDepositResult
    if (result != null) {
      DepositSuccessContent(
        result = result,
        uiState = uiState,
        strings = strings,
        onViewReceipt = {
          val matched = uiState.deposits.firstOrNull { it.id == result.depositId }
            ?: DepositEntry(
              id = result.depositId,
              messId = uiState.activeMessId,
              userId = result.memberId,
              amount = result.amount,
              method = result.method,
              type = DepositTypes.DEPOSIT,
              receiptNo = result.receiptNo,
              date = result.date,
              createdAtMillis = System.currentTimeMillis(),
            )
          onViewReceipt(matched)
        },
        onDone = {
          onClearResult()
          onBackClick()
        },
      )
    } else {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        val isSelectedMemberSettled = selectedMemberId.isNotBlank() &&
          uiState.isMemberSettledForMonth(selectedMemberId)

        if (uiState.isCurrentMonthClosed) {
          Surface(
            color = messColors.dueRedSoft,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.25f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("deposit_month_closed_banner"),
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
        } else if (isSelectedMemberSettled) {
          Surface(
            color = messColors.dueRedSoft,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.25f)),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("deposit_member_settled_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = strings.memberAlreadySettledError,
                tint = messColors.dueRed,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = strings.memberAlreadySettledError,
                style = MaterialTheme.typography.bodySmall,
                color = messColors.dueRed,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        // Member selection
        MessCard(contentPadding = PaddingValues(16.dp)) {
          Text(
            text = strings.selectMemberLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(10.dp))

          val lockedMember = preselectedMemberId?.let { id ->
            uiState.members.firstOrNull { it.id == id }
          }
          if (lockedMember != null) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(messColors.advanceGreenSoft)
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              MemberAvatar(
                initials = lockedMember.initials,
                photoUrl = lockedMember.photoUrl,
                photoData = lockedMember.photoData,
                size = 42.dp,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (isBn) lockedMember.nameBn else lockedMember.nameEn,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (lockedMember.phone.isNotBlank()) {
                  Text(
                    text = lockedMember.phone,
                    style = MaterialTheme.typography.bodySmall,
                    color = messColors.secondaryText,
                  )
                }
              }
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              uiState.members.forEach { member ->
                val isSelected = member.id == selectedMemberId
                Surface(
                  onClick = {
                    selectedMemberId = member.id
                    localError = null
                  },
                  shape = RoundedCornerShape(12.dp),
                  color = if (isSelected) messColors.advanceGreenSoft else MaterialTheme.colorScheme.background,
                  border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else messColors.border,
                  ),
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("select_member_${member.id}"),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    MemberAvatar(
                      initials = member.initials,
                      photoUrl = member.photoUrl,
                      photoData = member.photoData,
                      size = 36.dp,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                      text = if (isBn) member.nameBn else member.nameEn,
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                      color = if (isSelected) messColors.textAccentGreen else MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                  }
                }
              }
            }
          }
        }

        // Amount Input
        MessCard(contentPadding = PaddingValues(16.dp)) {
          Text(
            text = strings.depositAmountLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = amountText,
            onValueChange = { input ->
              amountText = input.filter { it.isDigit() }
              localError = null
            },
            placeholder = {
              Text(
                text = "1500",
                style = MaterialTheme.typography.headlineSmall,
                color = messColors.secondaryText.copy(alpha = 0.5f),
              )
            },
            leadingIcon = {
              Text(
                text = "৳",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            },
            textStyle = MaterialTheme.typography.headlineSmall.copy(
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            ),
            singleLine = true,
            enabled = !uiState.isSubmittingMoneyAction,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = messColors.border,
              focusedContainerColor = MaterialTheme.colorScheme.background,
              unfocusedContainerColor = MaterialTheme.colorScheme.background,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("deposit_amount_input"),
          )
        }

        // Payment Method
        MessCard(contentPadding = PaddingValues(16.dp)) {
          Text(
            text = strings.depositMethodLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MethodChoiceChip(
                label = strings.methodCashLabel,
                selected = selectedMethod == DepositMethods.CASH,
                onClick = { selectedMethod = DepositMethods.CASH },
                modifier = Modifier.weight(1f),
                testTag = "method_chip_cash",
              )
              MethodChoiceChip(
                label = strings.methodBkashLabel,
                selected = selectedMethod == DepositMethods.BKASH,
                onClick = { selectedMethod = DepositMethods.BKASH },
                modifier = Modifier.weight(1f),
                testTag = "method_chip_bkash",
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MethodChoiceChip(
                label = strings.methodNagadLabel,
                selected = selectedMethod == DepositMethods.NAGAD,
                onClick = { selectedMethod = DepositMethods.NAGAD },
                modifier = Modifier.weight(1f),
                testTag = "method_chip_nagad",
              )
              MethodChoiceChip(
                label = strings.methodBankLabel,
                selected = selectedMethod == DepositMethods.BANK,
                onClick = { selectedMethod = DepositMethods.BANK },
                modifier = Modifier.weight(1f),
                testTag = "method_chip_bank",
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = strings.bazarDateLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(8.dp))
          val dateDisplayText = buildString {
            append(formatBengaliHandoverDate(selectedDateIso))
            if (selectedDateIso == uiState.todayDateIso) {
              append(" (${strings.todayTag})")
            }
          }
          OutlinedButton(
            onClick = { showDatePicker = true },
            enabled = !uiState.isSubmittingMoneyAction,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, messColors.border),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = MaterialTheme.colorScheme.background,
              contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 50.dp)
              .testTag("deposit_date_picker_btn"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Start,
            ) {
              Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = strings.bazarDateLabel,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = dateDisplayText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          MessTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = strings.optionalNoteLabel,
            enabled = !uiState.isSubmittingMoneyAction,
            testTag = "deposit_note_input",
          )
        }

        val errorToShow = localError ?: uiState.messActionError
        if (!errorToShow.isNullOrBlank()) {
          Surface(
            color = messColors.dueRedSoft,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("deposit_form_error"),
          ) {
            Text(
              text = errorToShow,
              style = MaterialTheme.typography.bodyMedium,
              color = messColors.dueRed,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        MessPrimaryButton(
          text = strings.confirmBtn,
          enabled = !uiState.isCurrentMonthClosed && !isSelectedMemberSettled,
          isLoading = uiState.isSubmittingMoneyAction,
          onClick = {
            if (selectedMemberId.isBlank()) {
              localError = strings.selectMemberError
              return@MessPrimaryButton
            }
            if (isSelectedMemberSettled) {
              localError = strings.memberAlreadySettledError
              return@MessPrimaryButton
            }
            if (isFutureIsoDate(selectedDateIso, uiState.todayDateIso)) {
              localError = strings.futureDateNotAllowedError
              return@MessPrimaryButton
            }
            val parsed = amountText.trim().toIntOrNull()
            if (parsed == null || parsed <= 0) {
              localError = strings.invalidAmountError
              return@MessPrimaryButton
            }
            onSubmitDeposit(selectedMemberId, amountText, selectedMethod, noteText, selectedDateIso)
          },
          testTag = "confirm_deposit_button",
        )
      }
    }
  }

  if (showDatePicker) {
    val todayIso = uiState.todayDateIso
    val todayYear = todayIso.take(4).toIntOrNull() ?: 2026
    val datePickerState = rememberDatePickerState(
      initialSelectedDateMillis = isoDateToUtcMillis(selectedDateIso) ?: System.currentTimeMillis(),
      selectableDates = object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long): Boolean =
          utcMillisToIsoDate(utcTimeMillis) <= todayIso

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
              if (isFutureIsoDate(chosenIso, todayIso)) {
                localError = strings.futureDateNotAllowedError
              } else {
                selectedDateIso = chosenIso
                localError = null
              }
            }
            showDatePicker = false
          },
          modifier = Modifier.testTag("deposit_date_picker_ok"),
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

@Composable
private fun MethodChoiceChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String,
) {
  val messColors = LocalMessColors.current
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
    border = BorderStroke(
      width = 1.dp,
      color = if (selected) MaterialTheme.colorScheme.primary else messColors.border,
    ),
    modifier = modifier
      .heightIn(min = 48.dp)
      .testTag(testTag),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun DepositSuccessContent(
  result: RecordDepositResult,
  uiState: MessUiState,
  strings: AppStrings,
  onViewReceipt: () -> Unit,
  onDone: () -> Unit,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val member = uiState.members.firstOrNull { it.id == result.memberId }
  val memberName = member?.let { if (isBn) it.nameBn else it.nameEn }.orEmpty()
  val isDue = result.newBalance < 0

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .navigationBarsPadding()
      .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    MessCard(contentPadding = PaddingValues(20.dp)) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(messColors.advanceGreenSoft),
        ) {
          Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = strings.depositSuccessTitle,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(36.dp),
          )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = strings.depositSuccessTitle,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("deposit_success_title"),
        )
        if (memberName.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = memberName,
            style = MaterialTheme.typography.bodyLarge,
            color = messColors.secondaryText,
          )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = formatTaka(result.amount),
          style = MaterialTheme.typography.headlineLarge,
          fontSize = 32.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        val successMeta = listOfNotNull(
          depositMethodLabelBn(result.method).takeIf { it.isNotBlank() },
          result.date.takeIf { it.isNotBlank() }?.let { formatBengaliHandoverDate(it) },
          result.receiptNo.takeIf { it.isNotBlank() },
        ).joinToString(" • ")
        Text(
          text = successMeta,
          style = MaterialTheme.typography.bodySmall,
          color = messColors.secondaryText,
        )
      }

      Spacer(modifier = Modifier.height(16.dp))
      HorizontalDivider(color = messColors.border, thickness = 1.dp)
      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = strings.newBalanceLabel,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "${formatSignedTaka(result.newBalance)} (${if (isDue) strings.dueLabel else strings.advanceLabel})",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = if (isDue) messColors.dueRed else MaterialTheme.colorScheme.primary,
        )
      }
    }

    MessCard(contentPadding = PaddingValues(16.dp)) {
      Text(
        text = strings.receiptReadyMsg,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedButton(
        onClick = onViewReceipt,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("deposit_success_view_receipt_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Receipt,
          contentDescription = strings.viewReceiptBtn,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = strings.viewReceiptBtn,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    MessPrimaryButton(
      text = strings.doneBtn,
      onClick = onDone,
      testTag = "deposit_success_done_button",
    )
  }
}
