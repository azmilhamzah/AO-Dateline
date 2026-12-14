package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.KronoSfx
import com.example.audio.KronoSoundEngine
import com.example.data.DeadlineDateUtils
import com.example.data.TaskPriority
import com.example.data.TaskRepository
import com.example.data.WorkTask
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class DashboardTab(val label: String) {
    SEMUA("SEMUA"),
    UTAMA("UTAMA"),
    SELESAI("SELESAI")
}

enum class SortMode(val label: String) {
    PRIORITI("PRIORITI A-E"),
    DATELINE("DATELINE TERDEKAT")
}

class TaskViewModel(
    private val repository: TaskRepository,
    private val currentUserId: String,
    val soundEngine: KronoSoundEngine
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(DashboardTab.SEMUA)
    val selectedTab: StateFlow<DashboardTab> = _selectedTab.asStateFlow()

    private val _sortMode = MutableStateFlow(SortMode.PRIORITI)
    val sortMode: StateFlow<SortMode> = _sortMode.asStateFlow()

    private val _heroIndex = MutableStateFlow(0)
    val heroIndex: StateFlow<Int> = _heroIndex.asStateFlow()

    private val _sfxEnabled = MutableStateFlow(true)
    val sfxEnabled: StateFlow<Boolean> = _sfxEnabled.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    val tasksState: StateFlow<UiState<List<WorkTask>>> = repository.observeTasks(currentUserId)
        .map<List<WorkTask>, UiState<List<WorkTask>>> { rawList ->
            val sorted = rawList.sortedWith(
                compareBy<WorkTask> { it.completed }
                    .thenBy { it.priorityEnum.rankOrder }
                    .thenBy { it.deadlineEpochMillis }
                    .thenBy { it.sortOrder }
            )
            UiState.Success(sorted)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing tasks", rootError)
            emit(UiState.Error(rootError.message ?: "Gagal memuatkan senarai kerja"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureSeededForUser(currentUserId)
        }
        viewModelScope.launch {
            repository.observeUserMeta(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing meta", firestoreError ?: error)
                }
                .collect { meta ->
                    if (meta != null) {
                        _sfxEnabled.value = meta.sfxEnabled
                        soundEngine.enabled = meta.sfxEnabled
                    }
                }
        }
    }

    fun selectTab(tab: DashboardTab) {
        soundEngine.play(KronoSfx.TAP)
        _selectedTab.value = tab
        _heroIndex.value = 0
    }

    fun toggleSortMode() {
        soundEngine.play(KronoSfx.TAP)
        _sortMode.value = if (_sortMode.value == SortMode.PRIORITI) {
            SortMode.DATELINE
        } else {
            SortMode.PRIORITI
        }
        _heroIndex.value = 0
    }

    fun stepHeroIndex(delta: Int, totalCount: Int) {
        if (totalCount <= 0) return
        soundEngine.play(KronoSfx.TAP)
        val next = (_heroIndex.value + delta).mod(totalCount)
        _heroIndex.value = next
    }

    fun setHeroIndex(index: Int) {
        soundEngine.play(KronoSfx.TAP)
        _heroIndex.value = index.coerceAtLeast(0)
    }

    fun toggleSfx() {
        val next = !_sfxEnabled.value
        _sfxEnabled.value = next
        soundEngine.enabled = next
        if (next) {
            soundEngine.play(KronoSfx.TAP)
        }
        viewModelScope.launch {
            repository.setSfxEnabled(next)
        }
    }

    fun changePriority(task: WorkTask, newPriority: TaskPriority) {
        if (task.priorityEnum == newPriority) {
            soundEngine.playPriority(newPriority.code)
            return
        }
        soundEngine.playPriority(newPriority.code)
        viewModelScope.launch {
            repository.updatePriority(task.id, newPriority).onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal mengemas kini prioriti"
            }
        }
    }

    fun shiftDeadlineDays(task: WorkTask, deltaDays: Int) {
        soundEngine.play(KronoSfx.DEADLINE_SHIFT)
        val newMillis = DeadlineDateUtils.shiftDays(task.deadlineEpochMillis, deltaDays)
        val newLabel = DeadlineDateUtils.formatShortDate(newMillis)
        val oldLabel = task.deadlineLabel.ifBlank { DeadlineDateUtils.formatShortDate(task.deadlineEpochMillis) }
        viewModelScope.launch {
            repository.updateDeadline(
                taskId = task.id,
                newDeadlineMillis = newMillis,
                newDeadlineLabel = newLabel,
                previousDeadlineLabel = oldLabel
            ).onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal mengemas kini tarikh akhir"
            }
        }
    }

    fun setDeadlineDate(task: WorkTask, newMillis: Long, customLabel: String? = null) {
        soundEngine.play(KronoSfx.DEADLINE_SHIFT)
        val resolvedLabel = customLabel?.takeIf { it.isNotBlank() }
            ?: DeadlineDateUtils.formatShortDate(newMillis)
        val oldLabel = task.deadlineLabel.ifBlank { DeadlineDateUtils.formatShortDate(task.deadlineEpochMillis) }
        viewModelScope.launch {
            repository.updateDeadline(
                taskId = task.id,
                newDeadlineMillis = newMillis,
                newDeadlineLabel = resolvedLabel,
                previousDeadlineLabel = oldLabel
            ).onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal menukar tarikh akhir"
            }
        }
    }

    fun toggleCompleted(task: WorkTask) {
        val next = !task.completed
        soundEngine.play(if (next) KronoSfx.COMPLETE else KronoSfx.TAP)
        viewModelScope.launch {
            repository.toggleCompleted(task.id, next).onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal mengemas kini status kerja"
            }
        }
    }

    fun addTask(
        title: String,
        priority: TaskPriority,
        deadlineMillis: Long,
        notes: String,
        currentCount: Int
    ) {
        soundEngine.play(KronoSfx.COMPLETE)
        val label = DeadlineDateUtils.formatShortDate(deadlineMillis)
        viewModelScope.launch {
            repository.addTask(
                title = title,
                priority = priority,
                deadlineMillis = deadlineMillis,
                deadlineLabel = label,
                notes = notes,
                sortOrder = currentCount.toLong()
            ).onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal menambah kerja baharu"
            }
        }
    }

    fun updateTaskDetails(
        task: WorkTask,
        title: String,
        priority: TaskPriority,
        deadlineMillis: Long,
        notes: String
    ) {
        soundEngine.play(KronoSfx.DEADLINE_SHIFT)
        val newLabel = DeadlineDateUtils.formatShortDate(deadlineMillis)
        val oldLabel = if (deadlineMillis != task.deadlineEpochMillis) {
            task.deadlineLabel.ifBlank { DeadlineDateUtils.formatShortDate(task.deadlineEpochMillis) }
        } else {
            task.previousDeadlineLabel
        }
        viewModelScope.launch {
            repository.updateFullTask(
                taskId = task.id,
                title = title,
                priority = priority,
                deadlineMillis = deadlineMillis,
                deadlineLabel = newLabel,
                previousDeadlineLabel = oldLabel,
                notes = notes,
                completed = task.completed,
                sortOrder = task.sortOrder
            ).onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal menyimpan perubahan"
            }
        }
    }

    fun deleteTask(taskId: String) {
        soundEngine.play(KronoSfx.TAP)
        viewModelScope.launch {
            repository.deleteTask(taskId).onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Gagal memadam kerja"
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private companion object {
        const val TAG = "TaskViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
