package com.example.core

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

val JAKARTA_ZONE: ZoneId = ZoneId.of("Asia/Jakarta")
val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")

private val idMonthsFull = arrayOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
)

private val idMonthsShort = arrayOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
    "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
)

data class MoneyAmount(
    val amountMinor: Long,
    val scale: Int = 0
)

fun currentJakartaDate(): LocalDate = LocalDate.now(JAKARTA_ZONE)

fun currentJakartaYearMonth(): YearMonth = YearMonth.now(JAKARTA_ZONE)

fun currentIsoDate(): String = currentJakartaDate().toString()

fun currentYearMonthIso(): String = currentJakartaYearMonth().toString()

fun formatMonthFullId(yearMonth: YearMonth): String =
    "${idMonthsFull[yearMonth.monthValue - 1]} ${yearMonth.year}"

fun formatMonthFullId(isoYm: String): String {
    return runCatching { formatMonthFullId(YearMonth.parse(isoYm.take(7))) }.getOrDefault(isoYm)
}

fun formatMonthShortId(yearMonth: YearMonth): String =
    idMonthsShort[yearMonth.monthValue - 1]

fun formatMonthShortYearId(yearMonth: YearMonth): String =
    "${idMonthsShort[yearMonth.monthValue - 1]} '${(yearMonth.year % 100).toString().padStart(2, '0')}"

fun formatDateId(isoDate: String): String {
    return runCatching {
        val d = LocalDate.parse(isoDate.take(10))
        "${d.dayOfMonth} ${idMonthsShort[d.monthValue - 1]} ${d.year}"
    }.getOrDefault(isoDate)
}

fun formatDateShortId(isoDate: String): String {
    return runCatching {
        val d = LocalDate.parse(isoDate.take(10))
        "${d.dayOfMonth} ${idMonthsShort[d.monthValue - 1]}"
    }.getOrDefault(isoDate)
}

fun formatTimeHHmm(epochMillis: Long): String {
    return Instant.ofEpochMilli(epochMillis)
        .atZone(JAKARTA_ZONE)
        .format(DateTimeFormatter.ofPattern("HH:mm"))
}

fun formatRupiah(amountMinor: Long, showPlusSign: Boolean = false): String {
    val nf = NumberFormat.getIntegerInstance(ID_LOCALE)
    val absFormatted = nf.format(abs(amountMinor))
    return when {
        amountMinor < 0 -> "-Rp$absFormatted"
        showPlusSign && amountMinor > 0 -> "+Rp$absFormatted"
        else -> "Rp$absFormatted"
    }
}

fun formatRupiahCompact(amountMinor: Long): String {
    val absVal = abs(amountMinor).toDouble()
    val sign = if (amountMinor < 0) "-" else ""
    return when {
        absVal >= 1_000_000_000.0 -> {
            val v = absVal / 1_000_000_000.0
            "${sign}Rp${trimDecimalId(v, 2)} M"
        }
        absVal >= 1_000_000.0 -> {
            val v = absVal / 1_000_000.0
            val decimals = if (v >= 100) 0 else if (v % 1.0 == 0.0) 0 else 1
            "${sign}Rp${trimDecimalId(v, decimals)} jt"
        }
        absVal >= 1_000.0 -> {
            val v = absVal / 1_000.0
            "${sign}Rp${trimDecimalId(v, 0)} rb"
        }
        else -> "${sign}Rp${amountMinor.let { abs(it) }}"
    }
}

fun formatCurrency(amountMinor: Long, currency: String, scale: Int = 0): String {
    if (currency.equals("IDR", ignoreCase = true) && scale == 0) return formatRupiah(amountMinor)
    val divisor = Math.pow(10.0, scale.toDouble())
    val value = amountMinor / divisor
    val nf = NumberFormat.getNumberInstance(ID_LOCALE).apply {
        minimumFractionDigits = if (scale > 2) 2 else scale
        maximumFractionDigits = scale.coerceAtMost(6)
    }
    return when (currency.uppercase()) {
        "USD" -> "$${nf.format(value)}"
        "SGD" -> "S$${nf.format(value)}"
        "EUR" -> "€${nf.format(value)}"
        else -> "${nf.format(value)} ${currency.uppercase()}"
    }
}

private fun trimDecimalId(value: Double, maxDecimals: Int): String {
    val fmt = String.format(Locale.US, "%.${maxDecimals}f", value)
        .trimEnd('0')
        .trimEnd('.')
    return fmt.replace('.', ',')
}

fun formatPercentId(percent: Double?, decimals: Int = 1): String {
    if (percent == null || percent.isNaN() || percent.isInfinite()) return "—"
    val fmt = String.format(Locale.US, "%.${decimals}f", percent).replace('.', ',')
    return "$fmt%"
}

fun formatBpsToPercent(bps: Int): String = formatPercentId(bps / 100.0, 2)

fun parseIndonesianNumberToMinor(raw: String): Long? {
    var cleaned = raw.trim()
        .replace("Rp", "", ignoreCase = true)
        .replace("IDR", "", ignoreCase = true)
        .replace(" ", "")
    if (cleaned.isEmpty()) return null
    val isNegative = cleaned.startsWith("-") || cleaned.endsWith("DB", ignoreCase = true) ||
        (cleaned.startsWith("(") && cleaned.endsWith(")"))
    cleaned = cleaned.replace("DB", "", ignoreCase = true)
        .replace("CR", "", ignoreCase = true)
        .replace("(", "").replace(")", "")
        .replace("+", "").replace("-", "")
    if (cleaned.isEmpty()) return null

    // Handle Indonesian format 1.234.567,89 or 1.234.567
    val integerPart = when {
        cleaned.contains(',') && cleaned.contains('.') -> {
            if (cleaned.lastIndexOf(',') > cleaned.lastIndexOf('.')) {
                // 1.234.567,89
                cleaned.substringBeforeLast(',').replace(".", "")
            } else {
                // 1,234,567.89
                cleaned.substringBeforeLast('.').replace(",", "")
            }
        }
        cleaned.contains(',') -> {
            val after = cleaned.substringAfterLast(',')
            if (after.length == 3 && cleaned.count { it == ',' } >= 1) cleaned.replace(",", "")
            else cleaned.substringBeforeLast(',').replace(",", "")
        }
        cleaned.contains('.') -> {
            val after = cleaned.substringAfterLast('.')
            if (after.length == 3) cleaned.replace(".", "")
            else cleaned.substringBeforeLast('.').replace(".", "")
        }
        else -> cleaned
    }
    val parsed = integerPart.toLongOrNull() ?: return null
    return if (isNegative) -parsed else parsed
}

/**
 * Largest-remainder rounding so child percentages always sum EXACTLY to parentTotalPct (in integer tenths).
 */
fun largestRemainderPercents(values: List<Long>, parentTotalMinor: Long, targetSumTenths: Int): List<Double> {
    if (values.isEmpty() || parentTotalMinor <= 0L || targetSumTenths <= 0) {
        return values.map { 0.0 }
    }
    val exact = values.map { v ->
        if (v <= 0L) 0.0 else (v.toDouble() / parentTotalMinor.toDouble()) * targetSumTenths.toDouble()
    }
    val floored = exact.map { floor(it).toInt() }.toMutableList()
    var remainder = targetSumTenths - floored.sum()
    val order = exact.indices.sortedByDescending { i -> exact[i] - floored[i] }
    var idx = 0
    while (remainder > 0 && idx < order.size) {
        floored[order[idx]] += 1
        remainder -= 1
        idx += 1
    }
    return floored.map { it / 10.0 }
}

fun largestRemainderPercentsFromTotal(values: List<Long>, parentPercent: Double): List<Double> {
    val total = values.sum().coerceAtLeast(0L)
    if (total == 0L) return values.map { 0.0 }
    val targetTenths = (parentPercent * 10.0).roundToLong().toInt()
    return largestRemainderPercents(values, total, targetTenths)
}

/**
 * Redacts PII (account numbers, NIK, Indonesian phone numbers, emails) before any AI prompt leaves device.
 */
fun redactPii(text: String): String {
    var out = text
    // Email
    out = out.replace(Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}"), "[EMAIL]")
    // NIK (16 digits)
    out = out.replace(Regex("\\b\\d{16}\\b"), "[NIK]")
    // Indonesian phone numbers
    out = out.replace(Regex("(\\+62|62|0)8[1-9][0-9\\-\\s]{7,12}"), "[NO_HP]")
    // Bank account numbers (9 to 15 consecutive digits)
    out = out.replace(Regex("\\b\\d{9,15}\\b"), "[NO_REK]")
    return out
}

fun monthLabelList(months: List<YearMonth>): List<String> = months.map { formatMonthShortId(it) }
