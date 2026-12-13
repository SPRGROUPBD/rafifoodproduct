package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.model.Customer
import com.example.model.DiscountSlab
import com.example.model.Order
import com.example.model.UserAccount
import com.example.model.UserRole
import java.io.ByteArrayOutputStream
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object Formatters {
  private val moneyFormat = DecimalFormat("#,##0.##")
  private val moneyFixedFormat = DecimalFormat("#,##0.00")

  private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

  fun toBengaliDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      if (ch in '0'..'9') {
        sb.append(bengaliDigits[ch - '0'])
      } else {
        sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun safeDouble(value: Any?, default: Double = 0.0): Double {
    return when (value) {
      is Number -> value.toDouble().let { if (it.isNaN() || it.isInfinite()) default else it }
      is String -> value.trim().replace(",", "").toDoubleOrNull()?.let {
        if (it.isNaN() || it.isInfinite()) default else it
      } ?: default
      else -> default
    }
  }

  fun safeInt(value: Any?, default: Int = 0): Int {
    return when (value) {
      is Number -> value.toInt()
      is String -> value.trim().replace(",", "").toDoubleOrNull()?.roundToInt() ?: default
      else -> default
    }
  }

  fun formatCurrency(amount: Double): String {
    val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
    return "৳${moneyFormat.format(safe)}"
  }

  fun formatCurrencyFixed(amount: Double): String {
    val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
    return "৳${moneyFixedFormat.format(safe)}"
  }

  fun formatBengaliCurrency(amount: Double): String {
    return toBengaliDigits(formatCurrencyFixed(amount))
  }

  fun formatPercent(value: Double): String {
    val safe = if (value.isNaN() || value.isInfinite()) 0.0 else value
    return String.format(Locale.US, "%.1f%%", safe)
  }

  fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

  fun nowTimestamp(): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

  fun currentMonthIso(): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

  fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

  fun normalizeDateYmd(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val trimmed = raw.trim()
    if (Regex("^\\d{4}-\\d{2}-\\d{2}.*").matches(trimmed)) {
      return trimmed.substring(0, 10)
    }
    if (Regex("^\\d{2}/\\d{2}/\\d{4}.*").matches(trimmed)) {
      val d = trimmed.substring(0, 2)
      val m = trimmed.substring(3, 5)
      val y = trimmed.substring(6, 10)
      return "$y-$m-$d"
    }
    if (Regex("^\\d{2}-\\d{2}-\\d{4}.*").matches(trimmed)) {
      val d = trimmed.substring(0, 2)
      val m = trimmed.substring(3, 5)
      val y = trimmed.substring(6, 10)
      return "$y-$m-$d"
    }
    val formats = listOf("yyyy-MM-dd'T'HH:mm:ss", "MMM dd, yyyy", "dd MMM yyyy")
    for (pattern in formats) {
      try {
        val parsed = SimpleDateFormat(pattern, Locale.US).parse(trimmed)
        if (parsed != null) return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed)
      } catch (_: Exception) {}
    }
    return trimmed
  }

  fun formatBengaliDate(raw: String?): String {
    val ymd = normalizeDateYmd(raw)
    if (ymd.length < 10) return toBengaliDigits(raw.orEmpty())
    val parts = ymd.split("-")
    if (parts.size != 3) return toBengaliDigits(ymd)
    val monthsBn =
      mapOf(
        "01" to "জানুয়ারি",
        "02" to "ফেব্রুয়ারি",
        "03" to "মার্চ",
        "04" to "এপ্রিল",
        "05" to "মে",
        "06" to "জুন",
        "07" to "জুলাই",
        "08" to "আগস্ট",
        "09" to "সেপ্টেম্বর",
        "10" to "অক্টোবর",
        "11" to "নভেম্বর",
        "12" to "ডিসেম্বর",
      )
    val mName = monthsBn[parts[1]] ?: toBengaliDigits(parts[1])
    return "${toBengaliDigits(parts[2])} $mName, ${toBengaliDigits(parts[0])}"
  }

  fun statusInBengali(status: String): String =
    when (status.trim().lowercase()) {
      "pending" -> "অপেক্ষমাণ"
      "accepted" -> "গৃহীত"
      "delivered" -> "ডেলিভারি সম্পন্ন"
      "cancelled" -> "বাতিল"
      else -> status
    }

  fun formatWeightLabel(rawInput: String): String {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return ""
    val lower = trimmed.lowercase()
    val numeric = lower.replace(Regex("[^0-9.]"), "").toDoubleOrNull()
    return when {
      numeric != null && (lower.contains("kg") || lower.contains("কেজি")) -> {
        val formatted = if (numeric % 1.0 == 0.0) numeric.toInt().toString() else numeric.toString()
        "${toBengaliDigits(formatted)} কেজি"
      }
      numeric != null && (lower.contains("gm") || lower.contains("g") || lower.contains("গ্রাম")) -> {
        val formatted = if (numeric % 1.0 == 0.0) numeric.toInt().toString() else numeric.toString()
        "${toBengaliDigits(formatted)} গ্রাম"
      }
      numeric != null && (lower.contains("ml") || lower.contains("মিলি")) -> {
        val formatted = if (numeric % 1.0 == 0.0) numeric.toInt().toString() else numeric.toString()
        "${toBengaliDigits(formatted)} মিলি"
      }
      numeric != null && (lower.contains("l") || lower.contains("লিটার")) -> {
        val formatted = if (numeric % 1.0 == 0.0) numeric.toInt().toString() else numeric.toString()
        "${toBengaliDigits(formatted)} লিটার"
      }
      numeric != null && trimmed.all { it.isDigit() || it == '.' } -> {
        if (numeric >= 1000) {
          val kg = numeric / 1000.0
          val formatted = if (kg % 1.0 == 0.0) kg.toInt().toString() else String.format(Locale.US, "%.2f", kg).trimEnd('0').trimEnd('.')
          "${toBengaliDigits(formatted)} কেজি"
        } else {
          val formatted = if (numeric % 1.0 == 0.0) numeric.toInt().toString() else numeric.toString()
          "${toBengaliDigits(formatted)} গ্রাম"
        }
      }
      else -> toBengaliDigits(trimmed)
    }
  }

  fun generateNextUserCode(role: UserRole, existingUsers: List<UserAccount>): String {
    val prefix = role.userCodePrefix
    val maxNum =
      existingUsers
        .mapNotNull { u ->
          if (u.userCode.startsWith(prefix)) {
            u.userCode.removePrefix(prefix).toIntOrNull()
          } else null
        }
        .maxOrNull() ?: 0
    return "$prefix${String.format(Locale.US, "%02d", maxNum + 1)}"
  }

  fun generateNextCustomerCode(role: String, existingCustomers: List<Customer>): String {
    val prefix =
      when (role.uppercase()) {
        "DEALER" -> "RFPD"
        "HOCKER" -> "RFPH"
        else -> "RFPR"
      }
    val maxNum =
      existingCustomers
        .mapNotNull { c ->
          if (c.userCode.startsWith(prefix)) {
            c.userCode.removePrefix(prefix).toIntOrNull()
          } else null
        }
        .maxOrNull() ?: 0
    return "$prefix${String.format(Locale.US, "%03d", maxNum + 1)}"
  }

  fun generateNextInvoiceNo(existingOrders: List<Order>): String {
    val ym = SimpleDateFormat("yyyyMM", Locale.US).format(Date())
    val prefix = "RFP$ym"
    val maxSeq =
      existingOrders
        .mapNotNull { o ->
          if (o.invoiceNo.startsWith(prefix)) {
            o.invoiceNo.removePrefix(prefix).toIntOrNull()
          } else null
        }
        .maxOrNull() ?: 0
    return "$prefix${String.format(Locale.US, "%02d", maxSeq + 1)}"
  }

  fun calculateSpecialDiscountPercent(
    grossTotal: Double,
    customer: Customer?,
    slabs: List<DiscountSlab>,
  ): Double {
    if (customer == null || !customer.isSpecialRetailer) return 0.0
    val matching =
      slabs
        .filter { grossTotal >= it.min && (it.max <= 0.0 || grossTotal <= it.max) }
        .maxByOrNull { it.min }
    return matching?.percent ?: 0.0
  }

  fun calculateSalaryPayoutFactor(achievementPct: Double): Double =
    when {
      achievementPct >= 80.0 -> 1.0
      achievementPct >= 70.0 -> 0.75
      achievementPct >= 60.0 -> 0.65
      achievementPct >= 50.0 -> 0.50
      else -> 0.0
    }

  fun isDateInRange(orderDate: String, fromDate: String, toDate: String): Boolean {
    val ymd = normalizeDateYmd(orderDate)
    if (ymd.isBlank()) return false
    val from = normalizeDateYmd(fromDate)
    val to = normalizeDateYmd(toDate)
    if (from.isNotBlank() && ymd < from) return false
    if (to.isNotBlank() && ymd > to) return false
    return true
  }

  fun isDateInMonth(orderDate: String, yearMonth: String): Boolean {
    val ymd = normalizeDateYmd(orderDate)
    return ymd.startsWith(yearMonth)
  }

  fun isDateInQuarter(orderDate: String, year: Int, quarter: Int): Boolean {
    val ymd = normalizeDateYmd(orderDate)
    if (ymd.length < 7) return false
    val y = ymd.substring(0, 4).toIntOrNull() ?: return false
    val m = ymd.substring(5, 7).toIntOrNull() ?: return false
    if (y != year) return false
    val q =
      when (m) {
        in 1..3 -> 1
        in 4..6 -> 2
        in 7..9 -> 3
        in 10..12 -> 4
        else -> 0
      }
    return q == quarter
  }

  fun escapeHtml(input: String?): String {
    if (input == null) return ""
    val sb = StringBuilder(input.length)
    for (c in input) {
      when (c) {
        '&' -> sb.append("&amp;")
        '<' -> sb.append("&lt;")
        '>' -> sb.append("&gt;")
        '"' -> sb.append("&quot;")
        '\'' -> sb.append("&#39;")
        else -> sb.append(c)
      }
    }
    return sb.toString()
  }

  fun escapeCsv(input: String?): String {
    val clean = (input ?: "").replace("\r", " ").replace("\n", " ")
    return if (clean.contains(",") || clean.contains("\"")) {
      "\"${clean.replace("\"", "\"\"")}\""
    } else {
      clean
    }
  }

  fun uriToBase64DataUri(context: Context, uri: Uri, maxDim: Int = 420): String? {
    return try {
      context.contentResolver.openInputStream(uri)?.use { stream ->
        val original = BitmapFactory.decodeStream(stream) ?: return null
        val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
        val scaled =
          if (ratio < 1f) {
            Bitmap.createScaledBitmap(
              original,
              (original.width * ratio).roundToInt().coerceAtLeast(1),
              (original.height * ratio).roundToInt().coerceAtLeast(1),
              true,
            )
          } else {
            original
          }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        "data:image/jpeg;base64,$b64"
      }
    } catch (_: Exception) {
      null
    }
  }
}
