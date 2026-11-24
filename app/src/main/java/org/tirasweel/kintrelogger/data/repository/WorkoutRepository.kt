package org.tirasweel.kintrelogger.data.repository

import kotlinx.coroutines.flow.Flow
import org.tirasweel.kintrelogger.data.dao.WorkoutDao
import org.tirasweel.kintrelogger.data.entity.WorkoutExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSessionEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSetEntity
import org.tirasweel.kintrelogger.data.relation.WorkoutSessionWithDetails

class WorkoutRepository(private val workoutDao: WorkoutDao) {

    fun getWorkoutSessionWithDetails(date: String): Flow<WorkoutSessionWithDetails?> =
        workoutDao.getSessionWithDetailsByDate(date)

    suspend fun getOrCreateSession(date: String): Long {
        val existing = workoutDao.getSessionByDate(date)
        return existing?.id ?: workoutDao.insertSession(WorkoutSessionEntity(date = date))
    }

    suspend fun addExerciseToSession(date: String, exerciseId: Long): Long {
        val sessionId = getOrCreateSession(date)
        val existing = workoutDao.getWorkoutExercisesBySessionId(sessionId)
        val nextOrderIndex = (existing.maxOfOrNull { it.orderIndex } ?: -1) + 1
        val workoutExercise = WorkoutExerciseEntity(
            sessionId = sessionId,
            exerciseId = exerciseId,
            orderIndex = nextOrderIndex
        )
        return workoutDao.insertWorkoutExercise(workoutExercise)
    }

    suspend fun removeExerciseFromSession(workoutExerciseId: Long) {
        workoutDao.deleteWorkoutExerciseById(workoutExerciseId)
    }

    suspend fun addSetToExercise(
        workoutExerciseId: Long,
        weightKg: Double,
        reps: Int,
        memo: String = ""
    ): Long {
        val ids = addSetsToExercise(workoutExerciseId, weightKg, reps, setCount = 1, memo)
        return ids.firstOrNull() ?: 0L
    }

    suspend fun addSetsToExercise(
        workoutExerciseId: Long,
        weightKg: Double,
        reps: Int,
        setCount: Int = 1,
        memo: String = ""
    ): List<Long> {
        val existingSets = workoutDao.getSetsByWorkoutExerciseId(workoutExerciseId)
        val startSetNumber = (existingSets.maxOfOrNull { it.setNumber } ?: 0) + 1
        val count = setCount.coerceAtLeast(1)
        val sets = (0 until count).map { i ->
            WorkoutSetEntity(
                workoutExerciseId = workoutExerciseId,
                setNumber = startSetNumber + i,
                weightKg = weightKg,
                reps = reps,
                memo = memo.trim()
            )
        }
        return workoutDao.insertWorkoutSets(sets)
    }

    suspend fun updateSet(set: WorkoutSetEntity) {
        workoutDao.updateWorkoutSet(set)
    }

    suspend fun removeSet(setId: Long) {
        workoutDao.deleteWorkoutSetById(setId)
    }

    suspend fun updateSessionMemo(date: String, memo: String) {
        val existing = workoutDao.getSessionByDate(date)
        if (existing != null) {
            workoutDao.updateSession(existing.copy(memo = memo.trim()))
        } else {
            workoutDao.insertSession(WorkoutSessionEntity(date = date, memo = memo.trim()))
        }
    }

    suspend fun getLastRecordedSetForExercise(exerciseId: Long): WorkoutSetEntity? =
        workoutDao.getLastRecordedSetForExercise(exerciseId)

    suspend fun getPreviousSetsForExercise(exerciseId: Long, beforeDate: String): List<WorkoutSetEntity> =
        workoutDao.getPreviousSetsForExercise(exerciseId, beforeDate)
}
