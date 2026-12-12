package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class BirthdayRepository(
    private val dao: BirthdayDao,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    fun observeLocalBirthdays(userId: String): Flow<List<BirthdayEntity>> =
        dao.observeByOwner(userId)

    suspend fun saveLocalBirthday(
        userId: String,
        existingId: String?,
        name: String,
        birthDay: Int,
        birthMonth: Int,
        birthYear: Int?,
        relationship: RelationshipType,
        colorHex: String,
        notes: String?,
        reminderDaysBefore: Int
    ): Result<Unit> {
        return try {
            val trimmedName = name.trim()
            require(trimmedName.length in 1..80) { "Name must be 1..80 chars" }
            require(birthMonth in 1..12) { "Month must be 1..12" }
            val maxDay = BirthdayDateUtils.daysInMonth(birthMonth, birthYear)
            require(birthDay in 1..maxDay) { "Day must be valid for month" }
            if (birthYear != null) {
                require(birthYear in 1900..2100) { "Year must be 1900..2100" }
            }
            val cleanedNotes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
            val safeColor = if (HEX_COLOR_REGEX.matches(colorHex)) colorHex else "#4CC9F0"
            val safeReminder = reminderDaysBefore.coerceIn(0, 30)
            val now = System.currentTimeMillis()
            val id = existingId?.takeIf { ID_REGEX.matches(it) }
                ?: "bday_${UUID.randomUUID().toString().replace("-", "")}"

            val existing = dao.getAllByOwner(userId).firstOrNull { it.id == id }
            val entity = BirthdayEntity(
                id = id,
                ownerUid = userId,
                name = trimmedName,
                birthDay = birthDay,
                birthMonth = birthMonth,
                birthYear = birthYear,
                relationship = relationship.name,
                colorHex = safeColor,
                notes = cleanedNotes,
                reminderDaysBefore = safeReminder,
                localCreatedAtMillis = existing?.localCreatedAtMillis ?: now,
                localUpdatedAtMillis = now
            )
            dao.upsert(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteLocalBirthday(userId: String, birthdayId: String): Result<Unit> {
        return try {
            require(birthdayId.isNotBlank()) { "Birthday ID must not be blank" }
            dao.deleteById(userId, birthdayId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeBackupSummary(userId: String): Flow<BackupSummaryCloudRecord?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/backup_meta/summary"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("backup_meta")
                .document("summary")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            BackupSummaryCloudRecord::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun backupToCloud(userId: String, deviceName: String): Result<Int> {
        val basePath = "users/$userId/birthdays"
        return try {
            val uid = requireUserId(userId)
            val localItems = dao.getAllByOwner(uid)
            val birthdaysCollection = db.collection("users").document(uid).collection("birthdays")

            // Inspect existing cloud documents so creates vs partial updates preserve immutable createdAt
            val existingSnapshot = birthdaysCollection.get().await()
            val existingIds = existingSnapshot.documents.map { it.id }.toSet()
            val localIds = localItems.map { it.id }.toSet()
            val deletedIds = existingIds - localIds

            // Build atomic batch operations (chunked to respect Firestore 500-op batch limit)
            val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()

            for (item in localItems) {
                if (!ID_REGEX.matches(item.id)) continue
                val docRef = birthdaysCollection.document(item.id)
                val safeName = item.name.trim().take(80).ifBlank { "صديق" }
                val safeMonth = item.birthMonth.coerceIn(1, 12)
                val safeDay = item.birthDay.coerceIn(1, 31)
                val safeYear = item.birthYear?.takeIf { it in 1900..2100 }
                val safeRel = RelationshipType.fromRaw(item.relationship).name
                val safeColor = if (HEX_COLOR_REGEX.matches(item.colorHex)) item.colorHex else "#4CC9F0"
                val safeNotes = item.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
                val safeReminder = item.reminderDaysBefore.coerceIn(0, 30)

                if (item.id in existingIds) {
                    val updatePayload = mutableMapOf<String, Any>(
                        "name" to safeName,
                        "birthDay" to safeDay,
                        "birthMonth" to safeMonth,
                        "birthYear" to (safeYear ?: FieldValue.delete()),
                        "relationship" to safeRel,
                        "colorHex" to safeColor,
                        "notes" to (safeNotes ?: FieldValue.delete()),
                        "reminderDaysBefore" to safeReminder,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    ops.add { batch -> batch.update(docRef, updatePayload) }
                } else {
                    val createPayload = mapOf<String, Any?>(
                        "userId" to uid,
                        "name" to safeName,
                        "birthDay" to safeDay,
                        "birthMonth" to safeMonth,
                        "birthYear" to safeYear,
                        "relationship" to safeRel,
                        "colorHex" to safeColor,
                        "notes" to safeNotes,
                        "reminderDaysBefore" to safeReminder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    ops.add { batch -> batch.set(docRef, createPayload) }
                }
            }

            for (deletedId in deletedIds) {
                if (!ID_REGEX.matches(deletedId)) continue
                val docRef = birthdaysCollection.document(deletedId)
                ops.add { batch -> batch.delete(docRef) }
            }

            ops.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { applyOp -> applyOp(batch) }
                batch.commit().await()
            }

            // Update or create backup summary metadata document
            val summaryRef = db.collection("users")
                .document(uid)
                .collection("backup_meta")
                .document("summary")
            val summaryExists = summaryRef.get().await().exists()
            val safeDevice = deviceName.trim().take(100).ifBlank { "Android" }
            val safeCount = localItems.size.coerceIn(0, 2000)

            if (summaryExists) {
                summaryRef.update(
                    mapOf(
                        "birthdayCount" to safeCount,
                        "deviceName" to safeDevice,
                        "lastBackupAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                summaryRef.set(
                    mapOf(
                        "userId" to uid,
                        "birthdayCount" to safeCount,
                        "deviceName" to safeDevice,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "lastBackupAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(localItems.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    suspend fun restoreFromCloud(userId: String): Result<Int> {
        val path = "users/$userId/birthdays"
        return try {
            val uid = requireUserId(userId)
            val snapshot = db.collection("users")
                .document(uid)
                .collection("birthdays")
                .get()
                .await()

            val records = snapshot.toObjects(
                BirthdayCloudRecord::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            val now = System.currentTimeMillis()
            val restoredEntities = records.mapNotNull { record ->
                val cleanId = record.id.takeIf { ID_REGEX.matches(it) } ?: return@mapNotNull null
                val cleanName = record.name.trim().take(80).ifBlank { return@mapNotNull null }
                val month = record.birthMonth.toInt().coerceIn(1, 12)
                val year = record.birthYear?.toInt()?.takeIf { it in 1900..2100 }
                val day = record.birthDay.toInt().coerceIn(1, BirthdayDateUtils.daysInMonth(month, year))
                val rel = RelationshipType.fromRaw(record.relationship).name
                val color = if (HEX_COLOR_REGEX.matches(record.colorHex)) record.colorHex else "#4CC9F0"
                val notes = record.notes?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
                val reminder = record.reminderDaysBefore.toInt().coerceIn(0, 30)
                val createdMillis = record.createdAt?.toDate()?.time ?: now
                val updatedMillis = record.updatedAt?.toDate()?.time ?: now

                BirthdayEntity(
                    id = cleanId,
                    ownerUid = uid,
                    name = cleanName,
                    birthDay = day,
                    birthMonth = month,
                    birthYear = year,
                    relationship = rel,
                    colorHex = color,
                    notes = notes,
                    reminderDaysBefore = reminder,
                    localCreatedAtMillis = createdMillis,
                    localUpdatedAtMillis = updatedMillis
                )
            }

            if (restoredEntities.isNotEmpty()) {
                dao.replaceAllForOwner(uid, restoredEntities)
            }
            Result.success(restoredEntities.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    private companion object {
        val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
        val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$")
    }
}
