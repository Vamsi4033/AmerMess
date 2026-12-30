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
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.ExtraExpense
import com.example.model.ExtraExpenseSplitTypes
import com.example.model.UserRole
import com.example.model.extraExpenseQuickTitles
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MessCard
import com.example.ui.components.MessPrimaryButton
import com.example.ui.components.MessTextField
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatTaka
import com.example.ui.strings.localizedDigits
import com.example.ui.theme.FLAT_2D_UI
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

@Composable
fun ExtraExpensesScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onOpenExtraExpenseForm: (expenseId: String?) -> Unit = {},
  onDeleteExtraExpense: (expense: ExtraExpense, onSuccess: () -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val isManager = uiState.currentUserRole == UserRole.MANAGER
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn
  val monthLabel = formatBengaliMonthYear(uiState.currentMonthId)
  val monthExpenses = remember(uiState.extraExpenses, uiState.currentMonthId) {
    uiState.currentMonthExtraExpenses
  }
  val membersById = remember(uiState.members) { uiState.members.associateBy { it.id } }

  var expenseToDelete by remember { mutableStateOf<ExtraExpense?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    floatingActionButton = {
      if (isManager) {
        FloatingActionButton(
          onClick = { onOpenExtraExpenseForm(null) },
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          shape = RoundedCornerShape(if (FLAT_2D_UI) 10.dp else 16.dp),
          elevation = if (FLAT_2D_UI) {
            FloatingActionButtonDefaults.elevation(
              defaultElevation = 0.dp,
              pressedElevation = 0.dp,
              focusedElevation = 0.dp,
              hoveredElevation = 0.dp,
            )
          } else {
            FloatingActionButtonDefaults.elevation()
          },
          modifier = Modifier
            .navigationBarsPadding()
            .testTag("add_extra_expense_fab"),
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = strings.addExtraExpenseTitle,
          )
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = innerPadding.calculateBottomPadding())
        .navigationBarsPadding()
        .testTag("extra_expenses_screen"),
      contentPadding = PaddingValues(bottom = 96.dp),
    ) {
      item {
        DeepGreenHeaderBand(
          title = strings.extraExpensesTitle,
          subtitle = "$messName • $monthLabel",
          onBackClick = onBackClick,
        )
      }

      // Summary Total Card
      item {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
          MessCard(contentPadding = PaddingValues(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Outlined.Receipt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "${strings.totalExtraExpensesLabel} ($monthLabel)",
                    style = MaterialTheme.typography.bodySmall,
                    color = messColors.secondaryText,
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = formatTaka(uiState.totalExtraExpensesAmount),
                  style = MaterialTheme.typography.headlineMedium,
                  fontSize = 26.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.testTag("extra_expenses_monthly_total"),
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = strings.totalEntriesLabel,
                  style = MaterialTheme.typography.bodySmall,
                  color = messColors.secondaryText,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = localizedDigits(monthExpenses.size.toString()),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
      }

      if (uiState.isCurrentMonthClosed) {
        item {
          Surface(
            color = messColors.dueRedSoft,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, messColors.dueRed.copy(alpha = 0.25f)),
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
              .testTag("extra_expenses_month_closed_banner"),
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

      if (monthExpenses.isEmpty()) {
        item {
          Box(modifier = Modifier.padding(horizontal = 20.dp)) {
            MessCard(contentPadding = PaddingValues(24.dp)) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Receipt,
                  contentDescription = null,
                  tint = messColors.secondaryText,
                  modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = strings.noExtraExpensesMsg,
                  style = MaterialTheme.typography.bodyMedium,
                  color = messColors.secondaryText,
                  textAlign = TextAlign.Center,
                )
              }
            }
          }
        }
      } else {
        items(monthExpenses, key = { it.id }) { expense ->
          val isCustom = expense.splitType == ExtraExpenseSplitTypes.CUSTOM
          val splitParticipants = if (isCustom) {
            expense.splitUserIds.mapNotNull { id -> membersById[id] }
          } else {
            uiState.members
          }
          val participantCount = if (isCustom) {
            expense.splitUserIds.distinct().size.coerceAtLeast(1)
          } else {
            uiState.members.size.coerceAtLeast(1)
          }
          val perShareRounded = (expense.amount.toDouble() / participantCount).roundToInt()

          val perPersonSuffix = if (isBn) "/জন" else "/person"
          val splitSummaryText = if (!isCustom) {
            "${strings.splitEqualOption} (${formatTaka(perShareRounded)}$perPersonSuffix)"
          } else {
            val names = splitParticipants.joinToString(", ") { m ->
              if (isBn) m.nameBn.split(" ").first() else m.nameEn.split(" ").first()
            }
            val countText = "${localizedDigits(participantCount.toString())} ${strings.splitCustomMembersSuffix} (${formatTaka(perShareRounded)}$perPersonSuffix)"
            if (names.isNotBlank()) "$countText • $names" else countText
          }

          Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
            MessCard(
              modifier = Modifier.testTag("extra_expense_card_${expense.id}"),
              contentPadding = PaddingValues(16.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = expense.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = formatBengaliHandoverDate(expense.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = messColors.secondaryText,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = formatTaka(expense.amount),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }

              Spacer(modifier = Modifier.height(10.dp))

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(messColors.advanceGreenSoft)
                  .padding(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Text(
                  text = splitSummaryText,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Medium,
                  color = messColors.textAccentGreen,
                )
              }

              if (isManager) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = messColors.border, thickness = 1.dp)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.End,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  TextButton(
                    onClick = { onOpenExtraExpenseForm(expense.id) },
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("extra_expense_edit_btn_${expense.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Edit,
                      contentDescription = strings.editExtraExpenseTitle,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = if (isBn) "সম্পাদনা" else "Edit",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Spacer(modifier = Modifier.width(4.dp))
                  TextButton(
                    onClick = { expenseToDelete = expense },
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("extra_expense_delete_btn_${expense.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Delete,
                      contentDescription = strings.deleteBtn,
                      tint = messColors.dueRed,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = strings.deleteBtn,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = messColors.dueRed,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  val deleteTarget = expenseToDelete
  if (deleteTarget != null) {
    val isDeleting = uiState.deletingExtraExpenseId == deleteTarget.id
    AlertDialog(
      onDismissRequest = { if (!isDeleting) expenseToDelete = null },
      containerColor = MaterialTheme.colorScheme.surface,
      title = {
        Text(
          text = strings.deleteExtraExpenseConfirmTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = strings.deleteExtraExpenseConfirmMsg,
          style = MaterialTheme.typography.bodyMedium,
          color = messColors.secondaryText,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteExtraExpense(deleteTarget) {
              expenseToDelete = null
            }
          },
          enabled = !isDeleting,
          shape = flatCornerShape(8, 12),
          elevation = flatButtonElevation(),
          colors = ButtonDefaults.buttonColors(
            containerColor = messColors.dueRed,
            contentColor = Color.White,
          ),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("extra_expense_delete_confirm_btn"),
        ) {
          if (isDeleting) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = Color.White,
            )
          } else {
            Text(strings.deleteBtn, fontWeight = FontWeight.SemiBold)
          }
        }
      },
      dismissButton = {
        TextButton(
          onClick = { expenseToDelete = null },
          enabled = !isDeleting,
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(strings.cancelBtn, color = messColors.secondaryText)
        }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExtraExpenseFormScreen(
  expenseId: String?,
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onSaveExtraExpense: (
    expenseToEdit: ExtraExpense?,
    title: String,
    amountText: String,
    dateIso: String,
    splitType: String,
    splitUserIds: List<String>,
    onSuccess: () -> Unit,
  ) -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn
  val expenseToEdit = remember(expenseId, uiState.extraExpenses) {
    expenseId?.takeIf { it.isNotBlank() }?.let { id ->
      uiState.extraExpenses.firstOrNull { it.id == id }
    }
  }

  var titleText by rememberSaveable(expenseToEdit?.id) {
    mutableStateOf(expenseToEdit?.title.orEmpty())
  }
  var amountText by rememberSaveable(expenseToEdit?.id) {
    mutableStateOf(expenseToEdit?.amount?.takeIf { it > 0 }?.toString().orEmpty())
  }
  var dateIso by rememberSaveable(expenseToEdit?.id) {
    mutableStateOf(expenseToEdit?.date?.takeIf { it.isNotBlank() } ?: uiState.todayDateIso)
  }
  var splitType by rememberSaveable(expenseToEdit?.id) {
    mutableStateOf(expenseToEdit?.splitType ?: ExtraExpenseSplitTypes.EQUAL)
  }
  val selectedUserIds = remember(expenseToEdit?.id) {
    mutableStateListOf<String>().apply {
      if (expenseToEdit != null && expenseToEdit.splitType == ExtraExpenseSplitTypes.CUSTOM) {
        addAll(expenseToEdit.splitUserIds)
      } else {
        addAll(uiState.members.map { it.id })
      }
    }
  }

  var showDatePicker by rememberSaveable { mutableStateOf(false) }
  var formError by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("extra_expense_form_screen"),
  ) {
    DeepGreenHeaderBand(
      title = if (expenseToEdit == null) strings.addExtraExpenseTitle else strings.editExtraExpenseTitle,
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
        // Quick-pick chips for common titles
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          extraExpenseQuickTitles(uiState.language == AppLanguage.BN).forEach { preset ->
            val selected = titleText.trim() == preset
            FilterChip(
              selected = selected,
              onClick = {
                if (!uiState.isSavingExtraExpense) {
                  titleText = preset
                  formError = null
                }
              },
              label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = messColors.advanceGreenSoft,
                selectedLabelColor = messColors.textAccentGreen,
              ),
              modifier = Modifier.testTag("extra_title_chip_$preset"),
            )
          }
        }

        MessTextField(
          value = titleText,
          onValueChange = {
            titleText = it
            formError = null
          },
          label = strings.extraExpenseTitleLabel,
          enabled = !uiState.isSavingExtraExpense,
          testTag = "extra_expense_title_input",
        )

        MessTextField(
          value = amountText,
          onValueChange = {
            amountText = it.filter { ch -> ch.isDigit() }
            formError = null
          },
          label = strings.amountTakaLabel,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          enabled = !uiState.isSavingExtraExpense,
          testTag = "extra_expense_amount_input",
        )

        // Date selector
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = strings.bazarDateLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = messColors.secondaryText,
          )
          OutlinedButton(
            onClick = { showDatePicker = true },
            enabled = !uiState.isSavingExtraExpense,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, messColors.border),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("extra_expense_date_btn"),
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
                  text = formatBengaliHandoverDate(dateIso),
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

        // Split type choice
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = strings.splitTypeLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = messColors.secondaryText,
          )
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(
              1.dp,
              if (splitType == ExtraExpenseSplitTypes.EQUAL) MaterialTheme.colorScheme.primary else messColors.border,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .clickable(enabled = !uiState.isSavingExtraExpense) {
                splitType = ExtraExpenseSplitTypes.EQUAL
                formError = null
              }
              .testTag("split_equal_option"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 8.dp),
            ) {
              RadioButton(
                selected = splitType == ExtraExpenseSplitTypes.EQUAL,
                onClick = {
                  if (!uiState.isSavingExtraExpense) {
                    splitType = ExtraExpenseSplitTypes.EQUAL
                    formError = null
                  }
                },
                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary),
              )
              Text(
                text = strings.splitEqualOption,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(
              1.dp,
              if (splitType == ExtraExpenseSplitTypes.CUSTOM) MaterialTheme.colorScheme.primary else messColors.border,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .clickable(enabled = !uiState.isSavingExtraExpense) {
                splitType = ExtraExpenseSplitTypes.CUSTOM
                formError = null
              }
              .testTag("split_custom_option"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 8.dp),
            ) {
              RadioButton(
                selected = splitType == ExtraExpenseSplitTypes.CUSTOM,
                onClick = {
                  if (!uiState.isSavingExtraExpense) {
                    splitType = ExtraExpenseSplitTypes.CUSTOM
                    formError = null
                  }
                },
                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary),
              )
              Text(
                text = strings.splitCustomOption,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        if (splitType == ExtraExpenseSplitTypes.CUSTOM) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = strings.pickSplitMembersHint,
              style = MaterialTheme.typography.labelMedium,
              color = messColors.secondaryText,
            )
            uiState.members.forEach { member ->
              val checked = member.id in selectedUserIds
              val memberName = if (isBn) member.nameBn else member.nameEn
              val photoUrl = uiState.memberPhotoUrls[member.id]?.takeIf { it.isNotBlank() }
                ?: member.resolvedPhoto()
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(enabled = !uiState.isSavingExtraExpense) {
                    if (checked) selectedUserIds.remove(member.id) else selectedUserIds.add(member.id)
                    formError = null
                  }
                  .padding(horizontal = 6.dp)
                  .testTag("split_member_check_${member.id}"),
              ) {
                Checkbox(
                  checked = checked,
                  onCheckedChange = { isChecked ->
                    if (!uiState.isSavingExtraExpense) {
                      if (isChecked) {
                        if (member.id !in selectedUserIds) selectedUserIds.add(member.id)
                      } else {
                        selectedUserIds.remove(member.id)
                      }
                      formError = null
                    }
                  },
                  colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                )
                MemberAvatar(
                  initials = member.initials,
                  photoUrl = photoUrl,
                  photoData = member.photoData,
                  size = 28.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = memberName,
                  style = MaterialTheme.typography.bodyMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        if (!formError.isNullOrBlank()) {
          Text(
            text = formError.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = messColors.dueRed,
            fontWeight = FontWeight.Medium,
          )
        }
        }
      }

      MessPrimaryButton(
        text = strings.saveBtn,
        isLoading = uiState.isSavingExtraExpense,
        enabled = !uiState.isSavingExtraExpense,
        onClick = {
          val cleanTitle = titleText.trim()
          val parsedAmount = amountText.trim().toIntOrNull()
          val chosenIds = if (splitType == ExtraExpenseSplitTypes.CUSTOM) {
            selectedUserIds.toList()
          } else {
            emptyList()
          }
          when {
            cleanTitle.isEmpty() -> formError = strings.invalidExpenseTitleError
            parsedAmount == null || parsedAmount <= 0 -> formError = strings.invalidAmountError
            splitType == ExtraExpenseSplitTypes.CUSTOM && chosenIds.isEmpty() ->
              formError = strings.selectSplitMembersError
            else -> {
              formError = null
              onSaveExtraExpense(
                expenseToEdit,
                cleanTitle,
                amountText,
                dateIso,
                splitType,
                chosenIds,
                onBackClick,
              )
            }
          }
        },
        testTag = "extra_expense_save_button",
      )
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
              dateIso = fmt.format(Date(selectedMillis))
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
}
