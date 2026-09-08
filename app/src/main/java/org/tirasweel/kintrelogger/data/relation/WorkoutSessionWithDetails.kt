package org.tirasweel.kintrelogger.data.relation

import androidx.room.Embedded
import androidx.room.Relation
import org.tirasweel.kintrelogger.data.entity.WorkoutExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSessionEntity

data class WorkoutSessionWithDetails(
    @Embedded
    val session: WorkoutSessionEntity,

    @Relation(
        entity = WorkoutExerciseEntity::class,
        parentColumn = "id",
        entityColumn = "session_id"
    )
    val exercises: List<WorkoutExerciseWithDetails>
) {
    val sortedExercises: List<WorkoutExerciseWithDetails>
        get() = exercises.sortedBy { it.workoutExercise.orderIndex }

    val totalVolume: Double
        get() = exercises.sumOf { it.totalVolume }

    val totalSetsCount: Int
        get() = exercises.sumOf { it.sets.size }
}
