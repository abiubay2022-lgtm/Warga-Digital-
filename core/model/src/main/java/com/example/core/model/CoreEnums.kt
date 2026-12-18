package com.example.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ResidentRole(val label: String) {
    @SerialName("Admin") ADMIN("Admin"),
    @SerialName("Ketua Gang") KETUA_GANG("Ketua Gang"),
    @SerialName("Bendahara") BENDAHARA("Bendahara"),
    @SerialName("Ketua RT") KETUA_RT("Ketua RT"),
    @SerialName("Ketua RW") KETUA_RW("Ketua RW"),
    @SerialName("Auditor") AUDITOR("Auditor"),
    @SerialName("Satpam") SATPAM("Satpam"),
    @SerialName("Panitia Pemilihan Umum") PANITIA_PEMILU("Panitia Pemilihan Umum"),
    @SerialName("Warga") WARGA("Warga");

    companion object {
        val managementRoles: Set<ResidentRole> = setOf(ADMIN, KETUA_GANG, BENDAHARA)
        val viewRoles: Set<ResidentRole> = setOf(KETUA_RT, KETUA_RW, AUDITOR)
        val allElevatedRoles: Set<ResidentRole> = managementRoles + viewRoles

        fun fromLabel(value: String): ResidentRole =
            entries.firstOrNull { it.label.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true) } ?: WARGA
    }
}

@Serializable
enum class ResidentStatus(val label: String) {
    @SerialName("Aktif") AKTIF("Aktif"),
    @SerialName("Menunggu Persetujuan") MENUNGGU_PERSETUJUAN("Menunggu Persetujuan"),
    @SerialName("Nonaktif") NONAKTIF("Nonaktif")
}

@Serializable
enum class BillType(val raw: String, val label: String) {
    @SerialName("monthly") MONTHLY("monthly", "Iuran Bulanan"),
    @SerialName("incidental") INCIDENTAL("incidental", "Tagihan Insidental"),
    @SerialName("once") ONCE("once", "Sekali Bayar"),
    @SerialName("installment") INSTALLMENT("installment", "Cicilan"),
    @SerialName("fine") FINE("fine", "Denda");

    val isIncidentalMenuType: Boolean
        get() = this == INCIDENTAL || this == ONCE || this == INSTALLMENT

    companion object {
        fun fromRaw(raw: String): BillType =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: INCIDENTAL
    }
}

@Serializable
enum class PaymentStatus(val label: String) {
    @SerialName("Lunas") LUNAS("Lunas"),
    @SerialName("Belum Divalidasi") BELUM_DIVALIDASI("Belum Divalidasi"),
    @SerialName("Ditolak") DITOLAK("Ditolak")
}

@Serializable
enum class ExpenseStatus(val label: String) {
    @SerialName("Menunggu Persetujuan") MENUNGGU_PERSETUJUAN("Menunggu Persetujuan"),
    @SerialName("Disetujui") DISETUJUI("Disetujui"),
    @SerialName("Ditolak") DITOLAK("Ditolak")
}

@Serializable
enum class FeeAllocationMode(val label: String) {
    @SerialName("Kas RT & Gang") KAS_RT_DAN_GANG("Kas RT & Gang"),
    @SerialName("Kas Gang Saja") KAS_GANG_SAJA("Kas Gang Saja"),
    @SerialName("Dana Donasi") DANA_DONASI("Dana Donasi");

    companion object {
        fun fromLabel(value: String?): FeeAllocationMode? =
            entries.firstOrNull { it.label.equals(value, ignoreCase = true) }
    }
}

@Serializable
enum class AllocationEffectiveMode(val label: String) {
    @SerialName("mulai_bulan_ini") MULAI_BULAN_INI("Mulai Bulan Ini"),
    @SerialName("khusus_1_bulan") KHUSUS_SATU_BULAN("Khusus 1 Bulan Ini Saja"),
    @SerialName("berlaku_ke_depan") BERLAKU_KE_DEPAN("Berlaku ke Depan"),
    @SerialName("retroaktif") RETROAKTIF("Retroaktif")
}

@Serializable
enum class FifthWeekPolicy(val raw: String, val label: String, val description: String) {
    @SerialName("defer_and_waive_if_attended")
    DEFER_AND_WAIVE_IF_ATTENDED(
        "defer_and_waive_if_attended",
        "Tangguhkan & Bebaskan Jika Hadir",
        "Denda minggu ke-5 ditangguhkan ke bulan berikutnya (+2 bulan jatuh tempo) dan dihapus jika hadir di ronda berikutnya."
    ),
    @SerialName("max_one_fine_per_month")
    MAX_ONE_FINE_PER_MONTH(
        "max_one_fine_per_month",
        "Maksimal 1 Denda per Bulan",
        "Warga hanya dikenai maksimal 1 kali denda ronda dalam bulan kalender yang sama."
    ),
    @SerialName("fifth_week_exempt")
    FIFTH_WEEK_EXEMPT(
        "fifth_week_exempt",
        "Minggu Ke-5 Bebas Denda",
        "Ketidakhadiran pada jadwal ronda minggu ke-5 tidak menerbitkan tagihan denda."
    ),
    @SerialName("strict_every_schedule")
    STRICT_EVERY_SCHEDULE(
        "strict_every_schedule",
        "Ketat Setiap Jadwal",
        "Setiap ketidakhadiran Alpha/Izin pada semua jadwal termasuk minggu ke-5 menerbitkan denda."
    )
}

@Serializable
enum class PatrolAttendanceStatus(val label: String) {
    @SerialName("Hadir") HADIR("Hadir"),
    @SerialName("Izin") IZIN("Izin"),
    @SerialName("Alpha") ALPHA("Alpha"),
    @SerialName("Belum Dikonfirmasi") BELUM_DIKONFIRMASI("Belum Dikonfirmasi")
}

@Serializable
enum class JimpitanEntryMode(val raw: String, val label: String) {
    @SerialName("direct") DIRECT("direct", "Input Langsung"),
    @SerialName("susulan") SUSULAN("susulan", "Input Susulan"),
    @SerialName("monthly_advance") MONTHLY_ADVANCE("monthly_advance", "Sudah bayar di muka")
}

@Serializable
enum class LetterStatus(val label: String) {
    @SerialName("Menunggu Ketua Gang") MENUNGGU_KETUA_GANG("Menunggu Ketua Gang"),
    @SerialName("Menunggu Ketua RT") MENUNGGU_KETUA_RT("Menunggu Ketua RT"),
    @SerialName("Menunggu Ketua RW") MENUNGGU_KETUA_RW("Menunggu Ketua RW"),
    @SerialName("Disetujui") DISETUJUI("Disetujui"),
    @SerialName("Ditolak") DITOLAK("Ditolak")
}

@Serializable
enum class GuestStatus(val label: String) {
    @SerialName("Menunggu") MENUNGGU("Menunggu"),
    @SerialName("Akan Datang") AKAN_DATANG("Akan Datang"),
    @SerialName("Tiba") TIBA("Tiba"),
    @SerialName("Selesai") SELESAI("Selesai"),
    @SerialName("Ditolak") DITOLAK("Ditolak")
}

@Serializable
enum class AssetCondition(val label: String) {
    @SerialName("Baik") BAIK("Baik"),
    @SerialName("Perlu Perbaikan") PERLU_PERBAIKAN("Perlu Perbaikan"),
    @SerialName("Rusak") RUSAK("Rusak")
}

@Serializable
enum class PanicCategory(val raw: String, val label: String) {
    @SerialName("Robbery") ROBBERY("Robbery", "Pencurian / Kejahatan"),
    @SerialName("Fire") FIRE("Fire", "Kebakaran"),
    @SerialName("Medical") MEDICAL("Medical", "Darurat Medis"),
    @SerialName("Other") OTHER("Other", "Darurat Lainnya")
}

@Serializable
enum class ThemeAccent(val raw: String, val label: String) {
    @SerialName("green") GREEN("green", "Emerald"),
    @SerialName("blue") BLUE("blue", "Biru"),
    @SerialName("purple") PURPLE("purple", "Ungu"),
    @SerialName("red") RED("red", "Merah");

    companion object {
        fun fromRaw(raw: String?): ThemeAccent =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: GREEN
    }
}

@Serializable
enum class SuggestionStatus(val label: String) {
    @SerialName("Terkirim") TERKIRIM("Terkirim"),
    @SerialName("Diproses") DIPROSES("Diproses"),
    @SerialName("Selesai") SELESAI("Selesai"),
    @SerialName("Ditolak") DITOLAK("Ditolak")
}

@Serializable
enum class ElectionPhase(val label: String) {
    @SerialName("Nominasi") NOMINASI("Nominasi"),
    @SerialName("Kampanye") KAMPANYE("Kampanye"),
    @SerialName("Voting") VOTING("Voting"),
    @SerialName("Selesai") SELESAI("Selesai")
}

@Serializable
enum class NominationStatus(val label: String) {
    @SerialName("Menunggu") MENUNGGU("Menunggu"),
    @SerialName("Diterima") DITERIMA("Diterima"),
    @SerialName("Ditolak") DITOLAK("Ditolak")
}

@Serializable
enum class BudgetStatus(val raw: String, val label: String) {
    @SerialName("draft") DRAFT("draft", "Draf"),
    @SerialName("approved") APPROVED("approved", "Disetujui"),
    @SerialName("revised") REVISED("revised", "Revisi")
}

@Serializable
enum class AuditAction(val raw: String) {
    @SerialName("CREATE") CREATE("CREATE"),
    @SerialName("UPDATE") UPDATE("UPDATE"),
    @SerialName("DELETE") DELETE("DELETE"),
    @SerialName("VALIDATE") VALIDATE("VALIDATE"),
    @SerialName("APPROVE") APPROVE("APPROVE"),
    @SerialName("REJECT") REJECT("REJECT")
}
