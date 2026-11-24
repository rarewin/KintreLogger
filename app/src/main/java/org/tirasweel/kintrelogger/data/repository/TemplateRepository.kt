package org.tirasweel.kintrelogger.data.repository

import kotlinx.coroutines.flow.Flow
import org.tirasweel.kintrelogger.data.dao.TemplateDao
import org.tirasweel.kintrelogger.data.dao.WorkoutDao
import org.tirasweel.kintrelogger.data.entity.WorkoutExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutTemplateEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutTemplateExerciseEntity
import org.tirasweel.kintrelogger.data.relation.WorkoutTemplateWithDetails

class TemplateRepository(
    private val templateDao: TemplateDao,
    private val workoutDao: WorkoutDao,
    private val workoutRepository: WorkoutRepository
) {
    val allTemplatesWithDetails: Flow<List<WorkoutTemplateWithDetails>> =
        templateDao.getAllTemplatesWithDetails()

    suspend fun createTemplate(name: String, exerciseIds: List<Long>): Long {
        if (name.isBlank() || exerciseIds.isEmpty()) return 0L
        val templateId = templateDao.insertTemplate(
            WorkoutTemplateEntity(name = name.trim())
        )
        val templateExercises = exerciseIds.mapIndexed { index, exerciseId ->
            WorkoutTemplateExerciseEntity(
                templateId = templateId,
                exerciseId = exerciseId,
                orderIndex = index
            )
        }
        templateDao.insertTemplateExercises(templateExercises)
        return templateId
    }

    suspend fun deleteTemplate(templateId: Long) {
        templateDao.deleteTemplateById(templateId)
    }

    suspend fun applyTemplateToDate(date: String, templateId: Long): Int {
        val template = templateDao.getTemplateWithDetailsById(templateId) ?: return 0
        val sessionId = workoutRepository.getOrCreateSession(date)
        val existingExercises = workoutDao.getWorkoutExercisesBySessionId(sessionId)
        val existingExerciseIds = existingExercises.map { it.exerciseId }.toSet()
        var nextOrderIndex = (existingExercises.maxOfOrNull { it.orderIndex } ?: -1) + 1

        var addedCount = 0
        for (exercise in template.sortedExercises) {
            if (!existingExerciseIds.contains(exercise.id)) {
                workoutDao.insertWorkoutExercise(
                    WorkoutExerciseEntity(
                        sessionId = sessionId,
                        exerciseId = exercise.id,
                        orderIndex = nextOrderIndex++
                    )
                )
                addedCount++
            }
        }
        return addedCount
    }
}
