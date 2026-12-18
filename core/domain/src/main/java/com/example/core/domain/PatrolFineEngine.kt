package com.example.core.domain

import com.example.core.model.BillType
import com.example.core.model.Election
import com.example.core.model.FifthWeekPolicy
import com.example.core.model.FundNames
import com.example.core.model.Nomination
import com.example.core.model.PatrolAttendanceStatus
import com.example.core.model.PatrolSchedule
import com.example.core.model.Payment
import com.example.core.model.PaymentStatus
import com.example.core.model.Resident
import java.util.UUID

sealed interface FineEvaluationResult {
    data object NoFine : FineEvaluationResult
    data class IssueFine(
        val payment: Payment,
        val isDeferredFifthWeek: Boolean
    ) : FineEvaluationResult
}

object PatrolFineEngine {

    /**
     * Denda Ronda hanya terbit otomatis ketika warga ditandai 'Alpha' atau 'Izin' di Jadwal Ronda,
     * serta mematuhi 4 kebijakan bulan 5 minggu dan jatuh tempo tanggal 1 bulan berikutnya (+2 bulan untuk Minggu ke-5).
     */
    fun evaluateFineForAttendance(
        resident: Resident,
        schedule: PatrolSchedule,
        attendance: PatrolAttendanceStatus,
        policy: FifthWeekPolicy,
        fineAmount: Long,
        existingPayments: List<Payment>,
        isReplacedByVolunteer: Boolean = false
    ): FineEvaluationResult {
        if (resident.exemptFromPatrol) return FineEvaluationResult.NoFine
        if (isReplacedByVolunteer) return FineEvaluationResult.NoFine
        if (attendance != PatrolAttendanceStatus.ALPHA && attendance != PatrolAttendanceStatus.IZIN) {
            return FineEvaluationResult.NoFine
        }

        val scheduleYm = CurrencyAndDateUtils.extractYearMonth(schedule.date)
        val isFifthWeek = schedule.weekOfMonth >= 5

        if (policy == FifthWeekPolicy.FIFTH_WEEK_EXEMPT && isFifthWeek) {
            return FineEvaluationResult.NoFine
        }

        if (policy == FifthWeekPolicy.MAX_ONE_FINE_PER_MONTH) {
            val alreadyFinedThisMonth = existingPayments.any {
                it.residentId == resident.id &&
                    it.type == BillType.FINE.raw &&
                    it.period == scheduleYm &&
                    it.notes.contains("Ronda", ignoreCase = true)
            }
            if (alreadyFinedThisMonth) return FineEvaluationResult.NoFine
        }

        val isDeferred = policy == FifthWeekPolicy.DEFER_AND_WAIVE_IF_ATTENDED && isFifthWeek
        val dueMonthOffset = if (isDeferred) 2 else 1
        val dueYm = CurrencyAndDateUtils.addMonthsToYearMonth(scheduleYm, dueMonthOffset)
        val dueDate = "$dueYm-01"

        val statusNote = if (isDeferred) {
            "Ditangguhkan (Minggu ke-5, jatuh tempo $dueDate - bebas jika hadir ronda berikutnya)"
        } else {
            "Denda Ronda (${attendance.label}) jadwal ${schedule.date}, jatuh tempo $dueDate"
        }

        val finePayment = Payment(
            id = "fine-ronda-${schedule.id}-${resident.id}",
            residentId = resident.id,
            residentName = resident.name,
            title = "Denda Ronda (${schedule.date})",
            period = scheduleYm,
            paymentDate = dueDate,
            amount = fineAmount,
            expectedAmount = fineAmount,
            type = BillType.FINE.raw,
            targetFund = FundNames.DANA_PUNISHMENT,
            status = PaymentStatus.BELUM_DIVALIDASI,
            method = "Tagihan Denda",
            notes = statusNote
        )

        return FineEvaluationResult.IssueFine(
            payment = finePayment,
            isDeferredFifthWeek = isDeferred
        )
    }

    /**
     * Membebaskan denda minggu ke-5 yang ditangguhkan apabila warga hadir di jadwal ronda berikutnya.
     */
    fun findWaivableDeferredFines(
        residentId: String,
        attendedScheduleDate: String,
        existingPayments: List<Payment>
    ): List<Payment> = existingPayments.filter {
        it.residentId == residentId &&
            it.type == BillType.FINE.raw &&
            it.status == PaymentStatus.BELUM_DIVALIDASI &&
            it.notes.contains("Ditangguhkan", ignoreCase = true) &&
            it.paymentDate >= attendedScheduleDate
    }

    /**
     * Denda Tolak Pencalonan: Hanya terbit otomatis ketika kandidat menolak pencalonan pada Pemilu.
     */
    fun createNominationRejectionFine(
        nomination: Nomination,
        election: Election,
        fineAmount: Long,
        todayDate: String
    ): Payment {
        val ym = CurrencyAndDateUtils.extractYearMonth(todayDate)
        return Payment(
            id = "fine-pemilu-${nomination.id}-${UUID.randomUUID().toString().take(6)}",
            residentId = nomination.residentId,
            residentName = nomination.residentName,
            title = "Denda Tolak Pencalonan (${nomination.position})",
            period = ym,
            paymentDate = todayDate,
            amount = fineAmount,
            expectedAmount = fineAmount,
            type = BillType.FINE.raw,
            targetFund = FundNames.DANA_PUNISHMENT,
            status = PaymentStatus.BELUM_DIVALIDASI,
            method = "Tagihan Denda",
            notes = "Penolakan pencalonan ${election.title} jabatan ${nomination.position}"
        )
    }
}
