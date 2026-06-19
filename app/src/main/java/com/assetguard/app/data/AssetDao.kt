package com.assetguard.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AssetDao {
    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun users(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE lower(email) = lower(:email) LIMIT 1")
    suspend fun userByEmail(email: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    @Delete
    suspend fun deleteUser(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsers(users: List<UserEntity>)

    @Query(
        """
        SELECT * FROM assets
        WHERE name LIKE '%' || :query || '%'
           OR category LIKE '%' || :query || '%'
           OR serialNumber LIKE '%' || :query || '%'
           OR site LIKE '%' || :query || '%'
           OR barcode LIKE '%' || :query || '%'
        ORDER BY name
        """
    )
    fun searchAssets(query: String): Flow<List<AssetEntity>>

    @Query("SELECT * FROM assets WHERE barcode = :barcode LIMIT 1")
    suspend fun assetByBarcode(barcode: String): AssetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: AssetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssets(assets: List<AssetEntity>)

    @Update
    suspend fun updateAsset(asset: AssetEntity)

    @Delete
    suspend fun deleteAsset(asset: AssetEntity)

    @Insert
    suspend fun insertAssignment(assignment: AssignmentEntity): Long

    @Insert
    suspend fun insertAudit(audit: AuditEntity): Long

    @Insert
    suspend fun insertHistory(history: AssetHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistories(histories: List<AssetHistoryEntity>)

    @Insert
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminders(reminders: List<ReminderEntity>)

    @Query("SELECT * FROM asset_history ORDER BY createdAt DESC")
    fun histories(): Flow<List<AssetHistoryEntity>>

    @Query("SELECT * FROM reminders ORDER BY deadlineDate ASC, createdAt DESC")
    fun reminders(): Flow<List<ReminderEntity>>

    @Query("SELECT COUNT(*) FROM assets")
    fun totalAssets(): Flow<Int>

    @Query("SELECT COUNT(*) FROM assets WHERE status = 'Assigned'")
    fun assignedAssets(): Flow<Int>

    @Query("SELECT COUNT(*) FROM assets WHERE status = 'Available'")
    fun availableAssets(): Flow<Int>

    @Query("SELECT COUNT(*) FROM assets WHERE lastAuditAt IS NOT NULL")
    fun auditedAssets(): Flow<Int>
}
