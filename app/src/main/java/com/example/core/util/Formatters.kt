package com.example.core.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

object Formatters {
  fun formatCurrency(amountMinor: Long, symbol: String = "₦"): String {
    val major = amountMinor / 100.0
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
      minimumFractionDigits = 2
      maximumFractionDigits = 2
    }
    val sign = if (major < 0) "-" else ""
    return "$sign$symbol${nf.format(kotlin.math.abs(major))}"
  }

  fun parseAmountToMinor(input: String): Long? {
    val cleaned = input.replace(",", "").trim()
    if (cleaned.isEmpty()) return null
    val value = cleaned.toDoubleOrNull() ?: return null
    if (value < 0) return null
    return kotlin.math.round(value * 100.0).toLong()
  }

  fun formatMinorToEditable(amountMinor: Long): String {
    val major = amountMinor / 100.0
    return if (amountMinor % 100L == 0L) {
      (amountMinor / 100L).toString()
    } else {
      String.format(Locale.US, "%.2f", major)
    }
  }

  fun formatDate(millis: Long, pattern: String = "dd MMM yyyy"): String {
    return runCatching {
      SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
    }.getOrElse {
      SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))
    }
  }

  fun formatDateTime(millis: Long, pattern: String = "dd MMM yyyy"): String {
    return runCatching {
      SimpleDateFormat("$pattern • hh:mm a", Locale.getDefault()).format(Date(millis))
    }.getOrElse {
      SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(Date(millis))
    }
  }

  fun startOfDay(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
      timeInMillis = millis
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
  }

  fun endOfDay(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
      timeInMillis = millis
      set(Calendar.HOUR_OF_DAY, 23)
      set(Calendar.MINUTE, 59)
      set(Calendar.SECOND, 59)
      set(Calendar.MILLISECOND, 999)
    }
    return cal.timeInMillis
  }

  fun startOfMonth(millis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance().apply {
      timeInMillis = millis
      set(Calendar.DAY_OF_MONTH, 1)
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
  }

  fun startOfWeek(millis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance().apply {
      timeInMillis = millis
      set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
  }

  fun isSameMonthAndDay(dobMillis: Long, referenceMillis: Long = System.currentTimeMillis()): Boolean {
    val dob = Calendar.getInstance().apply { timeInMillis = dobMillis }
    val ref = Calendar.getInstance().apply { timeInMillis = referenceMillis }
    return dob.get(Calendar.MONTH) == ref.get(Calendar.MONTH) &&
      dob.get(Calendar.DAY_OF_MONTH) == ref.get(Calendar.DAY_OF_MONTH)
  }

  /**
   * Copies a user-picked image URI (from Android Photo Picker) into app-internal filesDir/media/
   * so it remains accessible offline across restarts and can be bundled in backups.
   */
  fun copyUriToInternalMedia(context: Context, sourceUri: Uri, prefix: String = "img"): String? {
    return runCatching {
      val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
      val file = File(mediaDir, "${prefix}_${UUID.randomUUID()}.jpg")
      context.contentResolver.openInputStream(sourceUri)?.use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
      } ?: return null
      file.absolutePath
    }.getOrNull()
  }
}
