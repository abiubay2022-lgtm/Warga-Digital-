package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ResidentEntity::class,
        PaymentEntity::class,
        CashFlowEntity::class,
        JimpitanEntity::class,
        PatrolScheduleEntity::class,
        AnnouncementEntity::class,
        PanicAlertEntity::class,
        PrivateMessageEntity::class,
        NotificationEntity::class,
        DomainRecordEntity::class,
        PendingSyncOperationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WargaDatabase : RoomDatabase() {
    abstract fun cacheDao(): WargaCacheDao

    companion object {
        @Volatile
        private var instance: WargaDatabase? = null

        fun getInstance(context: Context): WargaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WargaDatabase::class.java,
                    "warga_digital_cache.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
    }
}
