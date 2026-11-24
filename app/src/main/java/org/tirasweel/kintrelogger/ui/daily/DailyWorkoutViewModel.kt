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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.tirasweel.kintrelogger.data.backup.DataBackupManager
import org.tirasweel.kintrelogger.data.entity.ExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSetEntity
import org.tirasweel.kintrelogger.data.relation.WorkoutSessionWithDetails
import org.tirasweel.kintrelogger.data.relation.WorkoutTemplateWithDetails
import org.tirasweel.kintrelogger.data.repository.ExerciseRepository
import org.tirasweel.kintrelogger.data.repository.TemplateRepository
import org.tirasweel.kintrelogger.data.repository.WorkoutRepository
import org.tirasweel.kintrelogger.ui.components.toIsoString
import java.io.IOException
import java.time.LocalDate

data class PreviousExerciseRecord(
    val weightKg: Double,
    val reps: Int,
    val setCount: Int,
    val summaryText: String
)

fun List<WorkoutSetEntity>.toPreviousRecord(): PreviousExerciseRecord? {
    if (isEmpty()) return null
    val first = first()
    val isUniform = all { it.weightKg == first.weightKg && it.reps == first.reps }
    val topSet = maxByOrNull { it.weightKg } ?: first
    val weight = topSet.weightKg
    val reps = topSet.reps
    val weightStr = if (weight % 1.0 == 0.0) "${weight.toInt()}" else "$weight"
    val summary = if (isUniform) {
        if (size > 1) "${weightStr}kg × $reps (${size}s)" else "${weightStr}kg × $reps"
    } else {
        "${weightStr}kg × $reps 等 (${size}s)"
    }
    return PreviousExerciseRecord(
        weightKg = weight,
        reps = reps,
        setCount = size,
        summaryText = summary
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
class DailyWorkoutViewModel(
    private val workoutRepository: WorkoutRepository,
    private val exerciseRepository: ExerciseRepository,
    private val templateRepository: TemplateRepository,
    private val dataBackupManager: DataBackupManager
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _backupEvent = MutableStateFlow<String?>(null)
    val backupEvent: StateFlow<String?> = _backupEvent.asStateFlow()

    private val _isBackupProcessing = MutableStateFlow(false)
    val isBackupProcessing: StateFlow<Boolean> = _isBackupProcessing.asStateFlow()

    private val _previousRecords = MutableStateFlow<Map<Long, PreviousExerciseRecord>>(emptyMap())
    val previousRecords: StateFlow<Map<Long, PreviousExerciseRecord>> = _previousRecords.asStateFlow()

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

    val allTemplates: StateFlow<List<WorkoutTemplateWithDetails>> = templateRepository
        .allTemplatesWithDetails
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            currentSessionWithDetails.collectLatest { session ->
                val dateStr = _selectedDate.value.toIsoString()
                val exerciseIds = session?.exercises?.map { it.exercise.id } ?: emptyList()
                if (exerciseIds.isEmpty()) {
                    _previousRecords.value = emptyMap()
                } else {
                    val recordMap = mutableMapOf<Long, PreviousExerciseRecord>()
                    for (id in exerciseIds) {
                        val sets = workoutRepository.getPreviousSetsForExercise(id, dateStr)
                        val record = sets.toPreviousRecord()
                        if (record != null) {
                            recordMap[id] = record
                        }
                    }
                    _previousRecords.value = recordMap
                }
            }
        }
    }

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

    suspend fun getPreviousSetsForExercise(exerciseId: Long): List<WorkoutSetEntity> {
        val dateStr = _selectedDate.value.toIsoString()
        return workoutRepository.getPreviousSetsForExercise(exerciseId, dateStr)
    }

    fun applyTemplate(templateId: Long) {
        viewModelScope.launch {
            val dateStr = _selectedDate.value.toIsoString()
            val added = templateRepository.applyTemplateToDate(dateStr, templateId)
            if (added > 0) {
                _backupEvent.value = "テンプレートから ${added} 種目を追加しました"
            } else {
                _backupEvent.value = "種目はすでに追加されています"
            }
        }
    }

    fun saveCurrentAsTemplate(name: String) {
        viewModelScope.launch {
            val currentExercises = currentSessionWithDetails.value?.sortedExercises ?: emptyList()
            if (currentExercises.isEmpty()) {
                _backupEvent.value = "保存する種目がありません"
                return@launch
            }
            val exerciseIds = currentExercises.map { it.exercise.id }
            templateRepository.createTemplate(name, exerciseIds)
            _backupEvent.value = "テンプレート「$name」を保存しました"
        }
    }

    fun deleteTemplate(templateId: Long) {
        viewModelScope.launch {
            templateRepository.deleteTemplate(templateId)
            _backupEvent.value = "テンプレートを削除しました"
        }
    }

    companion object {
        fun provideFactory(
            workoutRepository: WorkoutRepository,
            exerciseRepository: ExerciseRepository,
            templateRepository: TemplateRepository,
            dataBackupManager: DataBackupManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DailyWorkoutViewModel(
                    workoutRepository,
                    exerciseRepository,
                    templateRepository,
                    dataBackupManager
                ) as T
            }
        }
    }
}
