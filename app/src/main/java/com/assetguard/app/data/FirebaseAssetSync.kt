package com.assetguard.app.data

import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

class FirebaseAssetSync(
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
) {
    private val root = database.reference.child("asset_guard")

    suspend fun upsertUser(user: UserEntity) {
        root.child("users").child(user.id.key()).setValue(user.toFirebaseMap()).await()
    }

    suspend fun deleteUser(user: UserEntity) {
        root.child("users").child(user.id.key()).removeValue().await()
    }

    suspend fun upsertAsset(asset: AssetEntity) {
        root.child("assets").child(asset.id.key(asset.barcode)).setValue(asset.toFirebaseMap()).await()
    }

    suspend fun deleteAsset(asset: AssetEntity) {
        root.child("assets").child(asset.id.key(asset.barcode)).removeValue().await()
    }

    suspend fun addAssignment(assignment: AssignmentEntity) {
        root.child("assignments").push().setValue(assignment.toFirebaseMap()).await()
    }

    suspend fun addAudit(audit: AuditEntity) {
        root.child("audits").push().setValue(audit.toFirebaseMap()).await()
    }

    suspend fun addHistory(history: AssetHistoryEntity) {
        root.child("asset_history").push().setValue(history.toFirebaseMap()).await()
    }

    suspend fun addReminder(reminder: ReminderEntity) {
        root.child("reminders").push().setValue(reminder.toFirebaseMap()).await()
    }

    suspend fun fetchUsers(): List<UserEntity> =
        root.child("users").get().await().children.mapNotNull { it.value.asMap()?.toUserEntity() }

    suspend fun fetchAssets(): List<AssetEntity> =
        root.child("assets").get().await().children.mapNotNull { it.value.asMap()?.toAssetEntity() }

    suspend fun fetchHistories(): List<AssetHistoryEntity> =
        root.child("asset_history").get().await().children.mapNotNull { it.value.asMap()?.toHistoryEntity() }

    suspend fun fetchReminders(): List<ReminderEntity> =
        root.child("reminders").get().await().children.mapNotNull { it.value.asMap()?.toReminderEntity() }
}

private fun Long.key(fallback: String = ""): String =
    if (this > 0) toString() else fallback.firebaseKey()

private fun String.firebaseKey(): String =
    filterNot { it in ".#$[]/" }.ifBlank { "unknown" }

private fun UserEntity.toFirebaseMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "name" to name,
    "email" to email,
    "passwordHash" to passwordHash,
    "role" to role,
    "createdAt" to createdAt
)

private fun AssetEntity.toFirebaseMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "name" to name,
    "category" to category,
    "serialNumber" to serialNumber,
    "purchaseDate" to purchaseDate,
    "site" to site,
    "barcode" to barcode,
    "imageUri" to imageUri,
    "photoUris" to photoUris,
    "status" to status,
    "assignedTo" to assignedTo,
    "branchManager" to branchManager,
    "siteManager" to siteManager,
    "employeeName" to employeeName,
    "projectName" to projectName,
    "repairDetails" to repairDetails,
    "brokenReason" to brokenReason,
    "repairDate" to repairDate,
    "deadlineDate" to deadlineDate,
    "lastAuditAt" to lastAuditAt,
    "lastAuditLat" to lastAuditLat,
    "lastAuditLng" to lastAuditLng,
    "lastAuditStatus" to lastAuditStatus,
    "lastAuditNote" to lastAuditNote,
    "lastAuditPhotoUri" to lastAuditPhotoUri
)

private fun AssignmentEntity.toFirebaseMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "assetId" to assetId,
    "assetBarcode" to assetBarcode,
    "assignedBy" to assignedBy,
    "assignType" to assignType,
    "targetName" to targetName,
    "projectName" to projectName,
    "assignedAt" to assignedAt
)

private fun AuditEntity.toFirebaseMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "assetId" to assetId,
    "assetBarcode" to assetBarcode,
    "verifiedBy" to verifiedBy,
    "verifiedAt" to verifiedAt,
    "latitude" to latitude,
    "longitude" to longitude,
    "status" to status,
    "note" to note,
    "photoUri" to photoUri
)

private fun AssetHistoryEntity.toFirebaseMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "assetId" to assetId,
    "assetBarcode" to assetBarcode,
    "action" to action,
    "actor" to actor,
    "details" to details,
    "createdAt" to createdAt
)

private fun Any?.asMap(): Map<String, Any?>? =
    (this as? Map<*, *>)?.mapKeys { it.key.toString() }

private fun Map<String, Any?>.text(key: String): String =
    this[key]?.toString().orEmpty()

private fun Map<String, Any?>.nullableText(key: String): String? =
    this[key]?.toString()

private fun Map<String, Any?>.long(key: String): Long =
    when (val value = this[key]) {
        is Number -> value.toLong()
        is String -> value.toLongOrNull() ?: 0L
        else -> 0L
    }

private fun Map<String, Any?>.nullableLong(key: String): Long? =
    when (val value = this[key]) {
        is Number -> value.toLong()
        is String -> value.toLongOrNull()
        else -> null
    }

private fun Map<String, Any?>.nullableDouble(key: String): Double? =
    when (val value = this[key]) {
        is Number -> value.toDouble()
        is String -> value.toDoubleOrNull()
        else -> null
    }

private fun Map<String, Any?>.toUserEntity(): UserEntity =
    UserEntity(
        id = long("id"),
        name = text("name"),
        email = text("email"),
        passwordHash = text("passwordHash"),
        role = text("role").ifBlank { "Site Manager" },
        createdAt = long("createdAt")
    )

private fun Map<String, Any?>.toAssetEntity(): AssetEntity =
    AssetEntity(
        id = long("id"),
        name = text("name"),
        category = text("category"),
        serialNumber = text("serialNumber"),
        purchaseDate = text("purchaseDate"),
        site = text("site"),
        barcode = text("barcode"),
        imageUri = nullableText("imageUri"),
        photoUris = text("photoUris"),
        status = text("status").ifBlank { "Available" },
        assignedTo = nullableText("assignedTo"),
        branchManager = nullableText("branchManager"),
        siteManager = nullableText("siteManager"),
        employeeName = nullableText("employeeName"),
        projectName = nullableText("projectName"),
        repairDetails = nullableText("repairDetails"),
        brokenReason = nullableText("brokenReason"),
        repairDate = nullableText("repairDate"),
        deadlineDate = nullableText("deadlineDate"),
        lastAuditAt = nullableLong("lastAuditAt"),
        lastAuditLat = nullableDouble("lastAuditLat"),
        lastAuditLng = nullableDouble("lastAuditLng"),
        lastAuditStatus = nullableText("lastAuditStatus"),
        lastAuditNote = nullableText("lastAuditNote"),
        lastAuditPhotoUri = nullableText("lastAuditPhotoUri")
    )

private fun Map<String, Any?>.toHistoryEntity(): AssetHistoryEntity =
    AssetHistoryEntity(
        id = long("id"),
        assetId = long("assetId"),
        assetBarcode = text("assetBarcode"),
        action = text("action"),
        actor = text("actor"),
        details = text("details"),
        createdAt = long("createdAt")
    )

private fun Map<String, Any?>.toReminderEntity(): ReminderEntity =
    ReminderEntity(
        id = long("id"),
        assetId = long("assetId"),
        assetBarcode = text("assetBarcode"),
        title = text("title"),
        deadlineDate = text("deadlineDate"),
        repairDate = text("repairDate"),
        note = text("note"),
        createdBy = text("createdBy"),
        createdAt = long("createdAt")
    )

private fun ReminderEntity.toFirebaseMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "assetId" to assetId,
    "assetBarcode" to assetBarcode,
    "title" to title,
    "deadlineDate" to deadlineDate,
    "repairDate" to repairDate,
    "note" to note,
    "createdBy" to createdBy,
    "createdAt" to createdAt
)
