package com.example.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PatrolGroup(
    val id: String = "",
    val name: String = "",
    @SerialName("leader_id") val leaderId: String? = null,
    @SerialName("member_ids") val memberIds: List<String> = emptyList(),
    @SerialName("schedule_day") val scheduleDay: String = ""
)

@Serializable
data class PatrolSchedule(
    val id: String = "",
    val date: String = "", // YYYY-MM-DD
    @SerialName("group_id") val groupId: String = "",
    @SerialName("group_name") val groupName: String = "",
    @SerialName("week_of_month") val weekOfMonth: Int = 1,
    val attendances: Map<String, PatrolAttendanceStatus> = emptyMap(),
    @SerialName("volunteer_ids") val volunteerIds: List<String> = emptyList(),
    val notes: String = ""
)

@Serializable
data class JimpitanEntry(
    val id: String = "",
    val date: String = "", // YYYY-MM-DD
    @SerialName("resident_id") val residentId: String = "",
    @SerialName("resident_name") val residentName: String = "",
    val amount: Long = 0L,
    val stars: Int = 0,
    @SerialName("collector_id") val collectorId: String? = null,
    @SerialName("collector_name") val collectorName: String? = null,
    @SerialName("entry_mode") val entryMode: JimpitanEntryMode = JimpitanEntryMode.DIRECT,
    val period: String = "", // YYYY-MM
    val notes: String = ""
)

@Serializable
data class RefundRequest(
    val id: String = "",
    @SerialName("resident_id") val residentId: String = "",
    @SerialName("resident_name") val residentName: String = "",
    @SerialName("schedule_id") val scheduleId: String = "",
    val date: String = "",
    val amount: Long = 0L,
    val reason: String = "",
    val status: String = "Menunggu",
    @SerialName("reviewed_by") val reviewedBy: String? = null
)

@Serializable
data class ParticipationRecord(
    val id: String = "",
    @SerialName("resident_id") val residentId: String = "",
    @SerialName("resident_name") val residentName: String = "",
    @SerialName("activity_type") val activityType: String = "",
    @SerialName("points_awarded") val pointsAwarded: Int = 0,
    val date: String = "",
    val notes: String = ""
)

@Serializable
data class Announcement(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "Umum",
    val priority: String = "Normal",
    @SerialName("author_name") val authorName: String = "",
    @SerialName("acknowledged_by") val acknowledgedBy: List<String> = emptyList(),
    val pinned: Boolean = false,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class ClusterEvent(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val date: String = "",
    val time: String = "",
    val location: String = "",
    @SerialName("rsvp_map") val rsvpMap: Map<String, String> = emptyMap(), // residentId -> Hadir/Mungkin/Tidak Hadir
    val minutes: String = "",
    @SerialName("created_by") val createdBy: String? = null
)

@Serializable
data class PollOption(
    val id: String = "",
    val label: String = ""
)

@Serializable
data class Poll(
    val id: String = "",
    val question: String = "",
    val description: String = "",
    @SerialName("end_date") val endDate: String = "",
    @SerialName("is_tiered") val isTiered: Boolean = false,
    val options: List<PollOption> = emptyList(),
    @SerialName("follow_up_options") val followUpOptions: List<PollOption> = emptyList(),
    val votes: Map<String, String> = emptyMap(), // residentId -> optionId
    @SerialName("follow_up_votes") val followUpVotes: Map<String, String> = emptyMap(),
    val active: Boolean = true
)

@Serializable
data class Election(
    val id: String = "",
    val title: String = "",
    @SerialName("tenure_period") val tenurePeriod: String = "",
    val phase: ElectionPhase = ElectionPhase.NOMINASI,
    val positions: List<String> = listOf("Ketua Gang", "Bendahara"),
    val votes: Map<String, Map<String, String>> = emptyMap(), // position -> (voterId -> nomineeId)
    @SerialName("sk_number") val skNumber: String = "",
    val winners: Map<String, String> = emptyMap()
)

@Serializable
data class Nomination(
    val id: String = "",
    @SerialName("election_id") val electionId: String = "",
    @SerialName("resident_id") val residentId: String = "",
    @SerialName("resident_name") val residentName: String = "",
    val position: String = "",
    val status: NominationStatus = NominationStatus.MENUNGGU,
    val vision: String = "",
    val mission: String = "",
    @SerialName("rejection_fine_issued") val rejectionFineIssued: Boolean = false
)

@Serializable
data class SuggestionReply(
    val id: String = "",
    val authorName: String = "",
    val message: String = "",
    val createdAt: String = ""
)

@Serializable
data class Suggestion(
    val id: String = "",
    @SerialName("resident_id") val residentId: String = "",
    @SerialName("resident_name") val residentName: String = "",
    val category: String = "Keluhan",
    val title: String = "",
    val description: String = "",
    val status: SuggestionStatus = SuggestionStatus.TERKIRIM,
    val replies: List<SuggestionReply> = emptyList(),
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class LetterRequest(
    val id: String = "",
    @SerialName("resident_id") val residentId: String = "",
    @SerialName("resident_name") val residentName: String = "",
    @SerialName("letter_type") val letterType: String = "Domisili",
    val purpose: String = "",
    @SerialName("letter_number") val letterNumber: String = "",
    val status: LetterStatus = LetterStatus.MENUNGGU_KETUA_GANG,
    @SerialName("gang_approved_by") val gangApprovedBy: String? = null,
    @SerialName("rt_approved_by") val rtApprovedBy: String? = null,
    @SerialName("rw_approved_by") val rwApprovedBy: String? = null,
    @SerialName("rejection_reason") val rejectionReason: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class GuestReport(
    val id: String = "",
    @SerialName("resident_id") val residentId: String = "",
    @SerialName("resident_name") val residentName: String = "",
    @SerialName("guest_name") val guestName: String = "",
    @SerialName("guest_count") val guestCount: Int = 1,
    @SerialName("vehicle_plate") val vehiclePlate: String = "",
    val purpose: String = "",
    @SerialName("visit_date") val visitDate: String = "",
    val status: GuestStatus = GuestStatus.MENUNGGU
)

@Serializable
data class SecurityReport(
    val id: String = "",
    @SerialName("reporter_id") val reporterId: String = "",
    @SerialName("reporter_name") val reporterName: String = "",
    val title: String = "",
    val description: String = "",
    val urgency: String = "Sedang",
    @SerialName("photo_url") val photoUrl: String = "",
    val status: String = "Dilaporkan",
    @SerialName("handled_by") val handledBy: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class AssetItem(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val quantity: Int = 1,
    val condition: AssetCondition = AssetCondition.BAIK,
    val borrowable: Boolean = true,
    val location: String = "",
    val notes: String = ""
)

@Serializable
data class FacilityBooking(
    val id: String = "",
    @SerialName("asset_id") val assetId: String = "",
    @SerialName("asset_name") val assetName: String = "",
    @SerialName("resident_id") val residentId: String = "",
    @SerialName("resident_name") val residentName: String = "",
    @SerialName("start_date") val startDate: String = "",
    @SerialName("end_date") val endDate: String = "",
    val quantity: Int = 1,
    val purpose: String = "",
    val status: String = "Menunggu",
    @SerialName("approved_by") val approvedBy: String? = null
)

@Serializable
data class HomeMonitoringRequest(
    val id: String = "",
    @SerialName("resident_id") val residentId: String = "",
    @SerialName("resident_name") val residentName: String = "",
    val address: String = "",
    @SerialName("start_date") val startDate: String = "",
    @SerialName("end_date") val endDate: String = "",
    @SerialName("emergency_phone") val emergencyPhone: String = "",
    val notes: String = "",
    val status: String = "Aktif"
)

@Serializable
data class WasteCategory(
    val id: String = "",
    val name: String = "",
    val unit: String = "kg",
    @SerialName("points_per_unit") val pointsPerUnit: Int = 10,
    @SerialName("price_per_unit") val pricePerUnit: Long = 1_000L
)

@Serializable
data class WasteDeposit(
    val id: String = "",
    @SerialName("resident_id") val residentId: String = "",
    @SerialName("resident_name") val residentName: String = "",
    @SerialName("category_id") val categoryId: String = "",
    @SerialName("category_name") val categoryName: String = "",
    val quantity: Double = 0.0,
    val unit: String = "kg",
    @SerialName("points_earned") val pointsEarned: Int = 0,
    @SerialName("estimated_value") val estimatedValue: Long = 0L,
    val status: String = "Menunggu Konfirmasi",
    @SerialName("confirmed_by") val confirmedBy: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class FundraisingCampaign(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    @SerialName("target_amount") val targetAmount: Long = 0L,
    @SerialName("collected_amount") val collectedAmount: Long = 0L,
    @SerialName("target_fund") val targetFund: String = FundNames.DANA_DONASI,
    val active: Boolean = true,
    @SerialName("end_date") val endDate: String = ""
)

@Serializable
data class Donation(
    val id: String = "",
    @SerialName("campaign_id") val campaignId: String? = null,
    @SerialName("resident_id") val residentId: String = "",
    @SerialName("resident_name") val residentName: String = "",
    val amount: Long = 0L,
    @SerialName("is_anonymous") val isAnonymous: Boolean = false,
    val status: String = "Lunas",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class EmergencyContact(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val phone: String = "",
    val description: String = ""
)

@Serializable
data class PanicAlert(
    val id: String = "",
    @SerialName("resident_id") val residentId: String = "",
    @SerialName("resident_name") val residentName: String = "",
    val address: String = "",
    val category: PanicCategory = PanicCategory.OTHER,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val status: String = "Aktif",
    @SerialName("responded_by") val respondedBy: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class PrivateMessage(
    val id: String = "",
    @SerialName("sender_id") val senderId: String = "",
    @SerialName("sender_name") val senderName: String = "",
    @SerialName("receiver_id") val receiverId: String = "",
    @SerialName("receiver_name") val receiverName: String = "",
    val subject: String = "",
    val body: String = "",
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class AppNotification(
    val id: String = "",
    @SerialName("resident_id") val residentId: String = "",
    val title: String = "",
    val body: String = "",
    val channel: String = "Umum",
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("reference_id") val referenceId: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class AuditLog(
    val id: String = "",
    @SerialName("actor_id") val actorId: String = "",
    @SerialName("actor_name") val actorName: String = "",
    val action: AuditAction = AuditAction.CREATE,
    @SerialName("entity_type") val entityType: String = "",
    @SerialName("entity_id") val entityId: String = "",
    val summary: String = "",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class CooperativeProduct(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val price: Long = 0L,
    val stock: Int = 0,
    val sellerName: String = "",
    val description: String = ""
)

@Serializable
data class CooperativeTransaction(
    val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val quantity: Int = 1,
    val totalAmount: Long = 0L,
    val date: String = ""
)

@Serializable
data class ClusterDocument(
    val id: String = "",
    val title: String = "",
    val category: String = "Peraturan",
    val description: String = "",
    val fileUrl: String = "",
    val publishedAt: String = ""
)
