package com.example.features.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.MealRateGraphHelper
import com.example.model.MealRateGraphPoint
import com.example.ui.components.DeepGreenHeaderBand
import com.example.ui.components.MessCard
import com.example.ui.strings.AppStrings
import com.example.ui.strings.formatBengaliMealCount
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatMealRate
import com.example.ui.strings.formatTaka
import com.example.ui.strings.localizedDigits
import com.example.ui.theme.LocalMessColors
import com.example.ui.theme.flatCornerShape
import com.example.viewmodel.MessUiState

@Composable
fun MealRateGraphScreen(
  uiState: MessUiState,
  strings: AppStrings,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val isBn = uiState.language == AppLanguage.BN
  val messName = (if (isBn) uiState.messNameBn else uiState.messNameEn).ifBlank { strings.appName }
  val points = remember(
    uiState.monthlyReports,
    uiState.currentMonthId,
    uiState.isCurrentMonthClosed,
    uiState.monthlyCalculation,
  ) {
    MealRateGraphHelper.buildPoints(
      monthlyReports = uiState.monthlyReports,
      currentMonthId = uiState.currentMonthId,
      isCurrentMonthClosed = uiState.isCurrentMonthClosed,
      currentCalculation = uiState.monthlyCalculation,
    )
  }

  var selectedIndex by remember(points.size) {
    mutableIntStateOf((points.size - 1).coerceAtLeast(0))
  }
  val safeSelectedIndex = selectedIndex.coerceIn(0, (points.size - 1).coerceAtLeast(0))
  val activePoint = points.getOrNull(safeSelectedIndex)

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .testTag("meal_rate_graph_screen"),
  ) {
    DeepGreenHeaderBand(
      title = strings.mealRateGraphTitle,
      subtitle = messName,
      onBackClick = onBackClick,
    )

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .navigationBarsPadding(),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (points.isEmpty()) {
        item {
          MessCard(contentPadding = PaddingValues(24.dp)) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.ShowChart,
                contentDescription = null,
                tint = messColors.secondaryText,
                modifier = Modifier.size(40.dp),
              )
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = strings.noMealRateGraphDataMsg,
                style = MaterialTheme.typography.bodyMedium,
                color = messColors.secondaryText,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      } else {
        val highlighted = activePoint ?: points.last()
        item(key = "highlighted_meal_rate_card") {
          MessCard(
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier.testTag("meal_rate_highlight_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = formatBengaliMonthYear(highlighted.monthId, uiState.language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(messColors.advanceGreenSoft)
                  .padding(horizontal = 10.dp, vertical = 4.dp),
              ) {
                Text(
                  text = if (highlighted.isLiveCurrentMonth) {
                    strings.liveCurrentMonthBadge
                  } else {
                    strings.closedMonthBadge
                  },
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = messColors.textAccentGreen,
                )
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = strings.mealRateLabel,
              style = MaterialTheme.typography.labelMedium,
              color = messColors.secondaryText,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = formatMealRate(highlighted.mealRate, uiState.language),
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = messColors.border)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.totalBazar,
                  style = MaterialTheme.typography.labelSmall,
                  color = messColors.secondaryText,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = formatTaka(highlighted.totalBazar),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
              ) {
                Text(
                  text = strings.reportTotalChargeableMealsLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = messColors.secondaryText,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = formatBengaliMealCount(highlighted.totalMeals, uiState.language),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }

        if (points.size >= 2) {
          val avgRate = points.map { it.mealRate }.average()
          val minRate = points.minOf { it.mealRate }
          val maxRate = points.maxOf { it.mealRate }
          item(key = "meal_rate_stats_row") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              MealRateStatChip(
                label = strings.averageMealRateLabel,
                value = formatMealRate(avgRate, uiState.language),
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
              )
              MealRateStatChip(
                label = strings.lowestMealRateLabel,
                value = formatMealRate(minRate, uiState.language),
                accent = messColors.textAccentGreen,
                modifier = Modifier.weight(1f),
              )
              MealRateStatChip(
                label = strings.highestMealRateLabel,
                value = formatMealRate(maxRate, uiState.language),
                accent = messColors.dueRed,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        item(key = "meal_rate_canvas_card") {
          MessCard(
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.testTag("meal_rate_graph_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = strings.mealRateTrendChartTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "${localizedDigits(points.size.toString(), uiState.language)} ${if (isBn) "মাস" else "mo"}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = messColors.secondaryText,
              )
            }
            Spacer(modifier = Modifier.height(14.dp))

            val primary = MaterialTheme.colorScheme.primary
            val surfaceColor = MaterialTheme.colorScheme.surface
            val border = messColors.border
            val minVal = points.minOf { it.mealRate }.toFloat()
            val maxVal = points.maxOf { it.mealRate }.toFloat()
            val span = (maxVal - minVal).coerceAtLeast(10f)
            val yMin = (minVal - span * 0.15f).coerceAtLeast(0f)
            val yMax = maxVal + span * 0.15f
            val yRange = (yMax - yMin).coerceAtLeast(1f)

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(
                modifier = Modifier
                  .height(160.dp)
                  .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
              ) {
                Text(
                  text = formatMealRate(yMax.toDouble(), uiState.language),
                  style = MaterialTheme.typography.labelSmall,
                  color = messColors.secondaryText,
                )
                Text(
                  text = formatMealRate(((yMin + yMax) / 2f).toDouble(), uiState.language),
                  style = MaterialTheme.typography.labelSmall,
                  color = messColors.secondaryText,
                )
                Text(
                  text = formatMealRate(yMin.toDouble(), uiState.language),
                  style = MaterialTheme.typography.labelSmall,
                  color = messColors.secondaryText,
                )
              }

              Canvas(
                modifier = Modifier
                  .weight(1f)
                  .height(160.dp),
              ) {
                val padX = 12.dp.toPx()
                val padY = 12.dp.toPx()
                val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                val usableH = (size.height - padY * 2).coerceAtLeast(1f)
                val bottomY = size.height - padY

                // Grid lines (top, mid, baseline)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                listOf(padY, padY + usableH * 0.5f, bottomY).forEachIndexed { lineIdx, gridY ->
                  drawLine(
                    color = border,
                    start = Offset(0f, gridY),
                    end = Offset(size.width, gridY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (lineIdx < 2) dashEffect else null,
                  )
                }

                val coords = points.mapIndexed { idx, pt ->
                  val x = if (points.size == 1) {
                    size.width / 2f
                  } else {
                    padX + (usableW * idx / (points.size - 1))
                  }
                  val norm = ((pt.mealRate.toFloat() - yMin) / yRange).coerceIn(0f, 1f)
                  val y = bottomY - norm * usableH
                  Offset(x, y)
                }

                if (coords.size >= 2) {
                  val areaPath = Path().apply {
                    moveTo(coords.first().x, bottomY)
                    coords.forEach { pt -> lineTo(pt.x, pt.y) }
                    lineTo(coords.last().x, bottomY)
                    close()
                  }
                  drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                      colors = listOf(
                        primary.copy(alpha = 0.22f),
                        primary.copy(alpha = 0.02f),
                      ),
                      startY = padY,
                      endY = bottomY,
                    ),
                  )

                  val linePath = Path().apply {
                    coords.forEachIndexed { i, pt ->
                      if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                  }
                  drawPath(
                    path = linePath,
                    color = primary,
                    style = Stroke(
                      width = 2.75.dp.toPx(),
                      cap = StrokeCap.Round,
                      join = StrokeJoin.Round,
                    ),
                  )
                } else if (coords.size == 1) {
                  val single = coords.first()
                  drawLine(
                    color = primary.copy(alpha = 0.35f),
                    start = Offset(single.x, bottomY),
                    end = single,
                    strokeWidth = 16.dp.toPx(),
                    cap = StrokeCap.Round,
                  )
                }

                coords.forEachIndexed { idx, pt ->
                  val isSelected = idx == safeSelectedIndex
                  if (isSelected) {
                    drawCircle(
                      color = primary.copy(alpha = 0.22f),
                      radius = 9.dp.toPx(),
                      center = pt,
                    )
                  }
                  drawCircle(
                    color = surfaceColor,
                    radius = if (isSelected) 5.5.dp.toPx() else 4.dp.toPx(),
                    center = pt,
                  )
                  drawCircle(
                    color = primary,
                    radius = if (isSelected) 5.5.dp.toPx() else 4.dp.toPx(),
                    center = pt,
                    style = Stroke(width = if (isSelected) 3.dp.toPx() else 2.2.dp.toPx()),
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              itemsIndexed(points, key = { _, p -> p.monthId }) { idx, pt ->
                val isSelected = idx == safeSelectedIndex
                Surface(
                  color = if (isSelected) MaterialTheme.colorScheme.primary else messColors.advanceGreenSoft,
                  shape = flatCornerShape(8, 10),
                  border = BorderStroke(
                    1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary else messColors.border,
                  ),
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Tab) { selectedIndex = idx }
                    .testTag("meal_rate_month_chip_${pt.monthId}"),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      text = shortMonthLabel(pt.monthId, uiState.language),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = formatMealRate(pt.mealRate, uiState.language),
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
          }
        }

        item(key = "monthly_breakdown_header") {
          Text(
            text = if (isBn) "মাসভিত্তিক মিল রেট তালিকা" else "Month-by-Month Meal Rate",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 4.dp),
          )
        }

        val reversedPoints = points.asReversed()
        itemsIndexed(reversedPoints, key = { _, p -> "row_${p.monthId}" }) { revIdx, pt ->
          val originalIndex = points.size - 1 - revIdx
          MealRateMonthRowCard(
            point = pt,
            language = uiState.language,
            strings = strings,
            isSelected = originalIndex == safeSelectedIndex,
            onClick = { selectedIndex = originalIndex },
          )
        }
      }
    }
  }
}

@Composable
private fun MealRateStatChip(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  MessCard(
    contentPadding = PaddingValues(12.dp),
    modifier = modifier,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = messColors.secondaryText,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = accent,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun MealRateMonthRowCard(
  point: MealRateGraphPoint,
  language: AppLanguage,
  strings: AppStrings,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  val messColors = LocalMessColors.current
  MessCard(
    onClick = onClick,
    contentPadding = PaddingValues(16.dp),
    modifier = Modifier.testTag("meal_rate_row_${point.monthId}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = formatBengaliMonthYear(point.monthId, language),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(messColors.advanceGreenSoft)
              .padding(horizontal = 8.dp, vertical = 2.dp),
          ) {
            Text(
              text = if (point.isLiveCurrentMonth) strings.liveCurrentMonthBadge else strings.closedMonthBadge,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = messColors.textAccentGreen,
            )
          }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "${strings.totalBazar}: ${formatTaka(point.totalBazar)} • ${strings.mealsShortCol}: ${formatBengaliMealCount(point.totalMeals, language)}",
          style = MaterialTheme.typography.bodySmall,
          color = messColors.secondaryText,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Text(
        text = formatMealRate(point.mealRate, language),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

private fun shortMonthLabel(monthId: String, language: AppLanguage): String {
  val parts = monthId.trim().split("-")
  val monthNum = parts.getOrNull(1)?.toIntOrNull()
  val yrShort = parts.getOrNull(0)?.takeLast(2).orEmpty()
  if (monthNum !in 1..12) return monthId
  val bnShort = listOf(
    "জানু", "ফেব্রু", "মার্চ", "এপ্রি", "মে", "জুন",
    "জুলা", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে",
  )
  val enShort = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
  )
  val label = if (language == AppLanguage.BN) bnShort[monthNum!! - 1] else enShort[monthNum!! - 1]
  return "$label '${localizedDigits(yrShort, language)}"
}
