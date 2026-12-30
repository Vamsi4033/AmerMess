package com.example.features.reports

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.model.MessMember
import com.example.model.MonthlyCalculationSummary
import com.example.ui.strings.formatBengaliMealCount
import com.example.ui.strings.formatBengaliMonthYear
import com.example.ui.strings.formatMealRate
import com.example.ui.strings.formatTaka
import java.io.File
import java.io.FileOutputStream

object MonthlyPdfExporter {
  fun buildSummaryText(
    messName: String,
    monthId: String,
    calculation: MonthlyCalculationSummary,
    members: List<MessMember>,
    depositsByMember: Map<String, Int>,
    isBn: Boolean,
  ): String {
    val monthLabel = formatBengaliMonthYear(monthId)
    val sb = StringBuilder()
    sb.appendLine("📋 $messName — $monthLabel")
    sb.appendLine("━━━━━━━━━━━━━━")
    if (isBn) {
      sb.appendLine("মোট বাজার: ${formatTaka(calculation.totalBazar)}")
      sb.appendLine("মোট অতিরিক্ত খরচ: ${formatTaka(calculation.totalExtraExpenses)}")
      sb.appendLine("মোট মিল: ${formatBengaliMealCount(calculation.totalActualMeals)}")
      sb.appendLine("মিল রেট: ${formatMealRate(calculation.mealRateExact)}")
    } else {
      sb.appendLine("Total Bazar: ${formatTaka(calculation.totalBazar)}")
      sb.appendLine("Extra Expenses: ${formatTaka(calculation.totalExtraExpenses)}")
      sb.appendLine("Total Meals: ${formatBengaliMealCount(calculation.totalActualMeals)}")
      sb.appendLine("Meal Rate: ${formatMealRate(calculation.mealRateExact)}")
    }
    sb.appendLine("━━━━━━━━━━━━━━")
    members.forEach { member ->
      val row = calculation.rowFor(member.id) ?: return@forEach
      val deposit = depositsByMember[member.id] ?: member.totalDeposit
      val net = deposit - row.totalBill
      val name = if (isBn) member.nameBn else member.nameEn
      val mealsText = formatBengaliMealCount(row.actualMeals)
      val billText = formatTaka(row.totalBill)
      val statusText = when {
        net > 0 -> if (isBn) "পাবে +${formatTaka(net)}" else "Gets +${formatTaka(net)}"
        net < 0 -> if (isBn) "বকেয়া -${formatTaka(-net)}" else "Due -${formatTaka(-net)}"
        else -> if (isBn) "মিলেছে" else "Settled"
      }
      sb.appendLine("• $name | ${if (isBn) "মিল" else "Meals"}: $mealsText | ${if (isBn) "বিল" else "Bill"}: $billText | $statusText")
    }
    return sb.toString().trim()
  }

  fun shareTextSummary(
    context: Context,
    subject: String,
    text: String,
    chooserTitle: String,
    onError: () -> Unit,
  ) {
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, subject)
      putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
      context.startActivity(Intent.createChooser(intent, chooserTitle))
    } catch (_: ActivityNotFoundException) {
      onError()
    }
  }

  fun exportAndSharePdf(
    context: Context,
    messName: String,
    monthId: String,
    calculation: MonthlyCalculationSummary,
    members: List<MessMember>,
    depositsByMember: Map<String, Int>,
    isBn: Boolean,
    chooserTitle: String,
    onError: () -> Unit,
  ) {
    try {
      val doc = PdfDocument()
      val pageWidth = 595 // A4 width in points
      val pageHeight = 842 // A4 height in points
      val margin = 36f

      val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#177245")
        textSize = 20f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3E4741")
        textSize = 12f
      }
      val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1A1F1C")
        textSize = 11f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1A1F1C")
        textSize = 11f
      }
      val linePaint = Paint().apply {
        color = Color.parseColor("#D4D8D1")
        strokeWidth = 1f
      }
      val boxBgPaint = Paint().apply {
        color = Color.parseColor("#E5F3EA")
      }

      var pageNumber = 1
      var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
      var canvas: Canvas = page.canvas
      var y = 48f

      canvas.drawText(messName.ifBlank { "AmarMess" }, margin, y, titlePaint)
      y += 20f
      val monthLabel = formatBengaliMonthYear(monthId)
      canvas.drawText(
        if (isBn) "মাসিক হিসাব রিপোর্ট • $monthLabel" else "Monthly Summary Report • $monthLabel",
        margin,
        y,
        subPaint,
      )
      y += 20f

      // Summary Box
      canvas.drawRect(margin, y, pageWidth - margin, y + 60f, boxBgPaint)
      canvas.drawText(
        if (isBn) "মোট বাজার: ${formatTaka(calculation.totalBazar)}" else "Total Bazar: ${formatTaka(calculation.totalBazar)}",
        margin + 12f,
        y + 22f,
        headerPaint,
      )
      canvas.drawText(
        if (isBn) "অতিরিক্ত খরচ: ${formatTaka(calculation.totalExtraExpenses)}" else "Extra Exp: ${formatTaka(calculation.totalExtraExpenses)}",
        pageWidth / 2f,
        y + 22f,
        headerPaint,
      )
      canvas.drawText(
        if (isBn) "মোট মিল: ${formatBengaliMealCount(calculation.totalActualMeals)}" else "Total Meals: ${formatBengaliMealCount(calculation.totalActualMeals)}",
        margin + 12f,
        y + 44f,
        headerPaint,
      )
      canvas.drawText(
        if (isBn) "মিল রেট: ${formatMealRate(calculation.mealRateExact)}" else "Meal Rate: ${formatMealRate(calculation.mealRateExact)}",
        pageWidth / 2f,
        y + 44f,
        headerPaint,
      )
      y += 82f

      // Table Header
      val colName = margin
      val colMeals = 250f
      val colDeposit = 325f
      val colBill = 405f
      val colNet = 485f

      fun drawTableHeader(c: Canvas, topY: Float) {
        c.drawText(if (isBn) "সদস্য" else "Member", colName, topY, headerPaint)
        c.drawText(if (isBn) "মিল" else "Meals", colMeals, topY, headerPaint)
        c.drawText(if (isBn) "জমা" else "Deposit", colDeposit, topY, headerPaint)
        c.drawText(if (isBn) "বিল" else "Bill", colBill, topY, headerPaint)
        c.drawText(if (isBn) "ব্যালেন্স" else "Balance", colNet, topY, headerPaint)
        c.drawLine(margin, topY + 6f, pageWidth - margin, topY + 6f, linePaint)
      }

      drawTableHeader(canvas, y)
      y += 24f

      members.forEach { member ->
        if (y > pageHeight - 60f) {
          doc.finishPage(page)
          pageNumber += 1
          page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
          canvas = page.canvas
          y = 48f
          drawTableHeader(canvas, y)
          y += 24f
        }
        val row = calculation.rowFor(member.id) ?: return@forEach
        val deposit = depositsByMember[member.id] ?: member.totalDeposit
        val net = deposit - row.totalBill
        val name = (if (isBn) member.nameBn else member.nameEn).take(26)
        canvas.drawText(name, colName, y, bodyPaint)
        canvas.drawText(formatBengaliMealCount(row.actualMeals), colMeals, y, bodyPaint)
        canvas.drawText(formatTaka(deposit), colDeposit, y, bodyPaint)
        canvas.drawText(formatTaka(row.totalBill), colBill, y, bodyPaint)
        val netLabel = when {
          net > 0 -> "+${formatTaka(net)}"
          net < 0 -> "-${formatTaka(-net)}"
          else -> formatTaka(0)
        }
        val netPaint = Paint(bodyPaint).apply {
          color = when {
            net > 0 -> Color.parseColor("#177245")
            net < 0 -> Color.parseColor("#C0392B")
            else -> Color.parseColor("#3E4741")
          }
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(netLabel, colNet, y, netPaint)
        canvas.drawLine(margin, y + 8f, pageWidth - margin, y + 8f, linePaint)
        y += 24f
      }

      doc.finishPage(page)

      val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
      val safeMonth = monthId.replace(Regex("[^0-9\\-]"), "")
      val outFile = File(receiptsDir, "amarmess_summary_${safeMonth}.pdf")
      FileOutputStream(outFile).use { stream ->
        doc.writeTo(stream)
      }
      doc.close()

      val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        outFile,
      )
      val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "$messName - $monthLabel")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    } catch (_: Exception) {
      onError()
    }
  }
}
