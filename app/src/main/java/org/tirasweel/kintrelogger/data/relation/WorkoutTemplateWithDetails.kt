package org.tirasweel.kintrelogger.data.relation

import androidx.room.Embedded
import androidx.room.Relation
import org.tirasweel.kintrelogger.data.entity.ExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutTemplateEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutTemplateExerciseEntity

data class WorkoutTemplateExerciseWithDetails(
    @Embedded
    val templateExercise: WorkoutTemplateExerciseEntity,
    @Relation(
        parentColumn = "exercise_id",
        entityColumn = "id"
    )
    val exercise: ExerciseEntity
)

data class WorkoutTemplateWithDetails(
    @Embedded
    val template: WorkoutTemplateEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "template_id",
        entity = WorkoutTemplateExerciseEntity::class
    )
    val exercisesWithDetails: List<WorkoutTemplateExerciseWithDetails>
) {
    val sortedExercises: List<ExerciseEntity>
        get() = exercisesWithDetails
            .sortedBy { it.templateExercise.orderIndex }
            .map { it.exercise }
}
