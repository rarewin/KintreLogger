package org.tirasweel.kintrelogger.ui.exercise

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
import org.tirasweel.kintrelogger.data.entity.ExerciseEntity
import org.tirasweel.kintrelogger.data.model.BodyPart
import org.tirasweel.kintrelogger.data.repository.ExerciseRepository

@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseViewModel(
    private val exerciseRepository: ExerciseRepository
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow<BodyPart?>(null)
    val selectedFilter: StateFlow<BodyPart?> = _selectedFilter.asStateFlow()

    val exercises: StateFlow<List<ExerciseEntity>> = _selectedFilter
        .flatMapLatest { filter ->
            if (filter == null) {
                exerciseRepository.getAllExercises()
            } else {
                exerciseRepository.getExercisesByBodyPart(filter)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun selectFilter(bodyPart: BodyPart?) {
        _selectedFilter.value = bodyPart
    }

    fun saveExercise(id: Long = 0, name: String, bodyPart: BodyPart, memo: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch {
            if (id == 0L) {
                exerciseRepository.insertExercise(name, bodyPart, memo)
            } else {
                exerciseRepository.updateExercise(
                    ExerciseEntity(
                        id = id,
                        name = name,
                        bodyPart = bodyPart,
                        memo = memo
                    )
                )
            }
        }
    }

    fun deleteExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            exerciseRepository.deleteExercise(exercise)
        }
    }

    companion object {
        fun provideFactory(
            repository: ExerciseRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ExerciseViewModel(repository) as T
            }
        }
    }
}
