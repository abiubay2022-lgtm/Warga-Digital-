package com.example.core.domain

import com.example.core.model.AllocationEffectiveMode
import com.example.core.model.BillType
import com.example.core.model.CustomFeeSplit
import com.example.core.model.FeeAllocationHistoryEntry
import com.example.core.model.FeeAllocationMode
import com.example.core.model.FeeAllocationSettings
import com.example.core.model.FifthWeekPolicy
import com.example.core.model.FundNames
import com.example.core.model.JimpitanEntry
import com.example.core.model.JimpitanEntryMode
import com.example.core.model.PatrolAttendanceStatus
import com.example.core.model.PatrolSchedule
import com.example.core.model.Payment
import com.example.core.model.PaymentStatus
import com.example.core.model.Resident
import com.example.core.model.ResidentFeeAllocationEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainEnginesTest {

    @Test
    fun `non-retroactive global fee allocation respects historical months and 1-month override`() {
        val settings = FeeAllocationSettings(
            allocationHistory = listOf(
                FeeAllocationHistoryEntry("2025-01", null, 40_000L, 40_000L, AllocationEffectiveMode.BERLAKU_KE_DEPAN),
                FeeAllocationHistoryEntry("2026-06", "2026-06", 60_000L, 50_000L, AllocationEffectiveMode.KHUSUS_SATU_BULAN),
                FeeAllocationHistoryEntry("2026-08", null, 50_000L, 70_000L, AllocationEffectiveMode.MULAI_BULAN_INI)
            )
        )

        val feb2026 = FundCalculationEngine.resolveFeeAllocationForDate("2026-02-15", settings)
        assertEquals(40_000L, feb2026.rtShare)
        assertEquals(40_000L, feb2026.gangShare)

        val jun2026 = FundCalculationEngine.resolveFeeAllocationForDate("2026-06-10", settings)
        assertEquals(60_000L, jun2026.rtShare)
        assertEquals(50_000L, jun2026.gangShare)

        // Juli 2026 otomatis kembali ke aturan sebelum override 1 bulan
        val jul2026 = FundCalculationEngine.resolveFeeAllocationForDate("2026-07-05", settings)
        assertEquals(40_000L, jul2026.rtShare)
        assertEquals(40_000L, jul2026.gangShare)

        val sep2026 = FundCalculationEngine.resolveFeeAllocationForDate("2026-09-01", settings)
        assertEquals(50_000L, sep2026.rtShare)
        assertEquals(70_000L, sep2026.gangShare)
    }

    @Test
    fun `block S6 and S16 default to Kas Gang Saja unless overridden per period`() {
        val residentS16 = Resident(
            id = "r1",
            name = "Budi Santoso",
            address = "Blok S16 No. 4",
            feeAllocationHistory = listOf(
                ResidentFeeAllocationEntry(
                    effectiveFrom = "2026-10",
                    effectiveUntil = "2026-10",
                    allocation = FeeAllocationMode.KAS_RT_DAN_GANG,
                    fallbackAllocation = FeeAllocationMode.KAS_GANG_SAJA,
                    mode = AllocationEffectiveMode.KHUSUS_SATU_BULAN
                )
            )
        )

        assertEquals(
            FeeAllocationMode.KAS_GANG_SAJA,
            FundCalculationEngine.getResidentFeeAllocation(residentS16, "2026-09-12")
        )
        assertEquals(
            FeeAllocationMode.KAS_RT_DAN_GANG,
            FundCalculationEngine.getResidentFeeAllocation(residentS16, "2026-10-12")
        )
        assertEquals(
            FeeAllocationMode.KAS_GANG_SAJA,
            FundCalculationEngine.getResidentFeeAllocation(residentS16, "2026-11-12")
        )
    }

    @Test
    fun `bill fine is excluded from incidental menu types`() {
        assertTrue(BillType.INCIDENTAL.isIncidentalMenuType)
        assertTrue(BillType.ONCE.isIncidentalMenuType)
        assertTrue(BillType.INSTALLMENT.isIncidentalMenuType)
        assertFalse(BillType.FINE.isIncidentalMenuType)
    }

    @Test
    fun `jimpitan window validator enforces H+1 05_30 deadline and formatJimpitanMonthlyDescription`() {
        assertTrue(
            JimpitanWindowValidator.validateDirectInputWindow(
                scheduleDate = "2026-10-31",
                currentDate = "2026-11-01",
                currentHour = 5,
                currentMinute = 30
            ).isDirectInputAllowed
        )
        assertFalse(
            JimpitanWindowValidator.validateDirectInputWindow(
                scheduleDate = "2026-10-31",
                currentDate = "2026-11-01",
                currentHour = 5,
                currentMinute = 31
            ).isDirectInputAllowed
        )
        assertEquals("Jimpitan Oktober'26", CurrencyAndDateUtils.formatJimpitanMonthlyDescription("2026-10"))
    }

    @Test
    fun `rekap iuran shows monthly_advance remark and real payer name`() {
        val resident = Resident(id = "r1", name = "Ahmad Fauzi", address = "Blok A1")
        val jimpitan = listOf(
            JimpitanEntry(
                id = "j1",
                date = "2026-10-05",
                residentId = "r1",
                residentName = "Ahmad Fauzi",
                amount = 10_000L,
                entryMode = JimpitanEntryMode.MONTHLY_ADVANCE,
                period = "2026-10"
            )
        )
        val rekap = FundCalculationEngine.buildRekapIuranRows(emptyList(), jimpitan, listOf(resident))
        assertEquals(1, rekap.size)
        assertEquals("Jimpitan Oktober'26", rekap.first().description)
        assertEquals("Sudah bayar di muka", rekap.first().remark)
        assertEquals("Ahmad Fauzi", FundCalculationEngine.resolveReceiptPayerName("Ahmad Fauzi", false, "monthly"))
    }

    @Test
    fun `patrol fine engine honors fifth week policies`() {
        val resident = Resident(id = "r1", name = "Dedi")
        val scheduleW5 = PatrolSchedule(id = "s5", date = "2026-10-30", weekOfMonth = 5)

        val exempt = PatrolFineEngine.evaluateFineForAttendance(
            resident, scheduleW5, PatrolAttendanceStatus.ALPHA,
            FifthWeekPolicy.FIFTH_WEEK_EXEMPT, 50_000L, emptyList()
        )
        assertTrue(exempt is FineEvaluationResult.NoFine)

        val deferred = PatrolFineEngine.evaluateFineForAttendance(
            resident, scheduleW5, PatrolAttendanceStatus.IZIN,
            FifthWeekPolicy.DEFER_AND_WAIVE_IF_ATTENDED, 50_000L, emptyList()
        )
        assertTrue(deferred is FineEvaluationResult.IssueFine)
        assertEquals("2026-12-01", (deferred as FineEvaluationResult.IssueFine).payment.paymentDate)
    }

    @Test
    fun `customFeeSplit overrides standard split`() {
        val payment = Payment(
            id = "p1",
            residentId = "r1",
            residentName = "Sari",
            type = "monthly",
            paymentDate = "2026-10-10",
            amount = 70_000L,
            status = PaymentStatus.LUNAS,
            customFeeSplit = CustomFeeSplit(rtAmount = 30_000L, gangAmount = 40_000L)
        )
        val split = FundCalculationEngine.splitPaymentAmount(payment, null, FeeAllocationSettings())
        assertEquals(30_000L, split[FundNames.KAS_RT])
        assertEquals(40_000L, split[FundNames.KAS_GANG])
    }
}
