package com.example.features.reports

import android.content.ActivityNotFoundException
import android.content.Intent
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
import androidx.compose.material.icons.outlined.Assessment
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.MealRecord
import com.example.model.MonthlyReport
import com.example.model.MonthlyReportMealResolver
import com.example.model.ResolvedMonthlyReportMember
import com.example.model.SettlementEntry
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MessCard
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliHandoverDate
import com.example.ui.strings.formatBengaliMealCount
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatMealRate
import com.example.ui.strings.formatTaka
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatButtonElevation
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState

@Composable
fun MonthlyReportDetailScreen(
  reportId: String,
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onShareError: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val fallbackMessName = (if (isBn) uiState.messNameBn else uiState.messNameEn).ifBlank { strings.appName }

  val report = remember(reportId, uiState.monthlyReports) {
    uiState.monthlyReports.firstOrNull { it.id == reportId }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("monthly_report_detail_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.monthlyReportDetailTitle,
      subtitle = if (report != null) {
        "${report.messName.ifBlank { fallbackMessName }} • ${formatBengaliMonthYear(report.month)}"
      } else {
        fallbackMessName
      },
      onBackClick = onBackClick,
    )

    if (report == null) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .fillMaxSize()
          .padding(20.dp),
      ) {
        MessCard(contentPadding = PaddingValues(20.dp)) {
          Text(
            text = strings.reportNotFoundMsg,
            style = MaterialTheme.typography.bodyMedium,
            color = messColors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
      return@Column
    }

    val resolvedReport = remember(report, uiState.mealRecords, uiState.settlements) {
      MonthlyReportMealResolver.resolve(
        report = report,
        mealRecords = uiState.mealRecords,
        settlements = uiState.settlements,
      )
    }

    val monthBn = formatBengaliMonthYear(report.month)
    val messName = report.messName.ifBlank { fallbackMessName }
    val handoverBn = formatBengaliHandoverDate(report.handoverDate)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Summary Card
      MessCard(
        contentPadding = PaddingValues(18.dp),
        modifier = Modifier.testTag("monthly_report_summary_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = messName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = monthBn,
              style = MaterialTheme.typography.bodyMedium,
              color = messColors.secondaryText,
            )
          }
          Surface(
            color = messColors.advanceGreenSoft,
            shape = RoundedCornerShape(50),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Assessment,
                contentDescription = strings.reportTotalsSummaryTitle,
                tint = messColors.textAccentGreen,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = strings.reportTotalsSummaryTitle,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = messColors.textAccentGreen,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = messColors.border)
        Spacer(modifier = Modifier.height(14.dp))

        ReportKeyValueRow(
          label = strings.totalBazar,
          value = formatTaka(report.totalBazar),
          testTag = "report_detail_total_bazar",
        )
        Spacer(modifier = Modifier.height(8.dp))
        ReportKeyValueRow(
          label = strings.reportTotalActualMealsLabel,
          value = formatBengaliMealCount(resolvedReport.totalActualMeals),
          testTag = "report_detail_total_meals",
        )
        Spacer(modifier = Modifier.height(8.dp))
        ReportKeyValueRow(
          label = strings.reportTotalChargeableMealsLabel,
          value = formatBengaliMealCount(resolvedReport.totalChargeableMeals),
          testTag = "report_detail_total_chargeable_meals",
        )
        Spacer(modifier = Modifier.height(8.dp))
        ReportKeyValueRow(
          label = strings.mealRateLabel,
          value = formatMealRate(report.mealRate),
          testTag = "report_detail_meal_rate",
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = strings.reportMealRateChargeableNote,
          style = MaterialTheme.typography.labelSmall,
          color = messColors.secondaryText,
          modifier = Modifier.testTag("report_detail_meal_rate_note"),
        )
        Spacer(modifier = Modifier.height(8.dp))
        ReportKeyValueRow(
          label = strings.totalExtraExpensesLabel,
          value = formatTaka(report.totalExtraExpenses),
          testTag = "report_detail_extra_expenses",
        )
        if (handoverBn.isNotBlank()) {
          Spacer(modifier = Modifier.height(8.dp))
          ReportKeyValueRow(
            label = strings.handoverDateLabel,
            value = handoverBn,
            testTag = "report_detail_handover_date",
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        ReportKeyValueRow(
          label = strings.preparedByManagerLabel,
          value = report.createdByName,
          testTag = "report_detail_manager",
        )
      }

      // Per-member Breakdown Table Card
      MessCard(
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.testTag("monthly_report_members_table"),
      ) {
        Text(
          text = strings.memberBreakdownTitle,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Table Header
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(messColors.advanceGreenSoft, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.memberCol,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = messColors.textAccentGreen,
            modifier = Modifier.weight(1.15f),
          )
          Text(
            text = strings.mealsShortCol,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = messColors.textAccentGreen,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.20f),
          )
          Text(
            text = strings.depositShortCol,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = messColors.textAccentGreen,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.85f),
          )
          Text(
            text = strings.billShortCol,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = messColors.textAccentGreen,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.85f),
          )
          Text(
            text = strings.resultShortCol,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = messColors.textAccentGreen,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.05f),
          )
        }

        resolvedReport.members.forEachIndexed { index, resolvedMember ->
          if (index > 0) {
            HorizontalDivider(color = messColors.border.copy(alpha = 0.6f))
          }
          ReportMemberTableRow(resolvedMember = resolvedMember, strings = strings)
        }
      }

      // Share Button (plain text via Android share sheet)
      Button(
        onClick = {
          val shareText = buildMonthlyReportShareText(
            report = report,
            strings = strings,
            mealRecords = uiState.mealRecords,
            settlements = uiState.settlements,
          )
          val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "$messName - $monthBn (${strings.monthlyReportsTitle})")
            putExtra(Intent.EXTRA_TEXT, shareText)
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
          .testTag("monthly_report_share_button"),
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
private fun ReportMemberTableRow(
  resolvedMember: ResolvedMonthlyReportMember,
  strings: AppStrings,
) {
  val member = resolvedMember.member
  val messColors = LocalMessColors.current
  val resultLabel = formatReportMemberResultShort(member.result, strings)
  val resultColor = when {
    member.result > 0 -> MaterialTheme.colorScheme.primary
    member.result < 0 -> messColors.dueRed
    else -> messColors.secondaryText
  }
  val actualMealsText = formatBengaliMealCount(resolvedMember.actualMeals)
  val chargeableMealsText = formatBengaliMealCount(resolvedMember.chargeableMeals)
  val secondaryTextColor = messColors.secondaryText
  val primaryTextColor = MaterialTheme.colorScheme.onSurface
  val mealsText = remember(actualMealsText, chargeableMealsText, strings.reportChargeableShortLabel, secondaryTextColor, primaryTextColor) {
    buildAnnotatedString {
      withStyle(
        SpanStyle(
          fontWeight = FontWeight.SemiBold,
          color = primaryTextColor,
        )
      ) {
        append(actualMealsText)
      }
      append(" ")
      withStyle(
        SpanStyle(
          fontSize = 10.sp,
          fontWeight = FontWeight.Normal,
          color = secondaryTextColor,
        )
      ) {
        append("(${strings.reportChargeableShortLabel}: $chargeableMealsText)")
      }
    }
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 8.dp, vertical = 10.dp)
      .testTag("report_member_row_${member.userId}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = member.userName,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1.15f),
    )
    Text(
      text = mealsText,
      style = MaterialTheme.typography.bodySmall,
      lineHeight = 14.sp,
      textAlign = TextAlign.End,
      modifier = Modifier
        .weight(1.20f)
        .testTag("report_member_meals_${member.userId}"),
    )
    Text(
      text = formatTaka(member.totalDeposits),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.85f),
    )
    Text(
      text = formatTaka(member.billAmount),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.85f),
    )
    Text(
      text = resultLabel,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = resultColor,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(1.05f),
    )
  }
}

@Composable
private fun ReportKeyValueRow(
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

fun formatReportMemberResultShort(result: Int, strings: AppStrings): String = when {
  result > 0 -> "+${formatTaka(result)} ${strings.willReceiveLabel}"
  result < 0 -> "−${formatTaka(result)} ${strings.willPayLabel}"
  else -> if (strings.isBn) "৳০" else "৳0"
}

fun buildMonthlyReportShareText(
  report: MonthlyReport,
  strings: AppStrings,
  mealRecords: List<MealRecord> = emptyList(),
  settlements: List<SettlementEntry> = emptyList(),
): String {
  val resolved = MonthlyReportMealResolver.resolve(
    report = report,
    mealRecords = mealRecords,
    settlements = settlements,
  )
  val monthBn = formatBengaliMonthYear(report.month)
  val handoverBn = formatBengaliHandoverDate(report.handoverDate)
  val lines = mutableListOf<String>()
  lines += strings.appName
  if (report.messName.isNotBlank()) lines += report.messName
  lines += "${strings.monthlyReportsTitle} — $monthBn"
  lines += "----------------"
  lines += "${strings.totalBazar}: ${formatTaka(report.totalBazar)}"
  lines += "${strings.reportTotalActualMealsLabel}: ${formatBengaliMealCount(resolved.totalActualMeals)}"
  lines += "${strings.reportTotalChargeableMealsLabel}: ${formatBengaliMealCount(resolved.totalChargeableMeals)}"
  lines += "${strings.mealRateLabel}: ${formatMealRate(report.mealRate)}"
  lines += "${strings.totalExtraExpensesLabel}: ${formatTaka(report.totalExtraExpenses)}"
  if (handoverBn.isNotBlank()) {
    lines += "${strings.handoverDateLabel}: $handoverBn"
  }
  lines += "${strings.preparedByManagerLabel}: ${report.createdByName}"
  lines += ""
  lines += "${strings.memberBreakdownTitle}:"
  resolved.members.forEach { rm ->
    val m = rm.member
    val resStr = formatReportMemberResultShort(m.result, strings)
    val mealsStr = "${formatBengaliMealCount(rm.actualMeals)} (${strings.reportChargeableShortLabel}: ${formatBengaliMealCount(rm.chargeableMeals)})"
    lines += "• ${m.userName}: ${strings.mealsShortCol} $mealsStr, ${strings.depositShortCol} ${formatTaka(m.totalDeposits)}, ${strings.billShortCol} ${formatTaka(m.billAmount)}, $resStr"
  }
  lines += "----------------"
  lines += strings.thanksLabel
  return lines.joinToString("\n")
}
