package org.tirasweel.kintrelogger.data.repository

import kotlinx.coroutines.flow.Flow
import org.tirasweel.kintrelogger.data.dao.ExerciseDao
import org.tirasweel.kintrelogger.data.entity.ExerciseEntity
import org.tirasweel.kintrelogger.data.model.BodyPart

class ExerciseRepository(private val exerciseDao: ExerciseDao) {

    fun getAllExercises(): Flow<List<ExerciseEntity>> =
        exerciseDao.getAllExercises()

    fun getExercisesByBodyPart(bodyPart: BodyPart): Flow<List<ExerciseEntity>> =
        exerciseDao.getExercisesByBodyPart(bodyPart)

    suspend fun getExerciseById(id: Long): ExerciseEntity? =
        exerciseDao.getExerciseById(id)

    suspend fun insertExercise(name: String, bodyPart: BodyPart, memo: String = ""): Long {
        val entity = ExerciseEntity(
            name = name.trim(),
            bodyPart = bodyPart,
            memo = memo.trim()
        )
        return exerciseDao.insertExercise(entity)
    }

    suspend fun updateExercise(exercise: ExerciseEntity) {
        exerciseDao.updateExercise(exercise.copy(name = exercise.name.trim(), memo = exercise.memo.trim()))
    }

    suspend fun deleteExercise(exercise: ExerciseEntity) {
        exerciseDao.deleteExercise(exercise)
    }
}
