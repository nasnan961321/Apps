package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackupSummaryCloudRecord
import com.example.data.BirthdayDateUtils
import com.example.data.BirthdayRepository
import com.example.data.BirthdayUiModel
import com.example.data.RelationshipType
import com.example.ui.theme.GlassThemeMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudSummaryState {
    data object Loading : CloudSummaryState
    data class Ready(val summary: BackupSummaryCloudRecord?) : CloudSummaryState
    data class Error(val message: String) : CloudSummaryState
}

enum class SyncOperationStatus {
    IDLE,
    BACKING_UP,
    RESTORING
}

data class UserFeedbackMessage(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val isError: Boolean = false
)

data class MiladiUiState(
    val allBirthdays: List<BirthdayUiModel> = emptyList(),
    val filteredBirthdays: List<BirthdayUiModel> = emptyList(),
    val nextBirthday: BirthdayUiModel? = null,
    val searchQuery: String = "",
    val selectedRelationship: RelationshipType? = null,
    val selectedMonth: Int = BirthdayDateUtils.currentMonth(),
    val glassThemeMode: GlassThemeMode = GlassThemeMode.MIDNIGHT,
    val cloudSummaryState: CloudSummaryState = CloudSummaryState.Loading,
    val syncStatus: SyncOperationStatus = SyncOperationStatus.IDLE,
    val hasPendingLocalChanges: Boolean = false,
    val feedbackMessage: UserFeedbackMessage? = null
) {
    val cloudSummary: BackupSummaryCloudRecord?
        get() = (cloudSummaryState as? CloudSummaryState.Ready)?.summary

    val cloudBirthdayCount: Int
        get() = cloudSummary?.birthdayCount?.toInt() ?: 0
}

class MiladiViewModel(
    private val repository: BirthdayRepository,
    private val currentUserId: String,
    private val deviceName: String
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedRelationship = MutableStateFlow<RelationshipType?>(null)
    private val selectedMonth = MutableStateFlow(BirthdayDateUtils.currentMonth())
    private val glassThemeMode = MutableStateFlow(GlassThemeMode.MIDNIGHT)
    private val syncStatus = MutableStateFlow(SyncOperationStatus.IDLE)
    private val feedbackMessage = MutableStateFlow<UserFeedbackMessage?>(null)
    private val lastSyncedLocalSnapshotMillis = MutableStateFlow<Long?>(null)

    private val localBirthdaysFlow: StateFlow<List<BirthdayUiModel>> =
        repository.observeLocalBirthdays(currentUserId)
            .map { entities ->
                entities
                    .map { BirthdayDateUtils.toUiModel(it) }
                    .sortedWith(compareBy<BirthdayUiModel> { it.daysUntilNext }.thenBy { it.name })
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    private val cloudSummaryFlow: StateFlow<CloudSummaryState> =
        repository.observeBackupSummary(currentUserId)
            .map<BackupSummaryCloudRecord?, CloudSummaryState> { CloudSummaryState.Ready(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing backup summary", rootError)
                emit(CloudSummaryState.Error(rootError.message ?: "تعذر قراءة حالة النسخة السحابية"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = CloudSummaryState.Loading
            )

    private val filtersFlow = combine(
        searchQuery,
        selectedRelationship,
        selectedMonth,
        glassThemeMode
    ) { query, rel, month, theme ->
        FilterParams(query, rel, month, theme)
    }

    private val syncUiFlow = combine(
        syncStatus,
        feedbackMessage,
        lastSyncedLocalSnapshotMillis
    ) { status, feedback, syncedMillis ->
        SyncUiParams(status, feedback, syncedMillis)
    }

    val uiState: StateFlow<MiladiUiState> = combine(
        localBirthdaysFlow,
        cloudSummaryFlow,
        filtersFlow,
        syncUiFlow
    ) { birthdays, cloudState, filters, syncUi ->
        val query = filters.query.trim()
        val filtered = birthdays.filter { item ->
            val matchesRel = filters.relationship == null || item.relationship == filters.relationship
            val matchesQuery = query.isEmpty() ||
                item.name.contains(query, ignoreCase = true) ||
                (item.notes?.contains(query, ignoreCase = true) == true) ||
                item.zodiacArabic.contains(query, ignoreCase = true)
            matchesRel && matchesQuery
        }

        val summary = (cloudState as? CloudSummaryState.Ready)?.summary
        val cloudTimeMillis = summary?.lastBackupAt?.toDate()?.time
        val maxLocalUpdateMillis = birthdays.maxOfOrNull { it.localUpdatedAtMillis }
        val effectiveSyncedMillis = maxOf(
            cloudTimeMillis ?: 0L,
            syncUi.lastSyncedMillis ?: 0L
        )
        val cloudCount = summary?.birthdayCount?.toInt() ?: 0
        val pendingChanges = when {
            birthdays.isEmpty() && cloudCount == 0 -> false
            summary == null && birthdays.isNotEmpty() -> true
            birthdays.size != cloudCount -> true
            maxLocalUpdateMillis != null && effectiveSyncedMillis > 0L ->
                maxLocalUpdateMillis > effectiveSyncedMillis + 2_000L
            else -> false
        }

        MiladiUiState(
            allBirthdays = birthdays,
            filteredBirthdays = filtered,
            nextBirthday = birthdays.firstOrNull(),
            searchQuery = filters.query,
            selectedRelationship = filters.relationship,
            selectedMonth = filters.month,
            glassThemeMode = filters.theme,
            cloudSummaryState = cloudState,
            syncStatus = syncUi.status,
            hasPendingLocalChanges = pendingChanges,
            feedbackMessage = syncUi.feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MiladiUiState()
    )

    val glassThemeState: StateFlow<GlassThemeMode> = glassThemeMode.asStateFlow()

    fun setSearchQuery(value: String) {
        searchQuery.value = value
    }

    fun setRelationshipFilter(relationship: RelationshipType?) {
        selectedRelationship.value = relationship
    }

    fun setSelectedMonth(month: Int) {
        selectedMonth.value = month.coerceIn(1, 12)
    }

    fun setGlassTheme(mode: GlassThemeMode) {
        glassThemeMode.value = mode
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }

    fun saveBirthday(
        existingId: String?,
        name: String,
        birthDay: Int,
        birthMonth: Int,
        birthYear: Int?,
        relationship: RelationshipType,
        colorHex: String,
        notes: String?,
        reminderDaysBefore: Int,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.saveLocalBirthday(
                userId = currentUserId,
                existingId = existingId,
                name = name,
                birthDay = birthDay,
                birthMonth = birthMonth,
                birthYear = birthYear,
                relationship = relationship,
                colorHex = colorHex,
                notes = notes,
                reminderDaysBefore = reminderDaysBefore
            )
            result.onSuccess {
                onComplete()
            }.onFailure { err ->
                feedbackMessage.value = UserFeedbackMessage(
                    text = err.localizedMessage ?: "تعذر حفظ عيد الميلاد",
                    isError = true
                )
            }
        }
    }

    fun deleteBirthday(birthdayId: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteLocalBirthday(currentUserId, birthdayId)
            result.onSuccess {
                onComplete()
            }.onFailure { err ->
                feedbackMessage.value = UserFeedbackMessage(
                    text = err.localizedMessage ?: "تعذر حذف السجل",
                    isError = true
                )
            }
        }
    }

    fun triggerCloudBackup(
        successTemplate: (Int) -> String,
        errorTemplate: (String) -> String
    ) {
        if (syncStatus.value != SyncOperationStatus.IDLE) return
        viewModelScope.launch {
            syncStatus.value = SyncOperationStatus.BACKING_UP
            val result = repository.backupToCloud(currentUserId, deviceName)
            syncStatus.value = SyncOperationStatus.IDLE
            result.onSuccess { count ->
                lastSyncedLocalSnapshotMillis.value = System.currentTimeMillis()
                feedbackMessage.value = UserFeedbackMessage(
                    text = successTemplate(count),
                    isError = false
                )
            }.onFailure { err ->
                feedbackMessage.value = UserFeedbackMessage(
                    text = errorTemplate(err.localizedMessage ?: "خطأ غير متوقع"),
                    isError = true
                )
            }
        }
    }

    fun triggerCloudRestore(
        successTemplate: (Int) -> String,
        emptyMessage: String,
        errorTemplate: (String) -> String
    ) {
        if (syncStatus.value != SyncOperationStatus.IDLE) return
        viewModelScope.launch {
            syncStatus.value = SyncOperationStatus.RESTORING
            val result = repository.restoreFromCloud(currentUserId)
            syncStatus.value = SyncOperationStatus.IDLE
            result.onSuccess { count ->
                lastSyncedLocalSnapshotMillis.value = System.currentTimeMillis()
                feedbackMessage.value = UserFeedbackMessage(
                    text = if (count > 0) successTemplate(count) else emptyMessage,
                    isError = false
                )
            }.onFailure { err ->
                feedbackMessage.value = UserFeedbackMessage(
                    text = errorTemplate(err.localizedMessage ?: "خطأ غير متوقع"),
                    isError = true
                )
            }
        }
    }

    private data class FilterParams(
        val query: String,
        val relationship: RelationshipType?,
        val month: Int,
        val theme: GlassThemeMode
    )

    private data class SyncUiParams(
        val status: SyncOperationStatus,
        val feedback: UserFeedbackMessage?,
        val lastSyncedMillis: Long?
    )

    private companion object {
        const val TAG = "MiladiVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
