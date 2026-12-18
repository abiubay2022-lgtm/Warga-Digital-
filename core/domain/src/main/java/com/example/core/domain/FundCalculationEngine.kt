package com.example.core.domain

import com.example.core.model.AllocationEffectiveMode
import com.example.core.model.BillTemplate
import com.example.core.model.BillType
import com.example.core.model.CashFlowEntry
import com.example.core.model.DetailedFundReport
import com.example.core.model.Expense
import com.example.core.model.ExpenseStatus
import com.example.core.model.FeeAllocationHistoryEntry
import com.example.core.model.FeeAllocationMode
import com.example.core.model.FeeAllocationSettings
import com.example.core.model.FundNames
import com.example.core.model.FundSummary
import com.example.core.model.HistoricalFinancial
import com.example.core.model.JimpitanEntry
import com.example.core.model.JimpitanEntryMode
import com.example.core.model.MonthlyFundRow
import com.example.core.model.Payment
import com.example.core.model.PaymentStatus
import com.example.core.model.RekapIuranRow
import com.example.core.model.Resident
import kotlin.math.roundToLong

data class ResolvedShareRule(
    val rtShare: Long,
    val gangShare: Long
)

object FundCalculationEngine {

    private val blockS6OrS16Regex = Regex("""\b(blok\s*)?(s6|s16)\b""", RegexOption.IGNORE_CASE)

    /**
     * Menentukan aturan pembagian RT & Gang aktif berdasarkan tanggal pembayaran (YYYY-MM).
     * Bersifat non-retroaktif: perubahan bulan berjalan tidak mengubah histori bulan sebelumnya.
     */
    fun resolveFeeAllocationForDate(
        dateStr: String,
        settings: FeeAllocationSettings
    ): ResolvedShareRule {
        val ym = CurrencyAndDateUtils.extractYearMonth(dateStr)
        if (ym.isBlank() || settings.allocationHistory.isEmpty()) {
            return ResolvedShareRule(settings.defaultRtShare, settings.defaultGangShare)
        }

        // Prioritaskan aturan khusus 1 bulan (khusus_1_bulan) yang mencakup ym
        val singleMonthMatch = settings.allocationHistory
            .filter {
                val until = it.effectiveUntil
                it.mode == AllocationEffectiveMode.KHUSUS_SATU_BULAN &&
                    ym >= it.effectiveFrom &&
                    (until == null || ym <= until)
            }
            .maxByOrNull { it.effectiveFrom }

        if (singleMonthMatch != null) {
            return ResolvedShareRule(singleMonthMatch.rtShare, singleMonthMatch.gangShare)
        }

        // Aturan berlaku mulai/ke depan yang masih aktif pada ym
        val activeRule = settings.allocationHistory
            .filter {
                val until = it.effectiveUntil
                ym >= it.effectiveFrom &&
                    (until == null || ym <= until)
            }
            .maxByOrNull { it.effectiveFrom }

        return if (activeRule != null) {
            ResolvedShareRule(activeRule.rtShare, activeRule.gangShare)
        } else {
            ResolvedShareRule(settings.defaultRtShare, settings.defaultGangShare)
        }
    }

    /**
     * Menentukan aturan alokasi kas per warga pada tanggal pembayaran (YYYY-MM).
     * Warga dengan alamat Blok S6 / S16 otomatis ke 'Kas Gang Saja' kecuali diatur berbeda di riwayat.
     */
    fun getResidentFeeAllocation(
        resident: Resident?,
        dateStr: String
    ): FeeAllocationMode {
        if (resident == null) return FeeAllocationMode.KAS_RT_DAN_GANG
        val ym = CurrencyAndDateUtils.extractYearMonth(dateStr)

        if (resident.feeAllocationHistory.isNotEmpty() && ym.isNotBlank()) {
            val singleMonthOverride = resident.feeAllocationHistory
                .filter {
                    val until = it.effectiveUntil
                    it.mode == AllocationEffectiveMode.KHUSUS_SATU_BULAN &&
                        ym >= it.effectiveFrom &&
                        (until == null || ym <= until)
                }
                .maxByOrNull { it.effectiveFrom }

            if (singleMonthOverride != null) {
                return singleMonthOverride.allocation
            }

            val historyMatch = resident.feeAllocationHistory
                .filter {
                    val until = it.effectiveUntil
                    ym >= it.effectiveFrom &&
                        (until == null || ym <= until)
                }
                .maxByOrNull { it.effectiveFrom }

            if (historyMatch != null) {
                return historyMatch.allocation
            }

            // Jika sebelumnya ada aturan 1 bulan yang sudah lewat dan memiliki fallbackAllocation
            val expiredSingleMonth = resident.feeAllocationHistory
                .filter {
                    val until = it.effectiveUntil
                    it.mode == AllocationEffectiveMode.KHUSUS_SATU_BULAN &&
                        until != null &&
                        ym > until &&
                        it.fallbackAllocation != null
                }
                .maxByOrNull { it.effectiveUntil ?: "" }

            val fallback = expiredSingleMonth?.fallbackAllocation
            if (fallback != null) {
                return fallback
            }
        }

        val explicitAlloc = resident.feeAllocation
        if (explicitAlloc != null) {
            return explicitAlloc
        }

        val fullAddress = "${resident.address} ${resident.houseNumber}"
        if (blockS6OrS16Regex.containsMatchIn(fullAddress)) {
            return FeeAllocationMode.KAS_GANG_SAJA
        }

        return FeeAllocationMode.KAS_RT_DAN_GANG
    }

    /**
     * Memetakan item pembayaran ke pos dana utamanya.
     */
    fun getItemFund(
        payment: Payment,
        billTemplates: List<BillTemplate> = emptyList()
    ): String {
        val template = payment.billTemplateId?.let { id ->
            billTemplates.firstOrNull { it.id == id }
        }
        return when {
            template != null && template.targetFund.isNotBlank() -> template.targetFund
            payment.type.equals(BillType.FINE.raw, ignoreCase = true) -> FundNames.DANA_PUNISHMENT
            payment.type.equals("donation", ignoreCase = true) -> FundNames.DANA_DONASI
            payment.targetFund.isNotBlank() -> payment.targetFund
            else -> FundNames.KAS_GANG
        }
    }

    /**
     * Memecah nominal pembayaran ke masing-masing pos dana (Kas RT, Kas gang, Dana Donasi, Dana Punishment, Pos Kustom).
     * Mendukung customFeeSplit manual saat warga membayar di bawah tarif standar.
     */
    fun splitPaymentAmount(
        payment: Payment,
        resident: Resident?,
        feeAllocationSettings: FeeAllocationSettings
    ): Map<String, Long> {
        val result = linkedMapOf<String, Long>()
        val manualSplit = payment.customFeeSplit
        if (manualSplit != null) {
            if (manualSplit.rtAmount > 0L) result[FundNames.KAS_RT] = manualSplit.rtAmount
            if (manualSplit.gangAmount > 0L) result[FundNames.KAS_GANG] = manualSplit.gangAmount
            if (manualSplit.donationAmount > 0L) result[FundNames.DANA_DONASI] = manualSplit.donationAmount
            if (manualSplit.punishmentAmount > 0L) result[FundNames.DANA_PUNISHMENT] = manualSplit.punishmentAmount
            manualSplit.customAmounts.forEach { (fund, value) ->
                if (value > 0L) result[fund] = (result[fund] ?: 0L) + value
            }
            if (result.isNotEmpty()) return result
        }

        if (payment.type.equals(BillType.MONTHLY.raw, ignoreCase = true)) {
            val effectiveDate = payment.paymentDate.ifBlank { payment.period }
            val residentRule = getResidentFeeAllocation(resident, effectiveDate)
            return when (residentRule) {
                FeeAllocationMode.DANA_DONASI -> mapOf(FundNames.DANA_DONASI to payment.amount)
                FeeAllocationMode.KAS_GANG_SAJA -> mapOf(FundNames.KAS_GANG to payment.amount)
                FeeAllocationMode.KAS_RT_DAN_GANG -> {
                    val shareRule = resolveFeeAllocationForDate(effectiveDate, feeAllocationSettings)
                    val totalRule = shareRule.rtShare + shareRule.gangShare
                    if (totalRule <= 0L) {
                        mapOf(FundNames.KAS_GANG to payment.amount)
                    } else if (payment.amount >= totalRule) {
                        val rt = shareRule.rtShare
                        val gang = payment.amount - rt
                        buildMap {
                            if (rt > 0L) put(FundNames.KAS_RT, rt)
                            if (gang > 0L) put(FundNames.KAS_GANG, gang)
                        }
                    } else {
                        // Pembayaran di bawah tarif standar tanpa customFeeSplit: bagi proporsional
                        val rt = ((payment.amount.toDouble() * shareRule.rtShare) / totalRule).roundToLong()
                        val gang = payment.amount - rt
                        buildMap {
                            if (rt > 0L) put(FundNames.KAS_RT, rt)
                            if (gang > 0L) put(FundNames.KAS_GANG, gang)
                        }
                    }
                }
            }
        }

        val target = getItemFund(payment)
        return mapOf(target to payment.amount)
    }

    /**
     * Menghilangkan duplikasi buku kas & mengagregasi jimpitan harian menjadi jim-recap-YYYY-MM-DD.
     */
    fun sanitizeCashFlow(
        cashFlow: List<CashFlowEntry>,
        payments: List<Payment>,
        expenses: List<Expense>,
        jimpitanHistory: List<JimpitanEntry>,
        residents: List<Resident>,
        feeAllocationSettings: FeeAllocationSettings
    ): List<CashFlowEntry> {
        val seenIds = HashSet<String>()
        val seenSourceKeys = HashSet<String>()
        val cleaned = mutableListOf<CashFlowEntry>()

        // 1. Pertahankan entri manual / historis non-duplikat (kecuali jimpitan mentah yang akan diagregasi)
        for (entry in cashFlow) {
            if (entry.id.startsWith("jim-recap-") || entry.sourceType == "jimpitan") continue
            val sourceKey = if (!entry.sourceId.isNullOrBlank()) {
                "${entry.sourceType}:${entry.sourceId}:${entry.targetFund}"
            } else {
                "id:${entry.id}"
            }
            if (seenIds.add(entry.id) && seenSourceKeys.add(sourceKey)) {
                cleaned.add(entry)
            }
        }

        // 2. Sinkronisasi pembayaran Lunas agar tidak pernah dobel dan selalu menyebut nama asli warga
        val residentMap = residents.associateBy { it.id }
        for (payment in payments) {
            if (payment.status != PaymentStatus.LUNAS) continue
            val resident = residentMap[payment.residentId]
            val payerName = resolveReceiptPayerName(
                residentName = resident?.name ?: payment.residentName,
                isAnonymous = payment.isAnonymous,
                paymentType = payment.type
            )
            val splits = splitPaymentAmount(payment, resident, feeAllocationSettings)
            splits.forEach { (fundName, splitAmount) ->
                if (splitAmount <= 0L) return@forEach
                val sourceKey = "payment:${payment.id}:$fundName"
                if (seenSourceKeys.add(sourceKey)) {
                    cleaned.add(
                        CashFlowEntry(
                            id = "pay-${payment.id}-${fundName.lowercase().replace(" ", "_")}",
                            date = payment.paymentDate.ifBlank { "${payment.period}-01" },
                            type = "income",
                            category = payment.type,
                            description = "${payment.title} - $payerName",
                            amount = splitAmount,
                            targetFund = fundName,
                            sourceId = payment.id,
                            sourceType = "payment",
                            residentId = payment.residentId,
                            residentName = payerName
                        )
                    )
                }
            }
        }

        // 3. Sinkronisasi pengeluaran yang sudah Disetujui
        for (expense in expenses) {
            if (expense.status != ExpenseStatus.DISETUJUI) continue
            val sourceKey = "expense:${expense.id}:${expense.targetFund}"
            if (seenSourceKeys.add(sourceKey)) {
                cleaned.add(
                    CashFlowEntry(
                        id = "exp-${expense.id}",
                        date = expense.date,
                        type = "expense",
                        category = expense.category,
                        description = expense.title,
                        amount = expense.amount,
                        targetFund = expense.targetFund,
                        sourceId = expense.id,
                        sourceType = "expense",
                        createdBy = expense.requestedBy
                    )
                )
            }
        }

        // 4. Agregasi Jimpitan harian per tanggal: jim-recap-YYYY-MM-DD
        val jimpitanByDate = jimpitanHistory
            .filter { it.amount > 0L && it.date.isNotBlank() }
            .groupBy { it.date }

        for ((date, entries) in jimpitanByDate) {
            val totalDay = entries.sumOf { it.amount }
            if (totalDay <= 0L) continue
            val recapId = "jim-recap-$date"
            if (seenIds.add(recapId)) {
                cleaned.add(
                    CashFlowEntry(
                        id = recapId,
                        date = date,
                        type = "income",
                        category = "Jimpitan",
                        description = "Rekap Jimpitan Ronda ($date) - ${entries.size} rumah",
                        amount = totalDay,
                        targetFund = FundNames.KAS_GANG,
                        sourceId = date,
                        sourceType = "jimpitan"
                    )
                )
            }
        }

        return cleaned.sortedByDescending { it.date }
    }

    /**
     * Menghitung saldo awal/historis, pemasukan, pengeluaran, dan saldo akhir per pos dana.
     */
    fun calculateFundBalances(
        sanitizedCashFlow: List<CashFlowEntry>,
        historicalFinancials: List<HistoricalFinancial>,
        customFundNames: List<String> = emptyList()
    ): List<FundSummary> {
        val allFunds = (listOf(
            FundNames.KAS_GANG,
            FundNames.KAS_RT,
            FundNames.DANA_DONASI,
            FundNames.DANA_PUNISHMENT
        ) + customFundNames + sanitizedCashFlow.map { it.targetFund } + historicalFinancials.map { it.targetFund })
            .filter { it.isNotBlank() }
            .distinct()

        return allFunds.map { fundName ->
            val opening = historicalFinancials
                .filter { it.targetFund.equals(fundName, ignoreCase = true) }
                .sumOf { it.closingBalance }
            val entries = sanitizedCashFlow.filter { it.targetFund.equals(fundName, ignoreCase = true) }
            val income = entries.filter { it.type == "income" }.sumOf { it.amount }
            val expense = entries.filter { it.type == "expense" }.sumOf { it.amount }
            FundSummary(
                fundName = fundName,
                openingBalance = opening,
                totalIncome = income,
                totalExpense = expense,
                closingBalance = opening + income - expense
            )
        }
    }

    fun getDetailedFundReport(
        cashFlow: List<CashFlowEntry>,
        payments: List<Payment>,
        expenses: List<Expense>,
        jimpitanHistory: List<JimpitanEntry>,
        residents: List<Resident>,
        historicalFinancials: List<HistoricalFinancial>,
        feeAllocationSettings: FeeAllocationSettings
    ): DetailedFundReport {
        val sanitized = sanitizeCashFlow(
            cashFlow = cashFlow,
            payments = payments,
            expenses = expenses,
            jimpitanHistory = jimpitanHistory,
            residents = residents,
            feeAllocationSettings = feeAllocationSettings
        )
        val summaries = calculateFundBalances(
            sanitizedCashFlow = sanitized,
            historicalFinancials = historicalFinancials,
            customFundNames = feeAllocationSettings.customFundNames
        )
        val monthly = sanitized
            .groupBy { CurrencyAndDateUtils.extractYearMonth(it.date) }
            .filterKeys { it.isNotBlank() }
            .entries
            .sortedBy { it.key }
            .map { (ym, list) ->
                val inc = list.filter { it.type == "income" }.sumOf { it.amount }
                val exp = list.filter { it.type == "expense" }.sumOf { it.amount }
                MonthlyFundRow(month = ym, income = inc, expense = exp, net = inc - exp)
            }

        return DetailedFundReport(
            summaries = summaries,
            totalBalance = summaries.sumOf { it.closingBalance },
            totalIncome = summaries.sumOf { it.totalIncome },
            totalExpense = summaries.sumOf { it.totalExpense },
            monthlyBreakdown = monthly,
            sanitizedCashFlow = sanitized
        )
    }

    /**
     * Aturan Kwitansi: Wajib selalu menampilkan nama asli warga pembayar (bukan label generik "Warga"),
     * kecuali donasi bertipe anonim.
     */
    fun resolveReceiptPayerName(
        residentName: String,
        isAnonymous: Boolean,
        paymentType: String
    ): String {
        if (paymentType.equals("donation", ignoreCase = true) && isAnonymous) {
            return "Hamba Allah (Anonim)"
        }
        val clean = residentName.trim()
        return if (clean.isBlank() || clean.equals("Warga", ignoreCase = true)) {
            "Nama Warga Belum Diisi"
        } else {
            clean
        }
    }

    /**
     * Rekap Iuran Warga: seluruh pembayaran (Iuran Bulanan, Denda Ronda, Tagihan Insidental,
     * Donasi, dan total Jimpitan sebulan) dengan format deskripsi singkat `Jimpitan <NamaBulan>'<2DigitTahun>`.
     * Remark "Sudah bayar di muka" hanya muncul di menu Rekap Iuran Warga.
     */
    fun buildRekapIuranRows(
        payments: List<Payment>,
        jimpitanHistory: List<JimpitanEntry>,
        residents: List<Resident>
    ): List<RekapIuranRow> {
        val residentMap = residents.associateBy { it.id }
        val rows = mutableListOf<RekapIuranRow>()

        for (p in payments) {
            val payerName = resolveReceiptPayerName(
                residentName = residentMap[p.residentId]?.name ?: p.residentName,
                isAnonymous = p.isAnonymous,
                paymentType = p.type
            )
            val categoryLabel = when (p.type.lowercase()) {
                "monthly" -> "Iuran Bulanan"
                "fine" -> "Denda Ronda"
                "donation" -> "Donasi"
                "gathering" -> "Tabungan Acara"
                else -> "Tagihan Insidental"
            }
            rows.add(
                RekapIuranRow(
                    id = "rekap-pay-${p.id}",
                    residentId = p.residentId,
                    residentName = payerName,
                    period = p.period.ifBlank { CurrencyAndDateUtils.extractYearMonth(p.paymentDate) },
                    categoryLabel = categoryLabel,
                    description = p.title,
                    amount = p.amount,
                    targetFund = p.targetFund,
                    statusLabel = p.status.label,
                    remark = null
                )
            )
        }

        // Agregasi total Jimpitan sebulan per warga
        val groupedJimpitan = jimpitanHistory.groupBy {
            "${it.residentId}|${it.period.ifBlank { CurrencyAndDateUtils.extractYearMonth(it.date) }}"
        }

        for ((key, entries) in groupedJimpitan) {
            val parts = key.split("|")
            val residentId = parts[0]
            val period = parts.getOrElse(1) { "" }
            val residentName = residentMap[residentId]?.name ?: entries.firstOrNull()?.residentName ?: ""
            val hasAdvance = entries.any { it.entryMode == JimpitanEntryMode.MONTHLY_ADVANCE }
            val totalAmount = entries.sumOf { it.amount }
            rows.add(
                RekapIuranRow(
                    id = "rekap-jim-$residentId-$period",
                    residentId = residentId,
                    residentName = residentName,
                    period = period,
                    categoryLabel = "Jimpitan",
                    description = CurrencyAndDateUtils.formatJimpitanMonthlyDescription(period),
                    amount = totalAmount,
                    targetFund = FundNames.KAS_GANG,
                    statusLabel = "Lunas",
                    remark = if (hasAdvance) "Sudah bayar di muka" else null
                )
            )
        }

        return rows.sortedWith(compareByDescending<RekapIuranRow> { it.period }.thenBy { it.residentName })
    }
}
