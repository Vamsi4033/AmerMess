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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.DepositEntry
import com.example.model.DepositLedgerCalculator
import com.example.model.SettlementEntry
import com.example.model.SettlementStatuses
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.DepositHistoryItemCard
import com.example.ui.components.MessCard
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusPillChip
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatSignedTaka
import com.example.ui.strings.formatTaka
import com.example.ui.theme.LocalMessColors
import com.example.viewmodel.MessUiState

@Composable
fun MyWalletScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onViewReceipt: (DepositEntry) -> Unit,
  onViewStatement: (SettlementEntry) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn
  val currentUid = uiState.currentMemberId

  val myEntries = remember(uiState.deposits, currentUid) {
    DepositLedgerCalculator.sortHistoryNewestFirst(
      uiState.deposits.filter { it.userId == currentUid },
    )
  }
  val myStatements = remember(uiState.settlements, currentUid) {
    uiState.settlements.filter { it.userId == currentUid }
  }
  val entriesById = remember(uiState.deposits) {
    uiState.deposits.associateBy { it.id }
  }
  val reversedIds = uiState.reversedDepositIds
  val walletBalance = remember(uiState.deposits, currentUid) {
    DepositLedgerCalculator.memberWalletBalance(currentUid, uiState.deposits)
  }
  val totalDeposits = remember(uiState.deposits, currentUid) {
    DepositLedgerCalculator.memberTotalDeposits(currentUid, uiState.deposits)
  }
  val hasPendingSettlement = uiState.hasPendingSettlementForCurrentUser
  val isDue = walletBalance < 0
  val balanceBadgeText = when {
    hasPendingSettlement && walletBalance > 0 -> strings.walletWillReceiveLabel
    hasPendingSettlement && walletBalance < 0 -> strings.walletDueExistsLabel
    isDue -> strings.dueLabel
    else -> strings.advanceLabel
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("my_wallet_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.myWalletTitle,
      subtitle = messName,
      onBackClick = onBackClick,
    )

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .navigationBarsPadding(),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        MessCard(contentPadding = PaddingValues(18.dp)) {
          Text(
            text = strings.currentBalanceLabel,
            style = MaterialTheme.typography.bodySmall,
            color = messColors.secondaryText,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = formatSignedTaka(walletBalance),
              style = MaterialTheme.typography.headlineMedium,
              fontSize = 28.sp,
              fontWeight = FontWeight.Bold,
              color = if (isDue) messColors.dueRed else MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("my_wallet_balance_value"),
            )
            StatusPillChip(
              text = balanceBadgeText,
              isDue = isDue,
            )
          }

          Spacer(modifier = Modifier.height(14.dp))
          HorizontalDivider(color = messColors.border, thickness = 1.dp)
          Spacer(modifier = Modifier.height(14.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = strings.totalDeposit,
              style = MaterialTheme.typography.bodyMedium,
              color = messColors.secondaryText,
            )
            Text(
              text = formatTaka(totalDeposits),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("my_wallet_total_deposit"),
            )
          }
        }
      }

      if (myStatements.isNotEmpty()) {
        item {
          Spacer(modifier = Modifier.height(4.dp))
          SectionTitle(title = strings.monthlyStatementsSectionTitle)
        }

        items(myStatements, key = { "stmt_${it.id}" }) { statement ->
          val isCompleted = statement.status == SettlementStatuses.COMPLETED
          val resolved = remember(statement, uiState.deposits) {
            DepositLedgerCalculator.resolveEffectiveSettlement(statement, uiState.deposits)
          }
          val stmtIsDue = resolved.result < 0
          val resultSummary = when {
            resolved.result > 0 -> "${formatSignedTaka(resolved.result)} — ${strings.willReceiveLabel}"
            resolved.result < 0 -> "−${formatTaka(resolved.result)} — ${strings.willPayLabel}"
            else -> strings.settledEvenLabel
          }

          MessCard(
            modifier = Modifier.testTag("wallet_statement_card_${statement.id}"),
            contentPadding = PaddingValues(14.dp),
            onClick = { onViewStatement(statement) },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = formatBengaliMonthYear(statement.month),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(
                    if (isCompleted) messColors.advanceGreenSoft else messColors.warningAmberSoft,
                  )
                  .padding(horizontal = 10.dp, vertical = 4.dp),
              ) {
                Text(
                  text = if (isCompleted) strings.settlementCompletedBadge else strings.settlementPendingBadge,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = if (isCompleted) messColors.textAccentGreen else messColors.warningAmber,
                )
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "${strings.totalDeposit}: ${formatTaka(resolved.totalDeposits)}",
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
              Text(
                text = "${strings.totalBillSummaryLabel}: ${formatTaka(statement.billAmount)}",
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "${strings.settlementResultLabel}: $resultSummary",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = if (stmtIsDue) messColors.dueRed else MaterialTheme.colorScheme.primary,
            )
            if (statement.handoverDate.isNotBlank()) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "${strings.handoverDateLabel}: ${formatBengaliHandoverDate(statement.handoverDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = { onViewStatement(statement) },
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = messColors.textAccentGreen),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("wallet_view_statement_btn_${statement.id}"),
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
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(4.dp))
        SectionTitle(title = strings.depositHistoryTitle)
      }

      if (myEntries.isEmpty()) {
        item {
          MessCard(contentPadding = PaddingValues(18.dp)) {
            Text(
              text = strings.noDepositHistoryMsg,
              style = MaterialTheme.typography.bodyMedium,
              color = messColors.secondaryText,
            )
          }
        }
      } else {
        items(myEntries, key = { it.id }) { entry ->
          DepositHistoryItemCard(
            entry = entry,
            entriesById = entriesById,
            isReversed = entry.id in reversedIds,
            showMemberInfo = false,
            memberName = "",
            memberPhotoUrl = "",
            isManager = false,
            isReversing = false,
            strings = strings,
            onViewReceipt = onViewReceipt,
            onReverse = {},
          )
        }
      }
    }
  }
}
