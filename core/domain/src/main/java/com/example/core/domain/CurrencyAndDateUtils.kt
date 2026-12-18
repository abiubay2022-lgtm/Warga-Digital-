package com.example.core.domain

import java.text.NumberFormat
import java.util.Locale

object CurrencyAndDateUtils {
    private val indonesianLocale: Locale = Locale.forLanguageTag("id-ID")

    private val monthNamesId = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    fun formatRupiah(amount: Long): String {
        val nf = NumberFormat.getNumberInstance(indonesianLocale)
        return "Rp ${nf.format(amount)}"
    }

    fun extractYearMonth(dateOrPeriod: String): String {
        val trimmed = dateOrPeriod.trim()
        return when {
            trimmed.length >= 7 -> trimmed.substring(0, 7)
            else -> trimmed
        }
    }

    fun monthNameId(month1To12: Int): String =
        monthNamesId.getOrElse(month1To12 - 1) { "Bulan" }

    /**
     * Format wajib Rekap Iuran Warga:
     * Jimpitan <NamaBulan>'<2DigitTahun> (contoh: Jimpitan Oktober'26)
     */
    fun formatJimpitanMonthlyDescription(yearMonth: String): String {
        val ym = extractYearMonth(yearMonth)
        val parts = ym.split("-")
        if (parts.size < 2) return "Jimpitan $ym"
        val year2 = parts[0].takeLast(2)
        val monthNum = parts[1].toIntOrNull() ?: 1
        return "Jimpitan ${monthNameId(monthNum)}'$year2"
    }

    fun formatPeriodLabel(yearMonth: String): String {
        val ym = extractYearMonth(yearMonth)
        val parts = ym.split("-")
        if (parts.size < 2) return ym
        val monthNum = parts[1].toIntOrNull() ?: 1
        return "${monthNameId(monthNum)} ${parts[0]}"
    }

    fun addMonthsToYearMonth(yearMonth: String, deltaMonths: Int): String {
        val parts = extractYearMonth(yearMonth).split("-")
        if (parts.size < 2) return yearMonth
        val y = parts[0].toIntOrNull() ?: 2026
        val m = parts[1].toIntOrNull() ?: 1
        val total = y * 12 + (m - 1) + deltaMonths
        val newY = total / 12
        val newM = (total % 12) + 1
        return "%04d-%02d".format(newY, newM)
    }
}
