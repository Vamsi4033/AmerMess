package com.example.features.wallet

import android.content.ActivityNotFoundException
import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.DepositEntry
import com.example.model.DepositLedgerCalculator
import com.example.model.DepositTypes
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MessCard
import com.example.ui.strings.AppStrings
import com.example.ui.strings.depositMethodLabelBn
import com.example.ui.strings.formatTaka
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState

@Composable
fun ReceiptDetailScreen(
  depositId: String,
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onShareError: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val messName = (if (isBn) uiState.messNameBn else uiState.messNameEn).ifBlank { strings.appName }

  val entry = remember(depositId, uiState.deposits, uiState.lastDepositResult, uiState.activeMessId) {
    uiState.deposits.firstOrNull { it.id == depositId }
      ?: uiState.lastDepositResult?.takeIf { it.depositId == depositId }?.let { last ->
        DepositEntry(
          id = last.depositId,
          messId = uiState.activeMessId,
          userId = last.memberId,
          amount = last.amount,
          method = last.method,
          recordedBy = uiState.currentMemberId,
          type = DepositTypes.DEPOSIT,
          receiptNo = last.receiptNo,
          date = last.date,
          createdAtMillis = System.currentTimeMillis(),
        )
      }
  }

  val isDeduction = entry?.type == DepositTypes.DEDUCTION
  val screenTitle = if (isDeduction) strings.deductionReceiptTitle else strings.receiptDetailTitle

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("receipt_detail_screen"),
  ) {
    DeepGreenHeaderBand(
      title = screenTitle,
      subtitle = messName,
      onBackClick = onBackClick,
    )

    if (entry == null) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .fillMaxSize()
          .padding(20.dp),
      ) {
        MessCard(contentPadding = PaddingValues(20.dp)) {
          Text(
            text = strings.receiptNotFoundMsg,
            style = MaterialTheme.typography.bodyMedium,
            color = messColors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
      return@Column
    }

    val member = uiState.members.firstOrNull { it.id == entry.userId }
    val memberName = member?.let { if (isBn) it.nameBn else it.nameEn }
      ?.takeIf { it.isNotBlank() }
      ?: if (entry.userId == uiState.currentMemberId) {
        uiState.realUserDisplayName().ifBlank { strings.memberBadge }
      } else {
        strings.memberBadge
      }

    val recordedMember = uiState.members.firstOrNull { it.id == entry.recordedBy }
    val managerName = recordedMember?.let { if (isBn) it.nameBn else it.nameEn }
      ?.takeIf { it.isNotBlank() }
      ?: uiState.currentManager?.let { if (isBn) it.nameBn else it.nameEn }?.takeIf { it.isNotBlank() }
      ?: strings.managerBadge

    val dateTimeText = DepositLedgerCalculator.formatDisplayDateTime(entry)
    val methodText = if (entry.type == DepositTypes.DEPOSIT || entry.method.isNotBlank()) {
      depositMethodLabelBn(entry.method).ifBlank { strings.methodCashLabel }
    } else {
      ""
    }
    val amountText = formatTaka(entry.amount)
    val isReversed = entry.id in uiState.reversedDepositIds
    val badgeTitle = if (isDeduction) strings.deductionReceiptTitle else strings.receiptDetailTitle

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      MessCard(
        modifier = Modifier.testTag("receipt_detail_card"),
        contentPadding = PaddingValues(20.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.appName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = messName,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              color = messColors.secondaryText,
            )
          }

          Surface(
            color = if (isDeduction) messColors.dueRedSoft else messColors.advanceGreenSoft,
            shape = RoundedCornerShape(50),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Receipt,
                contentDescription = badgeTitle,
                tint = if (isDeduction) messColors.dueRed else messColors.textAccentGreen,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = badgeTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isDeduction) messColors.dueRed else messColors.textAccentGreen,
              )
            }
          }
        }

        if (isReversed) {
          Spacer(modifier = Modifier.height(10.dp))
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(messColors.warningAmberSoft)
              .padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Text(
              text = strings.entryReversedTag,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = messColors.warningAmber,
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = messColors.border, thickness = 1.dp)
        Spacer(modifier = Modifier.height(16.dp))

        if (entry.receiptNo.isNotBlank()) {
          ReceiptKeyValueRow(
            label = strings.receiptNoLabel,
            value = entry.receiptNo,
            testTag = "receipt_detail_number",
          )
          Spacer(modifier = Modifier.height(10.dp))
        }

        ReceiptKeyValueRow(
          label = strings.dateTimeLabel,
          value = dateTimeText,
          testTag = "receipt_detail_datetime",
        )
        Spacer(modifier = Modifier.height(10.dp))

        ReceiptKeyValueRow(
          label = strings.memberCol,
          value = memberName,
          testTag = "receipt_detail_member",
        )

        if (methodText.isNotBlank()) {
          Spacer(modifier = Modifier.height(10.dp))
          ReceiptKeyValueRow(
            label = strings.depositMethodLabel,
            value = methodText,
            testTag = "receipt_detail_method",
          )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Surface(
          color = if (isDeduction) messColors.dueRedSoft else messColors.advanceGreenSoft,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(
            width = 1.dp,
            color = if (isDeduction) {
              messColors.dueRed.copy(alpha = 0.25f)
            } else {
              MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            },
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = if (isDeduction) strings.entryDeductionLabel else strings.entryDepositLabel,
              style = MaterialTheme.typography.bodySmall,
              color = messColors.secondaryText,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = amountText,
              style = MaterialTheme.typography.headlineLarge,
              fontSize = 32.sp,
              fontWeight = FontWeight.Bold,
              color = if (isDeduction) messColors.dueRed else MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("receipt_detail_amount"),
            )
          }
        }

        if (entry.note.isNotBlank()) {
          Spacer(modifier = Modifier.height(14.dp))
          ReceiptKeyValueRow(
            label = strings.optionalNoteLabel.substringBefore(" ("),
            value = entry.note,
            testTag = "receipt_detail_note",
          )
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = messColors.border, thickness = 1.dp)
        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = "${strings.receivedByLabel}: $managerName",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.testTag("receipt_detail_manager"),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = strings.thanksLabel,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Button(
        onClick = {
          val shareBody = buildReceiptShareText(
            messName = messName,
            badgeTitle = badgeTitle,
            receiptNo = entry.receiptNo,
            dateTimeText = dateTimeText,
            memberName = memberName,
            amountFormatted = amountText,
            methodText = methodText,
            noteText = entry.note,
            managerName = managerName,
            strings = strings,
          )
          val subject = if (entry.receiptNo.isNotBlank()) {
            "$badgeTitle - ${entry.receiptNo}"
          } else {
            badgeTitle
          }
          val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, shareBody)
          }
          try {
            context.startActivity(Intent.createChooser(intent, strings.shareReceiptBtn))
          } catch (_: ActivityNotFoundException) {
            onShareError(strings.shareUnavailableMsg)
          }
        },
        shape = flatCornerShape(8, 12),
        elevation = flatButtonElevation(),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 52.dp)
          .testTag("receipt_detail_share_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Share,
          contentDescription = strings.shareReceiptBtn,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = strings.shareReceiptBtn,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

@Composable
private fun ReceiptKeyValueRow(
  label: String,
  value: String,
  testTag: String? = null,
) {
  val messColors = LocalMessColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = messColors.secondaryText,
      modifier = Modifier.weight(0.45f),
    )
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.End,
      modifier = Modifier
        .weight(0.55f)
        .let { base -> if (testTag != null) base.testTag(testTag) else base },
    )
  }
}

fun buildReceiptShareText(
  messName: String,
  badgeTitle: String,
  receiptNo: String,
  dateTimeText: String,
  memberName: String,
  amountFormatted: String,
  methodText: String,
  noteText: String,
  managerName: String,
  strings: AppStrings,
): String {
  val lines = mutableListOf<String>()
  lines += strings.appName
  if (messName.isNotBlank()) lines += messName
  lines += badgeTitle
  lines += "----------------"
  if (receiptNo.isNotBlank()) {
    lines += "${strings.receiptNoLabel}: $receiptNo"
  }
  if (dateTimeText.isNotBlank()) {
    lines += "${strings.dateTimeLabel}: $dateTimeText"
  }
  lines += "${strings.memberCol}: $memberName"
  lines += "${strings.amountTakaLabel.substringBefore(" (")}: $amountFormatted"
  if (methodText.isNotBlank()) {
    lines += "${strings.depositMethodLabel}: $methodText"
  }
  if (noteText.isNotBlank()) {
    lines += "${strings.optionalNoteLabel.substringBefore(" (")}: $noteText"
  }
  lines += "${strings.receivedByLabel}: $managerName"
  lines += strings.thanksLabel
  return lines.joinToString("\n")
}
