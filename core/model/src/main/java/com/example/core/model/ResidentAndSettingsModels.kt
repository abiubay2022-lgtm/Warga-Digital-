package com.example.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FamilyMember(
    val id: String = "",
    val name: String = "",
    val relation: String = "Anggota",
    val age: Int? = null
)

@Serializable
data class Resident(
    val id: String = "",
    @SerialName("auth_user_id") val authUserId: String? = null,
    val username: String = "",
    val name: String = "",
    val email: String? = null,
    val phone: String? = null,
    val address: String = "",
    @SerialName("house_number") val houseNumber: String = "",
    val role: ResidentRole = ResidentRole.WARGA,
    val roles: List<ResidentRole> = listOf(ResidentRole.WARGA),
    val status: ResidentStatus = ResidentStatus.AKTIF,
    @SerialName("pin_hash") val pinHash: String = "",
    @SerialName("photo_url") val photoUrl: String = "",
    @SerialName("family_members") val familyMembers: List<FamilyMember> = emptyList(),
    @SerialName("billing_multiplier") val billingMultiplier: Int = 1,
    @SerialName("custom_bill_amount") val customBillAmount: Long? = null,
    @SerialName("exempt_from_patrol") val exemptFromPatrol: Boolean = false,
    @SerialName("exempt_from_jimpitan") val exemptFromJimpitan: Boolean = false,
    @SerialName("exempt_from_incidental") val exemptFromIncidental: Boolean = false,
    @SerialName("fee_allocation") val feeAllocation: FeeAllocationMode? = null,
    @SerialName("fee_allocation_history") val feeAllocationHistory: List<ResidentFeeAllocationEntry> = emptyList(),
    val points: Int = 0,
    @SerialName("fcm_token") val fcmToken: String? = null
) {
    val effectiveRoles: Set<ResidentRole>
        get() = (roles + role).toSet()

    val isManagement: Boolean
        get() = effectiveRoles.any { it in ResidentRole.managementRoles }

    val isViewOnlyLeadership: Boolean
        get() = effectiveRoles.any { it in ResidentRole.viewRoles } && !isManagement

    val isSatpam: Boolean
        get() = ResidentRole.SATPAM in effectiveRoles

    val isPanitia: Boolean
        get() = ResidentRole.PANITIA_PEMILU in effectiveRoles
}

@Serializable
data class LeadershipHistory(
    val id: String = "",
    @SerialName("tenure_period") val tenurePeriod: String = "",
    @SerialName("resident_id") val residentId: String? = null,
    @SerialName("resident_name") val residentName: String = "",
    @SerialName("role_title") val roleTitle: String = "",
    @SerialName("sk_number") val skNumber: String = "",
    val notes: String = ""
)

@Serializable
data class PaymentSettings(
    val bankName: String = "BCA",
    val accountNumber: String = "",
    val accountHolder: String = "",
    val eWalletName: String = "QRIS Cluster",
    val qrImageUrl: String = "",
    val monthlyFeeAmount: Long = 100_000L
)

@Serializable
data class LetterHeaderSettings(
    val headerTitle: String = "PENGURUS RT 04 / RW 09",
    val clusterSubtitle: String = "WARGA GANG CISANGGIRI 4",
    val addressLine: String = "Lingkungan Gang Cisanggiri 4",
    val logoUrl: String = "",
    val chairmanSignatureName: String = "Ketua RT 04",
    val rwSignatureName: String = "Ketua RW 09"
)

@Serializable
data class FeatureToggles(
    val panicButtonEnabled: Boolean = true,
    val jimpitanEnabled: Boolean = true,
    val wasteBankEnabled: Boolean = true,
    val electionEnabled: Boolean = true,
    val cooperativeEnabled: Boolean = true,
    val facilityBookingEnabled: Boolean = true,
    val guestReportEnabled: Boolean = true,
    val homeMonitoringEnabled: Boolean = true,
    val qrGateEnabled: Boolean = true,
    val gamificationEnabled: Boolean = true
)

@Serializable
data class GateSettings(
    val webhookUrl: String = "",
    val enabled: Boolean = false,
    val gateName: String = "Gerbang Utama Cluster"
)

@Serializable
data class GamificationSettings(
    val patrolPoints: Int = 20,
    val onTimePaymentPoints: Int = 15,
    val donationPoints: Int = 10,
    val pollVotePoints: Int = 5,
    val communityWorkPoints: Int = 25,
    val wasteBankMultiplier: Int = 1
)

@Serializable
data class SplashScreenSettings(
    val headingLine: String = "SELAMAT DATANG",
    val title: String = "WARGA CISANGGIRI 4",
    val subtitle: String = "Aplikasi Ini Dirancang Untuk Memudahkan Komunikasi dan Manajemen di Lingkungan Gang Cisanggiri 4.",
    val footerVersion: String = "SMART COMMUNITY SYSTEM V4.0",
    val copyrightText: String = "© 2026 ABU UBAY AS - SUNDAWI",
    val logoUrl: String = "",
    val appPasswordRequired: Boolean = false,
    val appPasswordHash: String = ""
)

@Serializable
data class PatrolInfoSettings(
    val fifthWeekPolicy: FifthWeekPolicy = FifthWeekPolicy.DEFER_AND_WAIVE_IF_ATTENDED,
    val defaultFineAmount: Long = 50_000L,
    val jimpitanNominal: Long = 1_000L,
    val patrolTimeRange: String = "22:00 - 04:00 WIB",
    val jimpitanDeadlineHour: Int = 5,
    val jimpitanDeadlineMinute: Int = 30,
    val rulesDescription: String = "Warga wajib melaksanakan ronda sesuai jadwal regu. Ketidakhadiran tanpa pengganti dikenakan denda sesuai kebijakan minggu ke-5."
)

@Serializable
data class AppSettings(
    val id: String = "singleton",
    @SerialName("cluster_name") val clusterName: String = "Gang CISANGGIRI 4",
    @SerialName("rt_number") val rtNumber: String = "04",
    @SerialName("rw_number") val rwNumber: String = "09",
    val kelurahan: String = "Sukamaju",
    val kecamatan: String = "Cilodong",
    val city: String = "Depok",
    @SerialName("payment_settings") val paymentSettings: PaymentSettings = PaymentSettings(),
    @SerialName("fee_allocation_settings") val feeAllocationSettings: FeeAllocationSettings = FeeAllocationSettings(),
    @SerialName("letter_header_settings") val letterHeaderSettings: LetterHeaderSettings = LetterHeaderSettings(),
    @SerialName("feature_toggles") val featureToggles: FeatureToggles = FeatureToggles(),
    @SerialName("gate_settings") val gateSettings: GateSettings = GateSettings(),
    @SerialName("gamification_settings") val gamificationSettings: GamificationSettings = GamificationSettings(),
    @SerialName("splash_screen_settings") val splashScreenSettings: SplashScreenSettings = SplashScreenSettings(),
    @SerialName("patrol_info_settings") val patrolInfoSettings: PatrolInfoSettings = PatrolInfoSettings(),
    @SerialName("tenure_period") val tenurePeriod: String = "2025-2028",
    @SerialName("license_tier") val licenseTier: String = "pro",
    @SerialName("theme_accent") val themeAccent: String = "green",
    @SerialName("delegated_admin_id") val delegatedAdminId: String? = null
)
