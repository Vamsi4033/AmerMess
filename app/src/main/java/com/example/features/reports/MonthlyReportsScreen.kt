package com.example.features.reports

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.MonthlyReport
import com.example.model.MonthlyReportMealResolver
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MealRateTrendChartCard
import com.example.ui.components.MessCard
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliMealCount
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatMealRate
import com.example.ui.strings.formatTaka
import com.example.ui.theme.LocalMessColors
import com.example.viewmodel.MessUiState

@Composable
fun MonthlyReportsScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  onReportClick: (MonthlyReport) -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val messName = (if (isBn) uiState.messNameBn else uiState.messNameEn).ifBlank { strings.appName }
  val reports = uiState.monthlyReports

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("monthly_reports_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.monthlyReportsTitle,
      subtitle = messName,
      onBackClick = onBackClick,
    )

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .navigationBarsPadding(),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "monthly_reports_retention_banner") {
        MessCard(
          contentPadding = PaddingValues(14.dp),
          modifier = Modifier.testTag("monthly_reports_retention_banner"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Outlined.Assessment,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = strings.monthlyReportsRetentionNote,
              style = MaterialTheme.typography.bodySmall,
              color = messColors.secondaryText,
            )
          }
        }
      }
      if (reports.isEmpty()) {
        item {
          MessCard(contentPadding = PaddingValues(24.dp)) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Outlined.Assessment,
                contentDescription = null,
                tint = messColors.secondaryText,
                modifier = Modifier.size(36.dp),
              )
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = strings.noMonthlyReportsMsg,
                style = MaterialTheme.typography.bodyMedium,
                color = messColors.secondaryText,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      } else {
        if (reports.size >= 2) {
          item(key = "meal_rate_trend_chart") {
            MealRateTrendChartCard(
              title = if (isBn) "মিল রেটের প্রবণতা" else "Meal Rate Trend",
              reports = reports,
              modifier = Modifier.testTag("monthly_reports_trend_chart"),
            )
          }
        }
        items(reports, key = { it.id }) { report ->
          val monthLabel = formatBengaliMonthYear(report.month)
          MessCard(
            onClick = { onReportClick(report) },
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.testTag("monthly_report_card_${report.id}"),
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
                Text(
                  text = monthLabel,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(messColors.advanceGreenSoft)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Outlined.CheckCircle,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(12.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = strings.settlementCompletedBadge,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = messColors.textAccentGreen,
                    )
                  }
                }
              }
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = strings.monthlyReportDetailTitle,
                tint = messColors.secondaryText,
              )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = messColors.border)
            Spacer(modifier = Modifier.height(10.dp))

            val resolved = remember(report, uiState.mealRecords, uiState.settlements) {
              MonthlyReportMealResolver.resolve(
                report = report,
                mealRecords = uiState.mealRecords,
                settlements = uiState.settlements,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              ReportMetricChip(
                label = strings.totalBazar,
                value = formatTaka(report.totalBazar),
                modifier = Modifier.weight(1f),
              )
              ReportMetricChip(
                label = strings.reportTotalActualMealsLabel,
                value = formatBengaliMealCount(resolved.totalActualMeals),
                modifier = Modifier.weight(1f),
              )
              ReportMetricChip(
                label = strings.mealRateLabel,
                value = formatMealRate(report.mealRate),
                modifier = Modifier.weight(1f),
              )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "${strings.managerLabel}: ${report.createdByName}",
              style = MaterialTheme.typography.bodySmall,
              color = messColors.secondaryText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ReportMetricChip(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  Column(modifier = modifier) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = messColors.secondaryText,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
