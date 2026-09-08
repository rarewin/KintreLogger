package org.tirasweel.kintrelogger.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["workout_exercise_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["workout_exercise_id"])]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "workout_exercise_id")
    val workoutExerciseId: Long,
    @ColumnInfo(name = "set_number")
    val setNumber: Int,
    @ColumnInfo(name = "weight_kg")
    val weightKg: Double,
    val reps: Int,
    val memo: String = ""
)
