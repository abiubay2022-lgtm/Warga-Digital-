package com.example.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "residents_cache")
data class ResidentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val role: String,
    val status: String,
    val payloadJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "payments_cache")
data class PaymentEntity(
    @PrimaryKey val id: String,
    val residentId: String,
    val period: String,
    val status: String,
    val type: String,
    val paymentDate: String,
    val payloadJson: String
)

@Entity(tableName = "cash_flow_cache")
data class CashFlowEntity(
    @PrimaryKey val id: String,
    val date: String,
    val type: String,
    val targetFund: String,
    val payloadJson: String
)

@Entity(tableName = "jimpitan_cache")
data class JimpitanEntity(
    @PrimaryKey val id: String,
    val date: String,
    val period: String,
    val residentId: String,
    val payloadJson: String
)

@Entity(tableName = "patrol_schedule_cache")
data class PatrolScheduleEntity(
    @PrimaryKey val id: String,
    val date: String,
    val groupId: String,
    val payloadJson: String
)

@Entity(tableName = "announcements_cache")
data class AnnouncementEntity(
    @PrimaryKey val id: String,
    val createdAt: String,
    val pinned: Boolean,
    val payloadJson: String
)

@Entity(tableName = "panic_alerts_cache")
data class PanicAlertEntity(
    @PrimaryKey val id: String,
    val status: String,
    val createdAt: String,
    val payloadJson: String
)

@Entity(tableName = "private_messages_cache")
data class PrivateMessageEntity(
    @PrimaryKey val id: String,
    val senderId: String,
    val receiverId: String,
    val isRead: Boolean,
    val createdAt: String,
    val payloadJson: String
)

@Entity(tableName = "notifications_cache")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val residentId: String,
    val isRead: Boolean,
    val createdAt: String,
    val payloadJson: String
)

@Entity(tableName = "domain_records_cache", primaryKeys = ["collection", "id"])
data class DomainRecordEntity(
    val collection: String,
    val id: String,
    val payloadJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "pending_sync_ops")
data class PendingSyncOperationEntity(
    @PrimaryKey val opId: String,
    val tableName: String,
    val recordId: String,
    val operationType: String, // UPSERT, DELETE
    val payloadJson: String,
    val createdAt: Long = System.currentTimeMillis(),
    val retryCount: Int = 0
)
