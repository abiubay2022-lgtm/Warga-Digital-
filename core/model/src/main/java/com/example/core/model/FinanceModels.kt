package com.example.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

object FundNames {
    const val KAS_GANG = "Kas gang"
    const val KAS_RT = "Kas RT"
    const val DANA_DONASI = "Dana Donasi"
    const val DANA_PUNISHMENT = "Dana Punishment"
}

@Serializable
data class FeeAllocationHistoryEntry(
    val effectiveFrom: String, // YYYY-MM
    val effectiveUntil: String? = null, // YYYY-MM if single-month override
    val rtShare: Long = 50_000L,
    val gangShare: Long = 50_000L,
    val mode: AllocationEffectiveMode = AllocationEffectiveMode.MULAI_BULAN_INI,
    val note: String = ""
)

@Serializable
data class ResidentFeeAllocationEntry(
    val effectiveFrom: String, // YYYY-MM
    val effectiveUntil: String? = null, // YYYY-MM for 1-month temporary override
    val allocation: FeeAllocationMode = FeeAllocationMode.KAS_RT_DAN_GANG,
    val fallbackAllocation: FeeAllocationMode? = null,
    val mode: AllocationEffectiveMode = AllocationEffectiveMode.MULAI_BULAN_INI
)

@Serializable
data class FeeAllocationSettings(
    val defaultRtShare: Long = 50_000L,
    val defaultGangShare: Long = 50_000L,
    val customFundNames: List<String> = emptyList(),
    val allocationHistory: List<FeeAllocationHistoryEntry> = listOf(
        FeeAllocationHistoryEntry(
            effectiveFrom = "2024-01",
            rtShare = 50_000L,
            gangShare = 50_000L,
            mode = AllocationEffectiveMode.BERLAKU_KE_DEPAN,
            note = "Tarif dasar RT & Gang"
        )
    )
)

@Serializable
data class CustomFeeSplit(
    val rtAmount: Long = 0L,
    val gangAmount: Long = 0L,
    val donationAmount: Long = 0L,
    val punishmentAmount: Long = 0L,
    val customAmounts: Map<String, Long> = emptyMap()
)

@Serializable
data class BillTemplate(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val type: BillType = BillType.INCIDENTAL,
    @SerialName("obligation_type") val obligationType: String = "Wajib",
    val amount: Long = 0L,
    @SerialName("installment_count") val installmentCount: Int = 1,
    @SerialName("target_fund") val targetFund: String = FundNames.KAS_GANG,
    @SerialName("icon_name") val iconName: String = "Receipt",
    @SerialName("due_date") val dueDate: String = "",
    @SerialName("show_on_dashboard") val showOnDashboard: Boolean = false,
    @SerialName("is_gathering_savings") val isGatheringSavings: Boolean = false,
    @SerialName("target_resident_ids") val targetResidentIds: List<String> = emptyList(),
    val active: Boolean = true,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class Payment(
    val id: String = "",
    @SerialName("resident_id") val residentId: String = "",
    @SerialName("resident_name") val residentName: String = "",
    @SerialName("bill_template_id") val billTemplateId: String? = null,
    val title: String = "",
    val period: String = "", // YYYY-MM
    @SerialName("payment_date") val paymentDate: String = "", // YYYY-MM-DD
    val amount: Long = 0L,
    @SerialName("expected_amount") val expectedAmount: Long = 0L,
    val type: String = "monthly", // monthly, incidental, once, installment, fine, donation, gathering
    @SerialName("target_fund") val targetFund: String = FundNames.KAS_GANG,
    val status: PaymentStatus = PaymentStatus.BELUM_DIVALIDASI,
    val method: String = "Transfer",
    @SerialName("proof_url") val proofUrl: String = "",
    val notes: String = "",
    @SerialName("is_anonymous") val isAnonymous: Boolean = false,
    @SerialName("installment_number") val installmentNumber: Int? = null,
    @SerialName("custom_fee_split") val customFeeSplit: CustomFeeSplit? = null,
    @SerialName("gathering_choice") val gatheringChoice: String? = null, // ikut, tidak_ikut
    @SerialName("gathering_handling") val gatheringHandling: String? = null, // refund_100, alihkan_iuran, bebas_sisa
    @SerialName("validated_by") val validatedBy: String? = null,
    @SerialName("validated_at") val validatedAt: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class CashFlowEntry(
    val id: String = "",
    val date: String = "", // YYYY-MM-DD
    val type: String = "income", // income, expense
    val category: String = "",
    val description: String = "",
    val amount: Long = 0L,
    @SerialName("target_fund") val targetFund: String = FundNames.KAS_GANG,
    @SerialName("source_id") val sourceId: String? = null,
    @SerialName("source_type") val sourceType: String = "manual", // payment, expense, jimpitan, manual, historical
    @SerialName("resident_id") val residentId: String? = null,
    @SerialName("resident_name") val residentName: String? = null,
    @SerialName("created_by") val createdBy: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class HistoricalFinancial(
    val id: String = "",
    val period: String = "",
    @SerialName("target_fund") val targetFund: String = FundNames.KAS_GANG,
    @SerialName("opening_balance") val openingBalance: Long = 0L,
    @SerialName("total_income") val totalIncome: Long = 0L,
    @SerialName("total_expense") val totalExpense: Long = 0L,
    @SerialName("closing_balance") val closingBalance: Long = 0L,
    val notes: String = ""
)

@Serializable
data class Expense(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val amount: Long = 0L,
    val date: String = "",
    @SerialName("target_fund") val targetFund: String = FundNames.KAS_GANG,
    @SerialName("receipt_url") val receiptUrl: String = "",
    val status: ExpenseStatus = ExpenseStatus.MENUNGGU_PERSETUJUAN,
    @SerialName("requested_by") val requestedBy: String = "",
    @SerialName("approved_by") val approvedBy: String? = null,
    @SerialName("approved_at") val approvedAt: String? = null,
    @SerialName("rejection_reason") val rejectionReason: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class BudgetSubItem(
    val id: String = "",
    val name: String = "",
    val amount: Long = 0L,
    val note: String = ""
)

@Serializable
data class BudgetItem(
    val id: String = "",
    val period: String = "",
    val type: String = "expense", // income, expense
    val category: String = "",
    val title: String = "",
    @SerialName("planned_amount") val plannedAmount: Long = 0L,
    @SerialName("target_fund") val targetFund: String = FundNames.KAS_GANG,
    val status: BudgetStatus = BudgetStatus.DRAFT,
    @SerialName("sub_items") val subItems: List<BudgetSubItem> = emptyList(),
    val notes: String = ""
)

@Serializable
data class ShiftReason(
    val weekKey: String = "",
    val reason: String = "",
    val updatedBy: String = "",
    val updatedAt: String = ""
)

@Serializable
data class WorkProgram(
    val id: String = "",
    @SerialName("tenure_period") val tenurePeriod: String = "2025-2028",
    val title: String = "",
    val description: String = "",
    val pic: String = "",
    @SerialName("target_fund") val targetFund: String = FundNames.KAS_GANG,
    @SerialName("planned_budget") val plannedBudget: Long = 0L,
    @SerialName("actual_budget") val actualBudget: Long = 0L,
    @SerialName("weekly_schedule") val weeklySchedule: Map<String, String> = emptyMap(), // e.g., "2026-10-W1" -> "Terjadwal"/"Selesai"/"Digeser"
    @SerialName("shift_reasons") val shiftReasons: List<ShiftReason> = emptyList(),
    val status: String = "Direncanakan"
)

data class FundSummary(
    val fundName: String,
    val openingBalance: Long,
    val totalIncome: Long,
    val totalExpense: Long,
    val closingBalance: Long
)

data class MonthlyFundRow(
    val month: String, // YYYY-MM
    val income: Long,
    val expense: Long,
    val net: Long
)

data class DetailedFundReport(
    val summaries: List<FundSummary>,
    val totalBalance: Long,
    val totalIncome: Long,
    val totalExpense: Long,
    val monthlyBreakdown: List<MonthlyFundRow>,
    val sanitizedCashFlow: List<CashFlowEntry>
)

data class RekapIuranRow(
    val id: String,
    val residentId: String,
    val residentName: String,
    val period: String,
    val categoryLabel: String,
    val description: String,
    val amount: Long,
    val targetFund: String,
    val statusLabel: String,
    val remark: String? = null
)
