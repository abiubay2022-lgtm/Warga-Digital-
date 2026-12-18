package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Announcement
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.model.FeatureToggles
import com.example.core.model.Resident
import com.example.core.model.ResidentRole
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable data object Dashboard : AppRoute
    // Manajemen
    @Serializable data object Leadership : AppRoute
    @Serializable data object AccountabilityReport : AppRoute
    @Serializable data object ResidentList : AppRoute
    @Serializable data object AssetManagement : AppRoute
    @Serializable data object PanitiaManagement : AppRoute
    @Serializable data object GuestAndSecurity : AppRoute
    @Serializable data object AuditLogs : AppRoute
    @Serializable data object QrScanner : AppRoute
    // Layanan
    @Serializable data object LetterRequest : AppRoute
    @Serializable data object HomeMonitoring : AppRoute
    @Serializable data object WasteBank : AppRoute
    @Serializable data object DigitalCard : AppRoute
    @Serializable data object FacilityBooking : AppRoute
    // Keuangan
    @Serializable data object Reports : AppRoute
    @Serializable data object Fees : AppRoute
    @Serializable data object IncidentalBills : AppRoute
    @Serializable data object Validation : AppRoute
    @Serializable data object ExpenseManagement : AppRoute
    @Serializable data object CashFlow : AppRoute
    @Serializable data object Budgeting : AppRoute
    @Serializable data object BillMaster : AppRoute
    // Komunitas
    @Serializable data object Cooperative : AppRoute
    @Serializable data object Jimpitan : AppRoute
    @Serializable data object PatrolReview : AppRoute
    @Serializable data object AwardsLeaderboard : AppRoute
    @Serializable data object Announcements : AppRoute
    @Serializable data object Events : AppRoute
    @Serializable data object WorkPrograms : AppRoute
    @Serializable data object Polling : AppRoute
    @Serializable data object Documents : AppRoute
    // Aspirasi & Khusus
    @Serializable data object Election : AppRoute
    @Serializable data object Patrol : AppRoute
    @Serializable data object Inbox : AppRoute
    @Serializable data object SuggestionBox : AppRoute
    @Serializable data object PanicCenter : AppRoute
    // Sistem
    @Serializable data object Settings : AppRoute
    @Serializable data object License : AppRoute
    @Serializable data object DelegationAuthority : AppRoute
    @Serializable data object InfraMonitoring : AppRoute
}

enum class DrawerGroup(val title: String) {
    UTAMA("Utama"),
    MANAJEMEN("Manajemen"),
    LAYANAN("Layanan"),
    KEUANGAN("Keuangan"),
    KOMUNITAS("Komunitas"),
    ASPIRASI("Aspirasi & Khusus"),
    SISTEM("Sistem")
}

data class DrawerMenuItem(
    val route: AppRoute,
    val label: String,
    val group: DrawerGroup,
    val icon: ImageVector,
    val testTag: String
)

object NavigationCatalog {
    val allMenuItems: List<DrawerMenuItem> = listOf(
        DrawerMenuItem(AppRoute.Dashboard, "Beranda", DrawerGroup.UTAMA, Icons.Filled.Home, "nav_dashboard"),
        // Manajemen
        DrawerMenuItem(AppRoute.Leadership, "Struktur Kepengurusan", DrawerGroup.MANAJEMEN, Icons.Filled.AccountTree, "nav_leadership"),
        DrawerMenuItem(AppRoute.AccountabilityReport, "LPJ Akhir Periode", DrawerGroup.MANAJEMEN, Icons.Filled.AssignmentTurnedIn, "nav_lpj"),
        DrawerMenuItem(AppRoute.ResidentList, "Daftar Warga", DrawerGroup.MANAJEMEN, Icons.Filled.People, "nav_residents"),
        DrawerMenuItem(AppRoute.AssetManagement, "Manajemen Aset", DrawerGroup.MANAJEMEN, Icons.Filled.Inventory2, "nav_assets"),
        DrawerMenuItem(AppRoute.PanitiaManagement, "Panitia Pemilu", DrawerGroup.MANAJEMEN, Icons.Filled.HowToReg, "nav_panitia"),
        DrawerMenuItem(AppRoute.GuestAndSecurity, "Keamanan & Tamu", DrawerGroup.MANAJEMEN, Icons.Filled.Security, "nav_security"),
        DrawerMenuItem(AppRoute.AuditLogs, "Log Audit Sistem", DrawerGroup.MANAJEMEN, Icons.Filled.HistoryEdu, "nav_audit"),
        DrawerMenuItem(AppRoute.QrScanner, "Scan QR Masuk", DrawerGroup.MANAJEMEN, Icons.Filled.QrCodeScanner, "nav_qr_scanner"),
        // Layanan
        DrawerMenuItem(AppRoute.LetterRequest, "Surat Pengantar", DrawerGroup.LAYANAN, Icons.Filled.Description, "nav_letters"),
        DrawerMenuItem(AppRoute.HomeMonitoring, "Titip Rumah", DrawerGroup.LAYANAN, Icons.Filled.HomeWork, "nav_home_monitoring"),
        DrawerMenuItem(AppRoute.WasteBank, "Bank Sampah", DrawerGroup.LAYANAN, Icons.Filled.Recycling, "nav_waste_bank"),
        DrawerMenuItem(AppRoute.DigitalCard, "Kartu Warga Digital", DrawerGroup.LAYANAN, Icons.Filled.Badge, "nav_digital_card"),
        DrawerMenuItem(AppRoute.FacilityBooking, "Pinjam Fasilitas", DrawerGroup.LAYANAN, Icons.Filled.EventAvailable, "nav_facility"),
        // Keuangan
        DrawerMenuItem(AppRoute.Reports, "Laporan Keuangan", DrawerGroup.KEUANGAN, Icons.Filled.Assessment, "nav_reports"),
        DrawerMenuItem(AppRoute.Fees, "Iuran & Rekap Warga", DrawerGroup.KEUANGAN, Icons.Filled.Payments, "nav_fees"),
        DrawerMenuItem(AppRoute.IncidentalBills, "Tagihan Insidental", DrawerGroup.KEUANGAN, Icons.AutoMirrored.Filled.ReceiptLong, "nav_incidental"),
        DrawerMenuItem(AppRoute.Validation, "Menunggu Validasi", DrawerGroup.KEUANGAN, Icons.AutoMirrored.Filled.FactCheck, "nav_validation"),
        DrawerMenuItem(AppRoute.ExpenseManagement, "Pengeluaran", DrawerGroup.KEUANGAN, Icons.Filled.MoneyOff, "nav_expenses"),
        DrawerMenuItem(AppRoute.CashFlow, "Buku Kas", DrawerGroup.KEUANGAN, Icons.Filled.AccountBalanceWallet, "nav_cashflow"),
        DrawerMenuItem(AppRoute.Budgeting, "Anggaran & RAB", DrawerGroup.KEUANGAN, Icons.Filled.Calculate, "nav_budgeting"),
        DrawerMenuItem(AppRoute.BillMaster, "Master Tagihan", DrawerGroup.KEUANGAN, Icons.Filled.Tune, "nav_bill_master"),
        // Komunitas
        DrawerMenuItem(AppRoute.Cooperative, "Koperasi Warga", DrawerGroup.KOMUNITAS, Icons.Filled.Storefront, "nav_cooperative"),
        DrawerMenuItem(AppRoute.Jimpitan, "Jimpitan Ronda", DrawerGroup.KOMUNITAS, Icons.Filled.Savings, "nav_jimpitan"),
        DrawerMenuItem(AppRoute.PatrolReview, "Riwayat & Review Ronda", DrawerGroup.KOMUNITAS, Icons.Filled.Analytics, "nav_patrol_review"),
        DrawerMenuItem(AppRoute.AwardsLeaderboard, "Warga Terbaik", DrawerGroup.KOMUNITAS, Icons.Filled.EmojiEvents, "nav_awards"),
        DrawerMenuItem(AppRoute.Announcements, "Pengumuman", DrawerGroup.KOMUNITAS, Icons.AutoMirrored.Filled.Announcement, "nav_announcements"),
        DrawerMenuItem(AppRoute.Events, "Kalender Kegiatan", DrawerGroup.KOMUNITAS, Icons.Filled.CalendarMonth, "nav_events"),
        DrawerMenuItem(AppRoute.WorkPrograms, "Program Kerja", DrawerGroup.KOMUNITAS, Icons.Filled.Timeline, "nav_work_programs"),
        DrawerMenuItem(AppRoute.Polling, "Polling Warga", DrawerGroup.KOMUNITAS, Icons.Filled.Poll, "nav_polling"),
        DrawerMenuItem(AppRoute.Documents, "Pusat Dokumen", DrawerGroup.KOMUNITAS, Icons.Filled.FolderCopy, "nav_documents"),
        // Aspirasi & Khusus
        DrawerMenuItem(AppRoute.Election, "Pemilihan Umum", DrawerGroup.ASPIRASI, Icons.Filled.HowToVote, "nav_election"),
        DrawerMenuItem(AppRoute.Patrol, "Jadwal Ronda", DrawerGroup.ASPIRASI, Icons.Filled.NightlightRound, "nav_patrol"),
        DrawerMenuItem(AppRoute.Inbox, "Kotak Masuk", DrawerGroup.ASPIRASI, Icons.Filled.Inbox, "nav_inbox"),
        DrawerMenuItem(AppRoute.SuggestionBox, "Keluhan & Saran", DrawerGroup.ASPIRASI, Icons.Filled.Feedback, "nav_suggestions"),
        DrawerMenuItem(AppRoute.PanicCenter, "Pusat Panik & Darurat", DrawerGroup.ASPIRASI, Icons.Filled.Warning, "nav_panic"),
        // Sistem
        DrawerMenuItem(AppRoute.Settings, "Pengaturan", DrawerGroup.SISTEM, Icons.Filled.Settings, "nav_settings"),
        DrawerMenuItem(AppRoute.License, "Lisensi & Paket", DrawerGroup.SISTEM, Icons.Filled.WorkspacePremium, "nav_license"),
        DrawerMenuItem(AppRoute.DelegationAuthority, "Delegasi Admin", DrawerGroup.SISTEM, Icons.Filled.AdminPanelSettings, "nav_delegation"),
        DrawerMenuItem(AppRoute.InfraMonitoring, "Monitor Sync & FCM", DrawerGroup.SISTEM, Icons.Filled.CloudSync, "nav_infra")
    )

    fun canAccess(resident: Resident?, route: AppRoute, toggles: FeatureToggles): Boolean {
        if (resident == null) return false
        val roles = resident.effectiveRoles
        val isManagement = resident.isManagement
        val isElevated = roles.any { it in ResidentRole.allElevatedRoles }
        val isSatpam = resident.isSatpam
        val isPanitia = resident.isPanitia

        // Feature toggles
        val toggleEnabled = when (route) {
            AppRoute.PanicCenter -> toggles.panicButtonEnabled
            AppRoute.Jimpitan -> toggles.jimpitanEnabled
            AppRoute.WasteBank -> toggles.wasteBankEnabled
            AppRoute.Election -> toggles.electionEnabled
            AppRoute.Cooperative -> toggles.cooperativeEnabled
            AppRoute.FacilityBooking -> toggles.facilityBookingEnabled
            AppRoute.HomeMonitoring -> toggles.homeMonitoringEnabled
            AppRoute.QrScanner -> toggles.qrGateEnabled
            AppRoute.AwardsLeaderboard -> toggles.gamificationEnabled
            else -> true
        }
        if (!toggleEnabled) return false

        return when (route) {
            AppRoute.Validation, AppRoute.BillMaster, AppRoute.Budgeting, AppRoute.Settings,
            AppRoute.DelegationAuthority, AppRoute.PanitiaManagement, AppRoute.License -> isManagement
            AppRoute.AccountabilityReport, AppRoute.AuditLogs, AppRoute.InfraMonitoring -> isElevated
            AppRoute.QrScanner -> isManagement || isSatpam
            AppRoute.AssetManagement -> isManagement || isElevated
            else -> true
        }
    }

    fun visibleMenuItems(resident: Resident?, toggles: FeatureToggles): List<DrawerMenuItem> =
        allMenuItems.filter { canAccess(resident, it.route, toggles) }
}
