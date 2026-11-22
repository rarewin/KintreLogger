package org.tirasweel.kintrelogger.ui.daily

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.tirasweel.kintrelogger.data.backup.DataBackupManager
import org.tirasweel.kintrelogger.data.entity.ExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSetEntity
import org.tirasweel.kintrelogger.data.relation.WorkoutSessionWithDetails
import org.tirasweel.kintrelogger.data.repository.ExerciseRepository
import org.tirasweel.kintrelogger.data.repository.WorkoutRepository
import org.tirasweel.kintrelogger.ui.components.toIsoString
import java.io.IOException
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class DailyWorkoutViewModel(
    private val workoutRepository: WorkoutRepository,
    private val exerciseRepository: ExerciseRepository,
    private val dataBackupManager: DataBackupManager
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _backupEvent = MutableStateFlow<String?>(null)
    val backupEvent: StateFlow<String?> = _backupEvent.asStateFlow()

    private val _isBackupProcessing = MutableStateFlow(false)
    val isBackupProcessing: StateFlow<Boolean> = _isBackupProcessing.asStateFlow()

    val currentSessionWithDetails: StateFlow<WorkoutSessionWithDetails?> = _selectedDate
        .flatMapLatest { date ->
            workoutRepository.getWorkoutSessionWithDetails(date.toIsoString())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val allExercises: StateFlow<List<ExerciseEntity>> = exerciseRepository
        .getAllExercises()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun changeDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun goToPreviousDay() {
        _selectedDate.value = _selectedDate.value.minusDays(1)
    }

    fun goToNextDay() {
        _selectedDate.value = _selectedDate.value.plusDays(1)
    }

    fun goToToday() {
        _selectedDate.value = LocalDate.now()
    }

    fun addExerciseToDaily(exerciseId: Long) {
        viewModelScope.launch {
            val dateStr = _selectedDate.value.toIsoString()
            workoutRepository.addExerciseToSession(dateStr, exerciseId)
        }
    }

    fun removeExerciseFromDaily(workoutExerciseId: Long) {
        viewModelScope.launch {
            workoutRepository.removeExerciseFromSession(workoutExerciseId)
        }
    }

    fun addSet(workoutExerciseId: Long, weightKg: Double, reps: Int, memo: String = "") {
        addSets(workoutExerciseId, weightKg, reps, setCount = 1, memo)
    }

    fun addSets(workoutExerciseId: Long, weightKg: Double, reps: Int, setCount: Int = 1, memo: String = "") {
        viewModelScope.launch {
            workoutRepository.addSetsToExercise(workoutExerciseId, weightKg, reps, setCount, memo)
        }
    }

    fun updateSet(set: WorkoutSetEntity) {
        viewModelScope.launch {
            workoutRepository.updateSet(set)
        }
    }

    fun removeSet(setId: Long) {
        viewModelScope.launch {
            workoutRepository.removeSet(setId)
        }
    }

    fun updateSessionMemo(memo: String) {
        viewModelScope.launch {
            val dateStr = _selectedDate.value.toIsoString()
            workoutRepository.updateSessionMemo(dateStr, memo)
        }
    }

    fun exportData(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _isBackupProcessing.value = true
            val result = runCatching {
                contentResolver.openOutputStream(uri)?.use { outputStream ->
                    dataBackupManager.exportData(outputStream).getOrThrow()
                } ?: throw IOException("保存先のファイルを開けませんでした")
            }
            _isBackupProcessing.value = false
            if (result.isSuccess) {
                _backupEvent.value = "データをエクスポートしました"
            } else {
                _backupEvent.value = "エクスポートに失敗しました: ${result.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    fun importData(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _isBackupProcessing.value = true
            val result = runCatching {
                contentResolver.openInputStream(uri)?.use { inputStream ->
                    dataBackupManager.importData(inputStream).getOrThrow()
                } ?: throw IOException("指定されたファイルを開けませんでした")
            }
            _isBackupProcessing.value = false
            result.onSuccess { summary ->
                _backupEvent.value = "インポート完了: ${summary.importedSessionsCount}件の記録（新規種目 ${summary.newExercisesCount}件）"
            }.onFailure { e ->
                _backupEvent.value = "インポートに失敗しました: ${e.localizedMessage}"
            }
        }
    }

    fun clearBackupEvent() {
        _backupEvent.value = null
    }

    suspend fun getLastRecordedSetForExercise(exerciseId: Long): WorkoutSetEntity? {
        return workoutRepository.getLastRecordedSetForExercise(exerciseId)
    }

    companion object {
        fun provideFactory(
            workoutRepository: WorkoutRepository,
            exerciseRepository: ExerciseRepository,
            dataBackupManager: DataBackupManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DailyWorkoutViewModel(workoutRepository, exerciseRepository, dataBackupManager) as T
            }
        }
    }
}
