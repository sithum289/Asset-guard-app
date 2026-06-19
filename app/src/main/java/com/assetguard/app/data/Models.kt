package com.assetguard.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val passwordHash: String,
    val role: String = "Admin",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val serialNumber: String,
    val purchaseDate: String,
    val site: String,
    val barcode: String,
    val imageUri: String? = null,
    val photoUris: String = "",
    val status: String = "Available",
    val assignedTo: String? = null,
    val branchManager: String? = null,
    val siteManager: String? = null,
    val employeeName: String? = null,
    val projectName: String? = null,
    val repairDetails: String? = null,
    val brokenReason: String? = null,
    val repairDate: String? = null,
    val deadlineDate: String? = null,
    val lastAuditAt: Long? = null,
    val lastAuditLat: Double? = null,
    val lastAuditLng: Double? = null,
    val lastAuditStatus: String? = null,
    val lastAuditNote: String? = null,
    val lastAuditPhotoUri: String? = null
)

@Entity(tableName = "assignments")
data class AssignmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetId: Long,
    val assetBarcode: String,
    val assignedBy: String,
    val assignType: String,
    val targetName: String,
    val projectName: String,
    val assignedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audits")
data class AuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetId: Long,
    val assetBarcode: String,
    val verifiedBy: String,
    val verifiedAt: Long = System.currentTimeMillis(),
    val latitude: Double?,
    val longitude: Double?,
    val status: String = "Present",
    val note: String = "",
    val photoUri: String? = null
)

@Entity(tableName = "asset_history")
data class AssetHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetId: Long,
    val assetBarcode: String,
    val action: String,
    val actor: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val assetId: Long,
    val assetBarcode: String,
    val title: String,
    val deadlineDate: String,
    val repairDate: String,
    val note: String,
    val createdBy: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class DashboardReport(
    val totalAssets: Int = 0,
    val assignedAssets: Int = 0,
    val availableAssets: Int = 0,
    val auditedAssets: Int = 0,
    val missingAuditAssets: Int = 0
)

@JsonClass(generateAdapter = true)
data class RemotePost(
    val id: Int,
    val title: String,
    val body: String
)
