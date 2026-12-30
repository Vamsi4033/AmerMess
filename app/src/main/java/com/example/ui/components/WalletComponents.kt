package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MessRepository
import com.example.model.DepositEntry
import com.example.model.DepositLedgerCalculator
import com.example.model.DepositTypes
import com.example.ui.strings.AppStrings
import com.example.ui.strings.depositMethodLabelBn
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatSignedTaka
import com.example.ui.theme.LocalMessColors

@Composable
fun DepositHistoryItemCard(
  entry: DepositEntry,
  entriesById: Map<String, DepositEntry>,
  isReversed: Boolean,
  showMemberInfo: Boolean,
  memberName: String,
  memberPhotoUrl: String,
  isManager: Boolean,
  isReversing: Boolean,
  strings: AppStrings,
  onViewReceipt: (DepositEntry) -> Unit,
  onReverse: (DepositEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val signed = DepositLedgerCalculator.signedAmount(entry, entriesById)
  val isPositive = signed >= 0
  val amountColor = when {
    isReversed -> messColors.secondaryText
    isPositive -> MaterialTheme.colorScheme.primary
    else -> messColors.dueRed
  }
  val typeLabel = when (entry.type) {
    DepositTypes.DEPOSIT -> strings.entryDepositLabel
    DepositTypes.DEDUCTION -> strings.entryDeductionLabel
    DepositTypes.REVERSAL -> strings.entryReversalLabel
    DepositTypes.SETTLEMENT -> strings.entrySettlementLabel
    DepositTypes.SETTLEMENT_CLEAR -> strings.entrySettlementClearLabel
    else -> entry.type
  }
  val methodLabel = depositMethodLabelBn(entry.method)
  val dateTimeText = DepositLedgerCalculator.formatDisplayDateTime(entry)

  val canViewReceipt = entry.type == DepositTypes.DEPOSIT || entry.type == DepositTypes.DEDUCTION

  MessCard(
    modifier = modifier.testTag("deposit_entry_card_${entry.id}"),
    contentPadding = PaddingValues(14.dp),
    onClick = if (canViewReceipt) {
      { onViewReceipt(entry) }
    } else {
      null
    },
  ) {
    if (showMemberInfo) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        MemberAvatar(
          initials = MessRepository.computeInitials(memberName),
          photoUrl = memberPhotoUrl,
          size = 36.dp,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = memberName.ifBlank { if (strings.isBn) "সদস্য" else "Member" },
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider(color = messColors.border, thickness = 1.dp)
      Spacer(modifier = Modifier.height(10.dp))
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          val badgeBg = when {
            isReversed -> MaterialTheme.colorScheme.background
            entry.type == DepositTypes.DEPOSIT -> messColors.advanceGreenSoft
            entry.type == DepositTypes.SETTLEMENT_CLEAR -> messColors.advanceGreenSoft
            entry.type == DepositTypes.DEDUCTION -> messColors.dueRedSoft
            entry.type == DepositTypes.SETTLEMENT -> messColors.dueRedSoft
            else -> messColors.warningAmberSoft
          }
          val badgeFg = when {
            isReversed -> messColors.secondaryText
            entry.type == DepositTypes.DEPOSIT -> messColors.textAccentGreen
            entry.type == DepositTypes.SETTLEMENT_CLEAR -> messColors.textAccentGreen
            entry.type == DepositTypes.DEDUCTION -> messColors.dueRed
            entry.type == DepositTypes.SETTLEMENT -> messColors.dueRed
            else -> messColors.warningAmber
          }
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(badgeBg)
              .padding(horizontal = 9.dp, vertical = 3.dp),
          ) {
            Text(
              text = typeLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = badgeFg,
            )
          }

          if (methodLabel.isNotBlank()) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, messColors.border, RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
              Text(
                text = methodLabel,
                style = MaterialTheme.typography.labelSmall,
                color = messColors.secondaryText,
              )
            }
          }

          if (isReversed) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(messColors.warningAmberSoft)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
              Text(
                text = strings.entryReversedTag,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = messColors.warningAmber,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = dateTimeText,
          style = MaterialTheme.typography.bodySmall,
          color = messColors.secondaryText,
          modifier = Modifier.testTag("deposit_entry_date_${entry.id}"),
        )

        if (entry.receiptNo.isNotBlank()) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = entry.receiptNo,
            style = MaterialTheme.typography.labelSmall,
            color = messColors.secondaryText,
          )
        }

        if (entry.note.isNotBlank()) {
          Spacer(modifier = Modifier.height(4.dp))
          val displayNote = if (
            (entry.type == DepositTypes.SETTLEMENT || entry.type == DepositTypes.SETTLEMENT_CLEAR) &&
            entry.note.matches(Regex("^\\d{4}-\\d{2}$"))
          ) {
            formatBengaliMonthYear(entry.note)
          } else {
            entry.note
          }
          Text(
            text = displayNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      Spacer(modifier = Modifier.width(10.dp))

      Text(
        text = formatSignedTaka(signed),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = amountColor,
        textDecoration = if (isReversed) TextDecoration.LineThrough else TextDecoration.None,
      )
    }

    val canReverse = isManager &&
      entry.type != DepositTypes.REVERSAL &&
      entry.type != "settlement" &&
      entry.type != "settlement_clear" &&
      !isReversed

    if (canViewReceipt || canReverse) {
      Spacer(modifier = Modifier.height(10.dp))
      HorizontalDivider(color = messColors.border, thickness = 1.dp)
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (canViewReceipt) {
          OutlinedButton(
            onClick = { onViewReceipt(entry) },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("view_receipt_btn_${entry.id}"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Receipt,
              contentDescription = strings.viewReceiptBtn,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = strings.viewReceiptBtn,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        if (canReverse) {
          Spacer(modifier = Modifier.weight(1f))
          TextButton(
            onClick = { onReverse(entry) },
            enabled = !isReversing,
            colors = ButtonDefaults.textButtonColors(contentColor = messColors.dueRed),
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("reverse_entry_btn_${entry.id}"),
          ) {
            if (isReversing) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = messColors.dueRed,
              )
            } else {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.Undo,
                contentDescription = strings.reverseEntryBtn,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = strings.reverseEntryBtn,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun ReverseConfirmDialog(
  entry: DepositEntry,
  strings: AppStrings,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  val messColors = LocalMessColors.current
  AlertDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    containerColor = MaterialTheme.colorScheme.surface,
    title = {
      Text(
        text = strings.reverseConfirmTitle,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text(
        text = strings.reverseConfirmMsg,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    },
    confirmButton = {
      TextButton(
        onClick = onConfirm,
        enabled = !isSubmitting,
        modifier = Modifier.testTag("confirm_reverse_entry_btn"),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = messColors.dueRed,
          )
        } else {
          Text(
            text = strings.confirmBtn,
            color = messColors.dueRed,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !isSubmitting,
      ) {
        Text(strings.cancelBtn, color = messColors.secondaryText)
      }
    },
  )
}
