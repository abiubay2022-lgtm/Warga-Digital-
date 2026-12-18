package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WargaCacheDao {

    @Query("SELECT * FROM residents_cache ORDER BY name ASC")
    fun observeResidents(): Flow<List<ResidentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertResidents(items: List<ResidentEntity>)

    @Query("DELETE FROM residents_cache WHERE id = :id")
    suspend fun deleteResident(id: String)

    @Query("SELECT * FROM payments_cache ORDER BY paymentDate DESC")
    fun observePayments(): Flow<List<PaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayments(items: List<PaymentEntity>)

    @Query("DELETE FROM payments_cache WHERE id = :id")
    suspend fun deletePayment(id: String)

    @Query("SELECT * FROM cash_flow_cache ORDER BY date DESC")
    fun observeCashFlow(): Flow<List<CashFlowEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashFlow(items: List<CashFlowEntity>)

    @Query("SELECT * FROM jimpitan_cache ORDER BY date DESC")
    fun observeJimpitan(): Flow<List<JimpitanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJimpitan(items: List<JimpitanEntity>)

    @Query("SELECT * FROM patrol_schedule_cache ORDER BY date DESC")
    fun observePatrolSchedules(): Flow<List<PatrolScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPatrolSchedules(items: List<PatrolScheduleEntity>)

    @Query("SELECT * FROM announcements_cache ORDER BY pinned DESC, createdAt DESC")
    fun observeAnnouncements(): Flow<List<AnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnouncements(items: List<AnnouncementEntity>)

    @Query("SELECT * FROM panic_alerts_cache ORDER BY createdAt DESC")
    fun observePanicAlerts(): Flow<List<PanicAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPanicAlerts(items: List<PanicAlertEntity>)

    @Query("SELECT * FROM private_messages_cache ORDER BY createdAt DESC")
    fun observePrivateMessages(): Flow<List<PrivateMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrivateMessages(items: List<PrivateMessageEntity>)

    @Query("SELECT * FROM notifications_cache ORDER BY createdAt DESC")
    fun observeNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotifications(items: List<NotificationEntity>)

    @Query("SELECT * FROM domain_records_cache WHERE collection = :collection ORDER BY updatedAt DESC")
    fun observeCollection(collection: String): Flow<List<DomainRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollectionItems(items: List<DomainRecordEntity>)

    @Query("DELETE FROM domain_records_cache WHERE collection = :collection AND id = :id")
    suspend fun deleteCollectionItem(collection: String, id: String)

    @Query("SELECT * FROM pending_sync_ops ORDER BY createdAt ASC")
    fun observePendingSyncOps(): Flow<List<PendingSyncOperationEntity>>

    @Query("SELECT * FROM pending_sync_ops ORDER BY createdAt ASC")
    suspend fun getPendingSyncOpsOnce(): List<PendingSyncOperationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueSyncOp(op: PendingSyncOperationEntity)

    @Query("DELETE FROM pending_sync_ops WHERE opId = :opId")
    suspend fun removeSyncOp(opId: String)
}
