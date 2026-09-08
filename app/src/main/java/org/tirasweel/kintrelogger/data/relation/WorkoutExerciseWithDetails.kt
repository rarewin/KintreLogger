package org.tirasweel.kintrelogger.data.relation

import androidx.room.Embedded
import androidx.room.Relation
import org.tirasweel.kintrelogger.data.entity.ExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSetEntity

data class WorkoutExerciseWithDetails(
    @Embedded
    val workoutExercise: WorkoutExerciseEntity,

    @Relation(
        parentColumn = "exercise_id",
        entityColumn = "id"
    )
    val exercise: ExerciseEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "workout_exercise_id"
    )
    val sets: List<WorkoutSetEntity>
) {
    val sortedSets: List<WorkoutSetEntity>
        get() = sets.sortedBy { it.setNumber }

    val totalVolume: Double
        get() = sets.sumOf { it.weightKg * it.reps }

    val maxWeight: Double
        get() = sets.maxOfOrNull { it.weightKg } ?: 0.0

    val totalReps: Int
        get() = sets.sumOf { it.reps }
}
