package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

object FormatUtils {
    private val idLocale = Locale("id", "ID")
    private val numberFormat = NumberFormat.getNumberInstance(idLocale).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
        isGroupingUsed = true
    }

    val bulanMap: LinkedHashMap<String, String> = linkedMapOf(
        "01" to "JANUARI",
        "02" to "FEBRUARI",
        "03" to "MARET",
        "04" to "APRIL",
        "05" to "MEI",
        "06" to "JUNI",
        "07" to "JULI",
        "08" to "AGUSTUS",
        "09" to "SEPTEMBER",
        "10" to "OKTOBER",
        "11" to "NOVEMBER",
        "12" to "DESEMBER"
    )

    private val bulanTitle = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    private val hariNames = listOf(
        "Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"
    )

    fun formatRp(value: Double): String {
        val safe = if (value.isNaN() || value.isInfinite()) 0L else value.roundToLong()
        return numberFormat.format(safe)
    }

    fun formatRp(value: Long): String = numberFormat.format(value)

    fun formatRpWithPrefix(value: Double): String {
        return if (value < 0) "-Rp ${formatRp(-value)}" else "Rp ${formatRp(value)}"
    }

    fun terbilang(nInput: Double): String = terbilang(nInput.toLong())

    fun terbilang(nInput: Long): String {
        if (nInput <= 0L) return "Nol Rupiah"
        val words = arrayOf(
            "", "Satu", "Dua", "Tiga", "Empat", "Lima",
            "Enam", "Tujuh", "Delapan", "Sembilan", "Sepuluh", "Sebelas"
        )
        fun cv(x: Long): String {
            return when {
                x == 0L -> ""
                x < 12L -> " " + words[x.toInt()]
                x < 20L -> cv(x - 10L) + " Belas"
                x < 100L -> cv(x / 10L) + " Puluh" + cv(x % 10L)
                x < 200L -> " Seratus" + cv(x - 100L)
                x < 1000L -> cv(x / 100L) + " Ratus" + cv(x % 100L)
                x < 2000L -> " Seribu" + cv(x - 1000L)
                x < 1_000_000L -> cv(x / 1000L) + " Ribu" + cv(x % 1000L)
                x < 1_000_000_000L -> cv(x / 1_000_000L) + " Juta" + cv(x % 1_000_000L)
                x < 1_000_000_000_000L -> cv(x / 1_000_000_000L) + " Miliar" + cv(x % 1_000_000_000L)
                else -> cv(x / 1_000_000_000_000L) + " Triliun" + cv(x % 1_000_000_000_000L)
            }
        }
        return cv(nInput).trim().replace(Regex("\\s+"), " ") + " Rupiah"
    }

    fun todayIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun currentDateTimeStr(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        return sdf.format(Date())
    }

    fun parseDateToIso(dateStr: String): String {
        val s = dateStr.trim()
        if (s.isEmpty()) return todayIso()
        val isoRegex = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2}).*""")
        isoRegex.matchEntire(s)?.let { m ->
            val y = m.groupValues[1]
            val mo = m.groupValues[2].padStart(2, '0')
            val d = m.groupValues[3].padStart(2, '0')
            return "$y-$mo-$d"
        }
        val dmyRegex = Regex("""^(\d{1,2})[-/](\d{1,2})[-/](\d{4})$""")
        dmyRegex.matchEntire(s)?.let { m ->
            val d = m.groupValues[1].padStart(2, '0')
            val mo = m.groupValues[2].padStart(2, '0')
            val y = m.groupValues[3]
            return "$y-$mo-$d"
        }
        return s
    }

    fun formatDateId(dateStr: String): String {
        val s = dateStr.trim()
        if (s.isEmpty()) return ""
        val iso = parseDateToIso(s)
        val parts = iso.split("-")
        return if (parts.size == 3 && parts[0].length == 4) {
            "${parts[2].padStart(2, '0')}/${parts[1].padStart(2, '0')}/${parts[0]}"
        } else s
    }

    fun formatTanggalIndo(dateStr: String): String {
        if (dateStr.isBlank()) return "-"
        val iso = parseDateToIso(dateStr)
        val parts = iso.split("-")
        if (parts.size != 3) return formatDateId(dateStr)
        val monthIndex = (parts[1].toIntOrNull() ?: 1) - 1
        val monthName = bulanTitle.getOrNull(monthIndex) ?: parts[1]
        val dayNum = parts[2].toIntOrNull() ?: return formatDateId(dateStr)
        return "$dayNum $monthName ${parts[0]}"
    }

    fun hariIndo(dateStr: String): String {
        if (dateStr.isBlank()) return ".........."
        val iso = parseDateToIso(dateStr)
        val parts = iso.split("-")
        if (parts.size != 3) return ".........."
        val y = parts[0].toIntOrNull() ?: return ".........."
        val m = (parts[1].toIntOrNull() ?: 1) - 1
        val d = parts[2].toIntOrNull() ?: return ".........."
        val cal = Calendar.getInstance().apply { set(y, m, d) }
        return hariNames.getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 1) { ".........." }
    }

    fun monthYearFromIso(dateStr: String): Pair<String, String> {
        if (dateStr.isBlank()) return "" to ""
        val iso = parseDateToIso(dateStr)
        val parts = iso.split("-")
        return if (parts.size >= 2) {
            parts[1].padStart(2, '0') to parts[0]
        } else "" to ""
    }

    fun isInPeriod(dateStr: String, monthFilter: String, yearFilter: String, legacyMonth: String = ""): Boolean {
        val (m, y) = monthYearFromIso(dateStr)
        val effectiveMonth = m.ifEmpty { legacyMonth.padStart(2, '0') }
        val effectiveYear = y.ifEmpty { yearFilter }
        val monthOk = monthFilter == "all" || effectiveMonth == monthFilter.padStart(2, '0')
        val yearOk = yearFilter.isBlank() || effectiveYear == yearFilter
        return monthOk && yearOk
    }

    fun formatKodeKegiatanDisplay(kode: String): String {
        val raw = kode.trim()
        if (raw.isEmpty()) return ""
        val parts = raw.removeSuffix(".").split('.', '-', '/').filter { it.isNotEmpty() }
        if (parts.isNotEmpty() && parts.all { it.length <= 2 && it.all(Char::isDigit) }) {
            return parts.joinToString(".") { it.padStart(2, '0') } + "."
        }
        return raw
    }

    fun namaBulanUpper(bulan: String): String {
        if (bulan == "all") return "SEMUA BULAN"
        return bulanMap[bulan.padStart(2, '0')] ?: bulan
    }

    fun namaBulanTitle(bulan: String): String {
        val idx = (bulan.toIntOrNull() ?: 1) - 1
        return bulanTitle.getOrElse(idx) { bulan }
    }

    fun generateSafeDocId(prefix: String): String {
        val cleanPrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)
        val shortUuid = UUID.randomUUID().toString().replace("-", "").take(12)
        return "${cleanPrefix}_${System.currentTimeMillis()}_$shortUuid"
    }

    fun daysInMonth(year: Int, month: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
