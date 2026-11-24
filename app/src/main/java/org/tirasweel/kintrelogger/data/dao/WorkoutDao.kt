package org.tirasweel.kintrelogger.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import org.tirasweel.kintrelogger.data.entity.WorkoutExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSessionEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSetEntity
import org.tirasweel.kintrelogger.data.relation.WorkoutSessionWithDetails

@Dao
interface WorkoutDao {

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE date = :date LIMIT 1")
    fun getSessionWithDetailsByDate(date: String): Flow<WorkoutSessionWithDetails?>

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY date ASC")
    suspend fun getAllSessionsWithDetails(): List<WorkoutSessionWithDetails>

    @Query("SELECT * FROM workout_sessions WHERE date = :date LIMIT 1")
    suspend fun getSessionByDate(date: String): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: Long): WorkoutSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Delete
    suspend fun deleteSession(session: WorkoutSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutExercise(workoutExercise: WorkoutExerciseEntity): Long

    @Delete
    suspend fun deleteWorkoutExercise(workoutExercise: WorkoutExerciseEntity)

    @Query("DELETE FROM workout_exercises WHERE id = :workoutExerciseId")
    suspend fun deleteWorkoutExerciseById(workoutExerciseId: Long)

    @Query("SELECT * FROM workout_exercises WHERE session_id = :sessionId ORDER BY order_index ASC")
    suspend fun getWorkoutExercisesBySessionId(sessionId: Long): List<WorkoutExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutSet(workoutSet: WorkoutSetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutSets(workoutSets: List<WorkoutSetEntity>): List<Long>

    @Update
    suspend fun updateWorkoutSet(workoutSet: WorkoutSetEntity)

    @Delete
    suspend fun deleteWorkoutSet(workoutSet: WorkoutSetEntity)

    @Query("DELETE FROM workout_sets WHERE id = :setId")
    suspend fun deleteWorkoutSetById(setId: Long)

    @Query("SELECT * FROM workout_sets WHERE workout_exercise_id = :workoutExerciseId ORDER BY set_number ASC")
    suspend fun getSetsByWorkoutExerciseId(workoutExerciseId: Long): List<WorkoutSetEntity>

    // Find the latest set for a specific exercise across all sessions (for default weight/reps)
    @Query("""
        SELECT ws.* FROM workout_sets ws
        INNER JOIN workout_exercises we ON ws.workout_exercise_id = we.id
        WHERE we.exercise_id = :exerciseId
        ORDER BY ws.id DESC
        LIMIT 1
    """)
    suspend fun getLastRecordedSetForExercise(exerciseId: Long): WorkoutSetEntity?

    // Find sets from the most recent workout session prior to a given date
    @Query("""
        SELECT ws.* FROM workout_sets ws
        INNER JOIN workout_exercises we ON ws.workout_exercise_id = we.id
        INNER JOIN workout_sessions s ON we.session_id = s.id
        WHERE we.exercise_id = :exerciseId AND s.date = (
            SELECT MAX(s2.date) FROM workout_sessions s2
            INNER JOIN workout_exercises we2 ON we2.session_id = s2.id
            INNER JOIN workout_sets ws2 ON ws2.workout_exercise_id = we2.id
            WHERE we2.exercise_id = :exerciseId AND s2.date < :beforeDate
        )
        ORDER BY ws.set_number ASC
    """)
    suspend fun getPreviousSetsForExercise(exerciseId: Long, beforeDate: String): List<WorkoutSetEntity>
}
