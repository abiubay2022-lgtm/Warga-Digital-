package com.example.core.domain

import com.example.core.model.JimpitanEntryMode

data class JimpitanWindowStatus(
    val isDirectInputAllowed: Boolean,
    val recommendedMode: JimpitanEntryMode,
    val reasonMessage: String
)

object JimpitanWindowValidator {

    /**
     * Petugas hanya dapat menginput Jimpitan langsung pada hari-H jadwal ronda berjalan
     * sampai toleransi H+1 dini hari hingga Subuh (pukul 05:30).
     * Di luar waktu tersebut wajib masuk lewat menu Input Susulan.
     */
    fun validateDirectInputWindow(
        scheduleDate: String, // YYYY-MM-DD
        currentDate: String,  // YYYY-MM-DD
        currentHour: Int,
        currentMinute: Int,
        deadlineHour: Int = 5,
        deadlineMinute: Int = 30
    ): JimpitanWindowStatus {
        if (scheduleDate.isBlank() || currentDate.isBlank()) {
            return JimpitanWindowStatus(
                isDirectInputAllowed = false,
                recommendedMode = JimpitanEntryMode.SUSULAN,
                reasonMessage = "Jadwal ronda tidak valid. Gunakan Input Susulan."
            )
        }

        val nextDay = addDays(scheduleDate, 1)
        if (currentDate == scheduleDate) {
            return JimpitanWindowStatus(
                isDirectInputAllowed = true,
                recommendedMode = JimpitanEntryMode.DIRECT,
                reasonMessage = "Input langsung aktif untuk jadwal hari ini ($scheduleDate)."
            )
        }

        if (currentDate == nextDay) {
            val currentTotalMin = currentHour * 60 + currentMinute
            val deadlineTotalMin = deadlineHour * 60 + deadlineMinute
            return if (currentTotalMin <= deadlineTotalMin) {
                JimpitanWindowStatus(
                    isDirectInputAllowed = true,
                    recommendedMode = JimpitanEntryMode.DIRECT,
                    reasonMessage = "Dalam batas toleransi Subuh H+1 (hingga %02d:%02d WIB).".format(deadlineHour, deadlineMinute)
                )
            } else {
                JimpitanWindowStatus(
                    isDirectInputAllowed = false,
                    recommendedMode = JimpitanEntryMode.SUSULAN,
                    reasonMessage = "Batas waktu H+1 pukul %02d:%02d WIB telah lewat. Wajib melalui Input Susulan.".format(deadlineHour, deadlineMinute)
                )
            }
        }

        return JimpitanWindowStatus(
            isDirectInputAllowed = false,
            recommendedMode = JimpitanEntryMode.SUSULAN,
            reasonMessage = "Di luar hari-H jadwal ronda ($scheduleDate). Silakan gunakan tab Input Susulan."
        )
    }

    internal fun addDays(dateStr: String, days: Int): String {
        val parts = dateStr.split("-")
        if (parts.size != 3) return dateStr
        val y = parts[0].toIntOrNull() ?: return dateStr
        val m = parts[1].toIntOrNull() ?: return dateStr
        val d = parts[2].toIntOrNull() ?: return dateStr

        val daysInMonth = when (m) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if ((y % 4 == 0 && y % 100 != 0) || y % 400 == 0) 29 else 28
            else -> 30
        }
        var ny = y
        var nm = m
        var nd = d + days
        if (nd > daysInMonth) {
            nd -= daysInMonth
            nm += 1
            if (nm > 12) {
                nm = 1
                ny += 1
            }
        }
        return "%04d-%02d-%02d".format(ny, nm, nd)
    }
}
