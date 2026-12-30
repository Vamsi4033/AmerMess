package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DailyBazarTrendPoint
import com.example.model.MonthlyReport
import com.example.ui.strings.formatMealRate
import com.example.ui.strings.formatTaka
import com.example.ui.strings.localizedDigits
import com.example.ui.theme.LocalMessColors

@Composable
fun DailyBazarBarChartCard(
  title: String,
  points: List<DailyBazarTrendPoint>,
  emptyMessage: String,
  modifier: Modifier = Modifier,
) {
  val messColors = LocalMessColors.current
  val primary = MaterialTheme.colorScheme.primary
  val border = messColors.border

  MessCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (points.isNotEmpty()) {
        val maxVal = points.maxOf { it.amount }
        Text(
          text = formatTaka(maxVal),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = primary,
        )
      }
    }
    Spacer(modifier = Modifier.height(12.dp))
    if (points.isEmpty()) {
      Text(
        text = emptyMessage,
        style = MaterialTheme.typography.bodySmall,
        color = messColors.secondaryText,
      )
    } else {
      val shown = points.takeLast(14)
      val maxAmount = shown.maxOf { it.amount }.coerceAtLeast(1).toFloat()
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(110.dp),
      ) {
        val barCount = shown.size
        val gap = 6.dp.toPx()
        val totalGap = gap * (barCount - 1).coerceAtLeast(0)
        val barWidth = ((size.width - totalGap) / barCount.coerceAtLeast(1)).coerceIn(8.dp.toPx(), 28.dp.toPx())
        val contentWidth = barWidth * barCount + totalGap
        val startX = (size.width - contentWidth) / 2f

        // Baseline
        drawLine(
          color = border,
          start = Offset(0f, size.height),
          end = Offset(size.width, size.height),
          strokeWidth = 1.dp.toPx(),
        )
        // Mid grid line
        drawLine(
          color = border,
          start = Offset(0f, size.height * 0.5f),
          end = Offset(size.width, size.height * 0.5f),
          strokeWidth = 1.dp.toPx(),
        )

        shown.forEachIndexed { idx, pt ->
          val ratio = (pt.amount / maxAmount).coerceIn(0.06f, 1f)
          val barH = size.height * ratio
          val x = startX + idx * (barWidth + gap)
          drawRoundRect(
            color = primary,
            topLeft = Offset(x, size.height - barH),
            size = Size(barWidth, barH),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
          )
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        shown.forEach { pt ->
          Text(
            text = localizedDigits(pt.dayLabel),
            style = MaterialTheme.typography.labelSmall,
            color = messColors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.padding(horizontal = 1.dp),
          )
        }
      }
    }
  }
}

@Composable
fun MealRateTrendChartCard(
  title: String,
  reports: List<MonthlyReport>,
  modifier: Modifier = Modifier,
) {
  val sorted = reports.sortedBy { it.month }.takeLast(6)
  if (sorted.size < 2) return
  val messColors = LocalMessColors.current
  val primary = MaterialTheme.colorScheme.primary
  val border = messColors.border

  MessCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = formatMealRate(sorted.last().mealRate),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = primary,
      )
    }
    Spacer(modifier = Modifier.height(12.dp))
    val minRate = sorted.minOf { it.mealRate }.toFloat()
    val maxRate = sorted.maxOf { it.mealRate }.toFloat()
    val range = (maxRate - minRate).coerceAtLeast(1f)
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(92.dp),
    ) {
      val pad = 10.dp.toPx()
      val usableW = size.width - pad * 2
      val usableH = size.height - pad * 2
      drawLine(
        color = border,
        start = Offset(0f, size.height - pad),
        end = Offset(size.width, size.height - pad),
        strokeWidth = 1.dp.toPx(),
      )
      val path = Path()
      sorted.forEachIndexed { idx, rep ->
        val x = pad + (usableW * idx / (sorted.size - 1).coerceAtLeast(1))
        val norm = ((rep.mealRate.toFloat() - minRate) / range).coerceIn(0f, 1f)
        val y = (size.height - pad) - norm * usableH
        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
      }
      drawPath(
        path = path,
        color = primary,
        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
      )
      sorted.forEachIndexed { idx, rep ->
        val x = pad + (usableW * idx / (sorted.size - 1).coerceAtLeast(1))
        val norm = ((rep.mealRate.toFloat() - minRate) / range).coerceIn(0f, 1f)
        val y = (size.height - pad) - norm * usableH
        drawCircle(color = primary, radius = 4.dp.toPx(), center = Offset(x, y))
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      sorted.forEach { rep ->
        Text(
          text = localizedDigits(rep.month.takeLast(2)),
          style = MaterialTheme.typography.labelSmall,
          color = messColors.secondaryText,
        )
      }
    }
  }
}
