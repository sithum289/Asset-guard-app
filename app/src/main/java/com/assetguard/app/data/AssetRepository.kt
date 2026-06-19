package com.assetguard.app.data

import android.util.Log
import java.security.MessageDigest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class AssetRepository(
    private val dao: AssetDao,
    private val remoteService: RemoteAssetService = RemoteAssetService.create(),
    private val firebaseSync: FirebaseAssetSync = FirebaseAssetSync()
) {
    fun searchAssets(query: String): Flow<List<AssetEntity>> = dao.searchAssets(query)

    fun histories(): Flow<List<AssetHistoryEntity>> = dao.histories()

    fun reminders(): Flow<List<ReminderEntity>> = dao.reminders()

    fun users(): Flow<List<UserEntity>> = dao.users()

    fun report(): Flow<DashboardReport> =
        combine(
            dao.totalAssets(),
            dao.assignedAssets(),
            dao.availableAssets(),
            dao.auditedAssets()
        ) { total, assigned, available, audited ->
            DashboardReport(
                totalAssets = total,
                assignedAssets = assigned,
                availableAssets = available,
                auditedAssets = audited,
                missingAuditAssets = total - audited
            )
        }

    suspend fun restoreFromFirebase() {
        syncFirebase {
            val users = firebaseSync.fetchUsers()
            val assets = firebaseSync.fetchAssets()
            val histories = firebaseSync.fetchHistories()
            val reminders = firebaseSync.fetchReminders()

            if (users.isNotEmpty()) dao.upsertUsers(users)
            if (assets.isNotEmpty()) dao.upsertAssets(assets)
            if (histories.isNotEmpty()) dao.upsertHistories(histories)
            if (reminders.isNotEmpty()) dao.upsertReminders(reminders)
        }
    }

    suspend fun register(name: String, email: String, password: String, role: String): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        val existingUser = dao.userByEmail(cleanEmail)
        val savedUser = if (existingUser == null) {
            val user = UserEntity(name = name.trim(), email = cleanEmail, passwordHash = password.trim().sha256(), role = role)
            user.copy(id = dao.insertUser(user))
        } else {
            existingUser.copy(
                name = name.trim().ifBlank { existingUser.name },
                passwordHash = password.trim().takeIf { it.isNotBlank() }?.sha256() ?: existingUser.passwordHash,
                role = role
            ).also { dao.updateUser(it) }
        }
        syncFirebase { firebaseSync.upsertUser(savedUser) }
        return Result.success(savedUser)
    }

    suspend fun login(email: String, password: String): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        var user = dao.userByEmail(cleanEmail)
        if (user == null) {
            restoreFromFirebase()
            user = dao.userByEmail(cleanEmail)
        }
        return when {
            user == null -> Result.failure(IllegalArgumentException("Account not found. Ask Admin to create it."))
            user.passwordHash.isBlank() -> Result.failure(IllegalArgumentException("Account password is missing. Admin must update this account password."))
            user.passwordHash == password.trim().sha256() -> Result.success(user)
            else -> Result.failure(IllegalArgumentException("Invalid email or password"))
        }
    }

    suspend fun deleteUser(user: UserEntity) {
        dao.deleteUser(user)
        syncFirebase { firebaseSync.deleteUser(user) }
    }

    suspend fun saveAsset(asset: AssetEntity, actor: String) {
        val assetId = if (asset.id == 0L) dao.insertAsset(asset) else {
            dao.updateAsset(asset)
            asset.id
        }
        val history = AssetHistoryEntity(
                assetId = assetId,
                assetBarcode = asset.barcode,
                action = if (asset.id == 0L) "Asset added" else "Asset updated",
                actor = actor,
                details = "${asset.name} at ${asset.site}"
            )
        dao.insertHistory(history)
        syncFirebase {
            firebaseSync.upsertAsset(asset.copy(id = assetId))
            firebaseSync.addHistory(history)
        }
    }

    suspend fun deleteAsset(asset: AssetEntity) {
        dao.deleteAsset(asset)
        syncFirebase { firebaseSync.deleteAsset(asset) }
    }

    suspend fun assignAsset(
        barcode: String,
        targetName: String,
        project: String,
        assignType: String,
        assignedBy: String
    ): Result<Unit> {
        val asset = dao.assetByBarcode(barcode.trim())
            ?: return Result.failure(IllegalArgumentException("No asset found for barcode $barcode"))
        val assignment = AssignmentEntity(
                assetId = asset.id,
                assetBarcode = asset.barcode,
                assignedBy = assignedBy,
                assignType = assignType,
                targetName = targetName.trim(),
                projectName = project.trim()
            )
        dao.insertAssignment(assignment)
        val updatedAsset = when (assignType) {
            "Branch to Site Manager" -> asset.copy(
                status = "Assigned to site manager",
                assignedTo = targetName.trim(),
                siteManager = targetName.trim(),
                projectName = project.trim()
            )
            "Site Manager to Employee" -> asset.copy(
                status = "In use by employee",
                assignedTo = targetName.trim(),
                employeeName = targetName.trim(),
                projectName = project.trim()
            )
            else -> asset.copy(status = "Assigned", assignedTo = targetName.trim(), projectName = project.trim())
        }
        dao.updateAsset(updatedAsset)
        val history = AssetHistoryEntity(
                assetId = asset.id,
                assetBarcode = asset.barcode,
                action = assignType,
                actor = assignedBy,
                details = "Assigned to ${targetName.trim()} for ${project.trim()}"
            )
        dao.insertHistory(history)
        syncFirebase {
            firebaseSync.addAssignment(assignment)
            firebaseSync.upsertAsset(updatedAsset)
            firebaseSync.addHistory(history)
        }
        return Result.success(Unit)
    }

    suspend fun updateRepair(
        barcode: String,
        status: String,
        repairDetails: String,
        brokenReason: String,
        repairDate: String,
        deadlineDate: String,
        actor: String
    ): Result<Unit> {
        val asset = dao.assetByBarcode(barcode.trim())
            ?: return Result.failure(IllegalArgumentException("No asset found for barcode $barcode"))
        val updatedAsset = asset.copy(
                status = status,
                repairDetails = repairDetails.trim(),
                brokenReason = brokenReason.trim(),
                repairDate = repairDate.trim(),
                deadlineDate = deadlineDate.trim()
            )
        dao.updateAsset(updatedAsset)
        val history = AssetHistoryEntity(
                assetId = asset.id,
                assetBarcode = asset.barcode,
                action = "Repair status updated",
                actor = actor,
                details = "$status: ${brokenReason.trim()} / ${repairDetails.trim()}"
            )
        dao.insertHistory(history)
        syncFirebase {
            firebaseSync.upsertAsset(updatedAsset)
            firebaseSync.addHistory(history)
        }
        return Result.success(Unit)
    }

    suspend fun addReminder(
        barcode: String,
        title: String,
        deadlineDate: String,
        repairDate: String,
        note: String,
        actor: String
    ): Result<Unit> {
        val asset = dao.assetByBarcode(barcode.trim())
            ?: return Result.failure(IllegalArgumentException("No asset found for barcode $barcode"))
        val reminder = ReminderEntity(
                assetId = asset.id,
                assetBarcode = asset.barcode,
                title = title.trim(),
                deadlineDate = deadlineDate.trim(),
                repairDate = repairDate.trim(),
                note = note.trim(),
                createdBy = actor
            )
        dao.insertReminder(reminder)
        val history = AssetHistoryEntity(
                assetId = asset.id,
                assetBarcode = asset.barcode,
                action = "Reminder added",
                actor = actor,
                details = "$title due $deadlineDate"
            )
        dao.insertHistory(history)
        syncFirebase {
            firebaseSync.addReminder(reminder)
            firebaseSync.addHistory(history)
        }
        return Result.success(Unit)
    }

    suspend fun auditAsset(
        barcode: String,
        verifiedBy: String,
        latitude: Double?,
        longitude: Double?,
        status: String,
        note: String,
        photoUri: String?
    ): Result<Unit> {
        val asset = dao.assetByBarcode(barcode.trim())
            ?: return Result.failure(IllegalArgumentException("No asset found for barcode $barcode"))
        val now = System.currentTimeMillis()
        val audit = AuditEntity(
                assetId = asset.id,
                assetBarcode = asset.barcode,
                verifiedBy = verifiedBy,
                verifiedAt = now,
                latitude = latitude,
                longitude = longitude,
                status = status,
                note = note.trim(),
                photoUri = photoUri
            )
        dao.insertAudit(audit)
        val updatedStatus = when (status) {
            "Missing" -> "Missing after audit"
            "Damaged" -> "Damaged after audit"
            "Needs repair" -> "Needs repair"
            else -> asset.status
        }
        val updatedAsset = asset.copy(
            status = updatedStatus,
            lastAuditAt = now,
            lastAuditLat = latitude,
            lastAuditLng = longitude,
            lastAuditStatus = status,
            lastAuditNote = note.trim(),
            lastAuditPhotoUri = photoUri
        )
        dao.updateAsset(updatedAsset)
        val history = AssetHistoryEntity(
                assetId = asset.id,
                assetBarcode = asset.barcode,
                action = "Asset audited: $status",
                actor = verifiedBy,
                details = "${note.trim().ifBlank { "No note" }} at ${latitude ?: "unknown"}, ${longitude ?: "unknown"}"
            )
        dao.insertHistory(history)
        syncFirebase {
            firebaseSync.addAudit(audit)
            firebaseSync.upsertAsset(updatedAsset)
            firebaseSync.addHistory(history)
        }
        return Result.success(Unit)
    }

    suspend fun managementUpdates(): List<RemotePost> =
        remoteService.fetchManagementUpdates().take(5)
}

private suspend fun syncFirebase(block: suspend () -> Unit) {
    runCatching { block() }
        .onFailure { Log.w("AssetGuardFirebase", "Firebase sync failed", it) }
}

private fun String.sha256(): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(toByteArray())
    return bytes.joinToString("") { "%02x".format(it) }
}
