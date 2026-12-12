package com.example.data

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RelationshipType {
    FAMILY,
    FRIEND,
    WORK,
    OTHER;

    companion object {
        fun fromRaw(raw: String?): RelationshipType =
            entries.firstOrNull { it.name == raw } ?: FRIEND
    }
}

@Entity(tableName = "birthdays")
data class BirthdayEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val name: String,
    val birthDay: Int,
    val birthMonth: Int,
    val birthYear: Int?,
    val relationship: String,
    val colorHex: String,
    val notes: String?,
    val reminderDaysBefore: Int,
    val localCreatedAtMillis: Long,
    val localUpdatedAtMillis: Long
)

@Keep
@IgnoreExtraProperties
data class BirthdayCloudRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val birthDay: Long = 1L,
    val birthMonth: Long = 1L,
    val birthYear: Long? = null,
    val relationship: String = RelationshipType.FRIEND.name,
    val colorHex: String = "#4CC9F0",
    val notes: String? = null,
    val reminderDaysBefore: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BackupSummaryCloudRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val birthdayCount: Long = 0L,
    val deviceName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastBackupAt: Timestamp? = null
)

data class BirthdayUiModel(
    val id: String,
    val name: String,
    val birthDay: Int,
    val birthMonth: Int,
    val birthYear: Int?,
    val relationship: RelationshipType,
    val colorHex: String,
    val notes: String?,
    val reminderDaysBefore: Int,
    val daysUntilNext: Int,
    val currentAge: Int?,
    val turningAge: Int?,
    val isBirthdayToday: Boolean,
    val formattedBirthDate: String,
    val nextWeekdayArabic: String,
    val zodiacArabic: String,
    val zodiacSymbol: String,
    val localUpdatedAtMillis: Long
)
