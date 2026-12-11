package com.example.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class GeneratedReportData(
  val title: String,
  val subtitle: String,
  val churchName: String,
  val churchAddress: String,
  val dateRangeLabel: String,
  val summaryCards: List<Pair<String, String>>,
  val headers: List<String>,
  val rows: List<List<String>>,
)

class ReportExporter(private val context: Context) {

  suspend fun exportPdfToCache(report: GeneratedReportData): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
      val dir = File(context.cacheDir, "reports").apply { mkdirs() }
      val file = File(dir, sanitizeFilename(report.title) + ".pdf")
      file.outputStream().use { out -> writePdf(report, out) }
      file
    }
  }

  suspend fun exportPdfToUri(report: GeneratedReportData, uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
      context.contentResolver.openOutputStream(uri)?.use { out ->
        writePdf(report, out)
      } ?: error("Cannot open output stream for PDF.")
    }
  }

  suspend fun exportCsvToCache(report: GeneratedReportData): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
      val dir = File(context.cacheDir, "reports").apply { mkdirs() }
      val file = File(dir, sanitizeFilename(report.title) + ".csv")
      file.outputStream().use { out -> writeCsv(report, out) }
      file
    }
  }

  suspend fun exportCsvToUri(report: GeneratedReportData, uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
      context.contentResolver.openOutputStream(uri)?.use { out ->
        writeCsv(report, out)
      } ?: error("Cannot open output stream for CSV.")
    }
  }

  fun createShareIntent(file: File, mimeType: String, title: String): Intent {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, title)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(shareIntent, "Share $title")
  }

  private fun writeCsv(report: GeneratedReportData, outputStream: OutputStream) {
    val sb = StringBuilder()
    sb.appendLine(csvRow(listOf(report.churchName, report.title, report.dateRangeLabel)))
    if (report.summaryCards.isNotEmpty()) {
      sb.appendLine(csvRow(report.summaryCards.map { "${it.first}: ${it.second}" }))
    }
    sb.appendLine()
    sb.appendLine(csvRow(report.headers))
    report.rows.forEach { row ->
      sb.appendLine(csvRow(row))
    }
    outputStream.write(sb.toString().toByteArray(Charsets.UTF_8))
  }

  private fun csvRow(cells: List<String>): String {
    return cells.joinToString(",") { cell ->
      val escaped = cell.replace("\"", "\"\"")
      if (escaped.contains(',') || escaped.contains('"') || escaped.contains('\n')) {
        "\"$escaped\""
      } else {
        escaped
      }
    }
  }

  private fun writePdf(report: GeneratedReportData, outputStream: OutputStream) {
    val nativeResult = runCatching { writeNativePdf(report, outputStream) }
    if (nativeResult.isFailure) {
      writeFallbackPdf(report, outputStream)
    }
  }

  private fun writeNativePdf(report: GeneratedReportData, outputStream: OutputStream) {
    val pageWidth = 595 // A4 width in pt
    val pageHeight = 842 // A4 height in pt
    val margin = 36f
    val contentWidth = pageWidth - margin * 2

    val navyPaint = Paint().apply { color = Color.rgb(13, 27, 62) }
    val goldPaint = Paint().apply {
      color = Color.rgb(201, 162, 39)
      strokeWidth = 2.5f
    }
    val lightBgPaint = Paint().apply { color = Color.rgb(244, 246, 251) }
    val stripePaint = Paint().apply { color = Color.rgb(249, 250, 253) }
    val borderPaint = Paint().apply {
      color = Color.rgb(220, 226, 236)
      strokeWidth = 0.7f
    }
    val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 17f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(218, 226, 245)
      textSize = 9.5f
    }
    val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(13, 27, 62)
      textSize = 13f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(32, 38, 52)
      textSize = 8.8f
    }
    val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(13, 27, 62)
      textSize = 8.8f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(100, 112, 134)
      textSize = 8f
    }

    val pdf = PdfDocument()
    try {
      var pageNumber = 1
      var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
      var canvas = page.canvas

      fun drawPageHeader() {
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 76f, navyPaint)
        canvas.drawLine(0f, 76f, pageWidth.toFloat(), 76f, goldPaint)
        canvas.drawText(report.churchName.ifBlank { "ChurchDesk" }, margin, 30f, headerTitlePaint)
        val sub = listOf(report.churchAddress, report.title, report.dateRangeLabel)
          .filter { it.isNotBlank() }
          .joinToString("  •  ")
        canvas.drawText(sub.take(92), margin, 52f, headerSubPaint)
      }

      fun drawPageFooter() {
        val generatedAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        canvas.drawLine(margin, pageHeight - 36f, pageWidth - margin, pageHeight - 36f, borderPaint)
        canvas.drawText("ChurchDesk Offline Report • Generated $generatedAt", margin, pageHeight - 20f, mutedPaint)
        canvas.drawText("Page $pageNumber", pageWidth - margin - 36f, pageHeight - 20f, mutedPaint)
      }

      drawPageHeader()
      var y = 100f

      canvas.drawText(report.title, margin, y, sectionTitlePaint)
      y += 15f
      canvas.drawText(report.subtitle, margin, y, mutedPaint)
      y += 18f

      // Summary boxes
      if (report.summaryCards.isNotEmpty()) {
        val cols = report.summaryCards.size.coerceAtMost(4)
        val cardW = (contentWidth - (cols - 1) * 8f) / cols
        report.summaryCards.take(4).forEachIndexed { idx, (label, value) ->
          val x = margin + idx * (cardW + 8f)
          canvas.drawRect(x, y, x + cardW, y + 42f, lightBgPaint)
          canvas.drawText(label.take(22), x + 8f, y + 15f, mutedPaint)
          canvas.drawText(value.take(20), x + 8f, y + 32f, bodyBoldPaint)
        }
        y += 58f
      }

      // Table headers
      val colCount = report.headers.size.coerceAtLeast(1)
      val colWidth = contentWidth / colCount

      fun drawTableHeader() {
        canvas.drawRect(margin, y, margin + contentWidth, y + 22f, navyPaint)
        val whiteBold = Paint(bodyBoldPaint).apply { color = Color.WHITE }
        report.headers.forEachIndexed { idx, h ->
          canvas.drawText(truncateText(h, colWidth - 8f, whiteBold), margin + idx * colWidth + 4f, y + 14.5f, whiteBold)
        }
        y += 22f
      }

      drawTableHeader()

      if (report.rows.isEmpty()) {
        y += 24f
        canvas.drawText("No records matched the selected filter criteria.", margin + 6f, y, mutedPaint)
      } else {
        report.rows.forEachIndexed { rowIdx, row ->
          if (y > pageHeight - 62f) {
            drawPageFooter()
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            drawPageHeader()
            y = 96f
            drawTableHeader()
          }
          if (rowIdx % 2 == 1) {
            canvas.drawRect(margin, y, margin + contentWidth, y + 20f, stripePaint)
          }
          row.take(colCount).forEachIndexed { idx, cell ->
            canvas.drawText(truncateText(cell, colWidth - 8f, bodyPaint), margin + idx * colWidth + 4f, y + 13.5f, bodyPaint)
          }
          canvas.drawLine(margin, y + 20f, margin + contentWidth, y + 20f, borderPaint)
          y += 20f
        }
      }

      drawPageFooter()
      pdf.finishPage(page)
      pdf.writeTo(outputStream)
    } finally {
      runCatching { pdf.close() }
    }
  }

  private fun writeFallbackPdf(report: GeneratedReportData, outputStream: OutputStream) {
    val lines = buildList {
      add(report.churchName.ifBlank { "ChurchDesk" })
      add("${report.title} | ${report.dateRangeLabel}")
      if (report.subtitle.isNotBlank()) add(report.subtitle)
      if (report.summaryCards.isNotEmpty()) {
        add(report.summaryCards.joinToString(" | ") { "${it.first}: ${it.second}" })
      }
      add(report.headers.joinToString(" | "))
      if (report.rows.isEmpty()) {
        add("No records matched the selected filter criteria.")
      } else {
        report.rows.forEach { row -> add(row.joinToString(" | ")) }
      }
    }

    val contentStream = buildString {
      append("BT\n/F1 10 Tf\n40 790 Td\n14 TL\n")
      lines.take(48).forEachIndexed { idx, line ->
        val safe = line
          .replace("\\", "\\\\")
          .replace("(", "\\(")
          .replace(")", "\\)")
          .replace(Regex("[^\\x20-\\x7E]"), "?")
        if (idx > 0) append("T* ")
        append("(${safe.take(95)}) Tj\n")
      }
      append("ET")
    }
    val streamBytes = contentStream.toByteArray(Charsets.US_ASCII)

    val objects = listOf(
      "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
      "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
      "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n",
      "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
      "5 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n$contentStream\nendstream\nendobj\n",
    )

    val pdfBuilder = StringBuilder("%PDF-1.4\n")
    val offsets = mutableListOf<Int>()
    for (obj in objects) {
      offsets.add(pdfBuilder.length)
      pdfBuilder.append(obj)
    }
    val xrefOffset = pdfBuilder.length
    pdfBuilder.append("xref\n0 ${objects.size + 1}\n")
    pdfBuilder.append("0000000000 65535 f \n")
    for (offset in offsets) {
      pdfBuilder.append(String.format(Locale.US, "%010d 00000 n \n", offset))
    }
    pdfBuilder.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")
    outputStream.write(pdfBuilder.toString().toByteArray(Charsets.US_ASCII))
  }

  private fun truncateText(text: String, maxWidth: Float, paint: Paint): String {
    if (paint.measureText(text) <= maxWidth) return text
    var end = text.length
    while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
      end--
    }
    return text.substring(0, end) + "…"
  }

  private fun sanitizeFilename(name: String): String {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    val slug = name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "report" }
    return "${slug}_$stamp"
  }
}
