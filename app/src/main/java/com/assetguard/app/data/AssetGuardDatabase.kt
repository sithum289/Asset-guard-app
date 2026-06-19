package com.assetguard.app.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        AssetEntity::class,
        AssignmentEntity::class,
        AuditEntity::class,
        AssetHistoryEntity::class,
        ReminderEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AssetGuardDatabase : RoomDatabase() {
    abstract fun assetDao(): AssetDao
}
