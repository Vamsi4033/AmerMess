package com.example.features.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.DepositEntry
import com.example.model.DepositLedgerCalculator
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.DepositHistoryItemCard
import com.example.ui.components.MessCard
import com.example.ui.components.MessPrimaryButton
import com.example.ui.components.ReverseConfirmDialog
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatTaka
import com.example.ui.theme.LocalMessColors
import com.example.viewmodel.MessUiState

@Composable
fun AllDepositsScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onRecordDepositClick: () -> Unit,
  onViewReceipt: (DepositEntry) -> Unit,
  onReverseEntry: (DepositEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val messName = if (isBn) uiState.messNameBn else uiState.messNameEn
  val sortedDeposits = remember(uiState.deposits) {
    DepositLedgerCalculator.sortHistoryNewestFirst(uiState.deposits)
  }
  val entriesById = remember(uiState.deposits) {
    uiState.deposits.associateBy { it.id }
  }
  val membersById = remember(uiState.members) {
    uiState.members.associateBy { it.id }
  }
  val reversedIds = uiState.reversedDepositIds
  var entryToReverse by remember { mutableStateOf<DepositEntry?>(null) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("all_deposits_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.allDepositsTitle,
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
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = strings.totalDeposit,
                style = MaterialTheme.typography.bodySmall,
                color = messColors.secondaryText,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = formatTaka(uiState.totalDepositAmount),
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
          Spacer(modifier = Modifier.height(14.dp))
          MessPrimaryButton(
            text = strings.recordDepositBtn,
            onClick = onRecordDepositClick,
            testTag = "all_deposits_record_button",
          )
        }
      }

      if (sortedDeposits.isEmpty()) {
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
        items(sortedDeposits, key = { it.id }) { entry ->
          val member = membersById[entry.userId]
          val memberName = member?.let { if (isBn) it.nameBn else it.nameEn }.orEmpty()
          val memberPhotoUrl = uiState.memberPhotoUrls[entry.userId]?.takeIf { it.isNotBlank() }
            ?: member?.resolvedPhoto().orEmpty()

          DepositHistoryItemCard(
            entry = entry,
            entriesById = entriesById,
            isReversed = entry.id in reversedIds,
            showMemberInfo = true,
            memberName = memberName,
            memberPhotoUrl = memberPhotoUrl,
            isManager = true,
            isReversing = uiState.reversingDepositId == entry.id,
            strings = strings,
            onViewReceipt = onViewReceipt,
            onReverse = { entryToReverse = it },
          )
        }
      }
    }
  }

  val targetEntry = entryToReverse
  if (targetEntry != null) {
    ReverseConfirmDialog(
      entry = targetEntry,
      strings = strings,
      isSubmitting = uiState.reversingDepositId == targetEntry.id,
      onDismiss = { entryToReverse = null },
      onConfirm = {
        onReverseEntry(targetEntry)
        entryToReverse = null
      },
    )
  }
}
