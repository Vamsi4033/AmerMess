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
import androidx.compose.material.icons.outlined.CheckCircle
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
import com.example.model.DepositLedgerCalculator
import com.example.model.SettlementEntry
import com.example.model.SettlementStatuses
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MessCard
import com.example.ui.strings.ActiveAppLanguage
import com.example.ui.strings.AppStrings
import com.example.ui.strings.localizedDigits
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatTaka
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState

@Composable
fun StatementDetailScreen(
  settlementId: String,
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

  val statement = remember(settlementId, uiState.settlements) {
    uiState.settlements.firstOrNull { it.id == settlementId }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("statement_detail_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.statementDetailTitle,
      subtitle = if (statement != null) {
        "$messName • ${formatBengaliMonthYear(statement.month)}"
      } else {
        messName
      },
      onBackClick = onBackClick,
    )

    if (statement == null) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .fillMaxSize()
          .padding(20.dp),
      ) {
        MessCard(contentPadding = PaddingValues(20.dp)) {
          Text(
            text = strings.statementNotFoundMsg,
            style = MaterialTheme.typography.bodyMedium,
            color = messColors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
      return@Column
    }

    val member = uiState.members.firstOrNull { it.id == statement.userId }
    val memberName = member?.let { if (isBn) it.nameBn else it.nameEn }
      ?.takeIf { it.isNotBlank() }
      ?: if (statement.userId == uiState.currentMemberId) {
        uiState.realUserDisplayName().ifBlank { strings.memberBadge }
      } else {
        strings.memberBadge
      }

    val creatorMember = uiState.members.firstOrNull { it.id == statement.createdBy }
    val managerName = creatorMember?.let { if (isBn) it.nameBn else it.nameEn }
      ?.takeIf { it.isNotBlank() }
      ?: uiState.currentManager?.let { if (isBn) it.nameBn else it.nameEn }?.takeIf { it.isNotBlank() }
      ?: strings.managerBadge

    val resolved = remember(statement, uiState.deposits) {
      DepositLedgerCalculator.resolveEffectiveSettlement(statement, uiState.deposits)
    }
    val effectiveStatement = remember(statement, resolved) {
      statement.copy(
        totalDeposits = resolved.totalDeposits,
        deductionsTotal = resolved.deductionsTotal,
        balanceBefore = resolved.balanceBefore,
        result = resolved.result,
      )
    }
    val monthBn = formatBengaliMonthYear(effectiveStatement.month)
    val handoverBn = formatBengaliHandoverDate(effectiveStatement.handoverDate)
    val isDue = effectiveStatement.result < 0
    val isCompleted = effectiveStatement.status == SettlementStatuses.COMPLETED
    val resultHeadline = formatSettlementResultHeadline(effectiveStatement.result)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      MessCard(
        modifier = Modifier.testTag("statement_detail_card"),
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
            color = messColors.advanceGreenSoft,
            shape = RoundedCornerShape(50),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Receipt,
                contentDescription = strings.statementDetailTitle,
                tint = messColors.textAccentGreen,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = strings.statementDetailTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = messColors.textAccentGreen,
              )
            }
          }
        }

        if (isCompleted) {
          Spacer(modifier = Modifier.height(10.dp))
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

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = messColors.border, thickness = 1.dp)
        Spacer(modifier = Modifier.height(16.dp))

        StatementKeyValueRow(
          label = strings.monthLabel,
          value = monthBn,
          testTag = "statement_detail_month",
        )
        Spacer(modifier = Modifier.height(10.dp))

        StatementKeyValueRow(
          label = strings.memberCol,
          value = memberName,
          testTag = "statement_detail_member",
        )

        if (statement.totalMeals.isNotBlank()) {
          Spacer(modifier = Modifier.height(10.dp))
          StatementKeyValueRow(
            label = strings.myMeals,
            value = localizedDigits(statement.totalMeals),
            testTag = "statement_detail_meals",
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
        StatementKeyValueRow(
          label = strings.totalDeposit,
          value = formatTaka(effectiveStatement.totalDeposits),
          testTag = "statement_detail_deposits",
        )

        if (effectiveStatement.deductionsTotal > 0) {
          Spacer(modifier = Modifier.height(10.dp))
          StatementKeyValueRow(
            label = strings.deductionsTotalLabel,
            value = formatTaka(effectiveStatement.deductionsTotal),
            testTag = "statement_detail_deductions",
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
        StatementKeyValueRow(
          label = strings.totalBillSummaryLabel,
          value = formatTaka(statement.billAmount),
          testTag = "statement_detail_bill",
        )

        Spacer(modifier = Modifier.height(18.dp))

        Surface(
          color = if (isDue) messColors.dueRedSoft else messColors.advanceGreenSoft,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(
            width = 1.dp,
            color = if (isDue) {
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
              text = strings.finalResultLabel,
              style = MaterialTheme.typography.bodySmall,
              color = messColors.secondaryText,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = resultHeadline,
              style = MaterialTheme.typography.headlineSmall,
              fontSize = 22.sp,
              fontWeight = FontWeight.Bold,
              color = if (isDue) messColors.dueRed else MaterialTheme.colorScheme.primary,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("statement_detail_result"),
            )
          }
        }

        if (handoverBn.isNotBlank()) {
          Spacer(modifier = Modifier.height(14.dp))
          StatementKeyValueRow(
            label = strings.handoverDateLabel,
            value = handoverBn,
            testTag = "statement_detail_handover",
          )
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = messColors.border, thickness = 1.dp)
        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = "${strings.managerLabel}: $managerName",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.testTag("statement_detail_manager"),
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
          val shareBody = buildStatementShareText(
            messName = messName,
            statement = effectiveStatement,
            memberName = memberName,
            managerName = managerName,
            strings = strings,
          )
          val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${strings.statementDetailTitle} - $monthBn")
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
          .testTag("statement_detail_share_button"),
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
private fun StatementKeyValueRow(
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

fun formatSettlementResultHeadline(
  result: Int,
  language: AppLanguage = ActiveAppLanguage.current,
): String = if (language == AppLanguage.BN) {
  when {
    result > 0 -> "+${formatTaka(result)} — আপনি ফেরত পাবেন"
    result < 0 -> "−${formatTaka(result)} — আপনাকে দিতে হবে"
    else -> "৳০ — মিলে গেছে"
  }
} else {
  when {
    result > 0 -> "+${formatTaka(result)} — You will receive"
    result < 0 -> "−${formatTaka(result)} — You need to pay"
    else -> "৳0 — Settled"
  }
}

fun buildStatementShareText(
  messName: String,
  statement: SettlementEntry,
  memberName: String,
  managerName: String,
  strings: AppStrings,
): String {
  val monthBn = formatBengaliMonthYear(statement.month)
  val handoverBn = formatBengaliHandoverDate(statement.handoverDate)
  val lines = mutableListOf<String>()
  lines += strings.appName
  if (messName.isNotBlank()) lines += messName
  lines += strings.statementDetailTitle
  lines += "----------------"
  lines += "${strings.monthLabel}: $monthBn"
  lines += "${strings.memberCol}: $memberName"
  if (statement.totalMeals.isNotBlank()) {
    lines += "${strings.myMeals}: ${localizedDigits(statement.totalMeals)}"
  }
  lines += "${strings.totalDeposit}: ${formatTaka(statement.totalDeposits)}"
  if (statement.deductionsTotal > 0) {
    lines += "${strings.deductionsTotalLabel}: ${formatTaka(statement.deductionsTotal)}"
  }
  lines += "${strings.totalBillSummaryLabel}: ${formatTaka(statement.billAmount)}"
  lines += "${strings.finalResultLabel}: ${formatSettlementResultHeadline(statement.result)}"
  if (handoverBn.isNotBlank()) {
    lines += "${strings.handoverDateLabel}: $handoverBn"
  }
  lines += "${strings.managerLabel}: $managerName"
  lines += strings.thanksLabel
  return lines.joinToString("\n")
}
