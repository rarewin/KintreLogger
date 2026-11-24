package org.tirasweel.kintrelogger.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import org.tirasweel.kintrelogger.data.entity.WorkoutTemplateEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutTemplateExerciseEntity
import org.tirasweel.kintrelogger.data.relation.WorkoutTemplateWithDetails

@Dao
interface TemplateDao {

    @Transaction
    @Query("SELECT * FROM workout_templates ORDER BY id DESC")
    fun getAllTemplatesWithDetails(): Flow<List<WorkoutTemplateWithDetails>>

    @Transaction
    @Query("SELECT * FROM workout_templates WHERE id = :id LIMIT 1")
    suspend fun getTemplateWithDetailsById(id: Long): WorkoutTemplateWithDetails?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: WorkoutTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplateExercises(exercises: List<WorkoutTemplateExerciseEntity>): List<Long>

    @Delete
    suspend fun deleteTemplate(template: WorkoutTemplateEntity)

    @Query("DELETE FROM workout_templates WHERE id = :id")
    suspend fun deleteTemplateById(id: Long)
}
