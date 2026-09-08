package org.tirasweel.kintrelogger

import org.junit.Assert.assertEquals
import org.junit.Test
import org.tirasweel.kintrelogger.data.entity.ExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSessionEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSetEntity
import org.tirasweel.kintrelogger.data.model.BodyPart
import org.tirasweel.kintrelogger.data.relation.WorkoutExerciseWithDetails
import org.tirasweel.kintrelogger.data.relation.WorkoutSessionWithDetails

class WorkoutVolumeCalculationTest {

    @Test
    fun testExerciseVolumeAndMaxWeight() {
        val exercise = ExerciseEntity(id = 1, name = "ベンチプレス", bodyPart = BodyPart.CHEST)
        val workoutExercise = WorkoutExerciseEntity(id = 10, sessionId = 100, exerciseId = 1, orderIndex = 0)
        val sets = listOf(
            WorkoutSetEntity(id = 1, workoutExerciseId = 10, setNumber = 1, weightKg = 60.0, reps = 10),
            WorkoutSetEntity(id = 2, workoutExerciseId = 10, setNumber = 2, weightKg = 70.0, reps = 8),
            WorkoutSetEntity(id = 3, workoutExerciseId = 10, setNumber = 3, weightKg = 65.0, reps = 6)
        )

        val detail = WorkoutExerciseWithDetails(
            workoutExercise = workoutExercise,
            exercise = exercise,
            sets = sets
        )

        // 60*10 + 70*8 + 65*6 = 600 + 560 + 390 = 1550.0
        assertEquals(1550.0, detail.totalVolume, 0.001)
        assertEquals(70.0, detail.maxWeight, 0.001)
        assertEquals(24, detail.totalReps)
        assertEquals(3, detail.sortedSets.size)
    }

    @Test
    fun testSessionVolumeAndSetsCount() {
        val session = WorkoutSessionEntity(id = 100, date = "2026-09-07")
        val bench = ExerciseEntity(id = 1, name = "ベンチプレス", bodyPart = BodyPart.CHEST)
        val squat = ExerciseEntity(id = 2, name = "スクワット", bodyPart = BodyPart.LEGS)

        val detail1 = WorkoutExerciseWithDetails(
            workoutExercise = WorkoutExerciseEntity(id = 10, sessionId = 100, exerciseId = 1, orderIndex = 0),
            exercise = bench,
            sets = listOf(
                WorkoutSetEntity(id = 1, workoutExerciseId = 10, setNumber = 1, weightKg = 60.0, reps = 10) // 600
            )
        )

        val detail2 = WorkoutExerciseWithDetails(
            workoutExercise = WorkoutExerciseEntity(id = 11, sessionId = 100, exerciseId = 2, orderIndex = 1),
            exercise = squat,
            sets = listOf(
                WorkoutSetEntity(id = 2, workoutExerciseId = 11, setNumber = 1, weightKg = 100.0, reps = 5) // 500
            )
        )

        val sessionDetail = WorkoutSessionWithDetails(
            session = session,
            exercises = listOf(detail1, detail2)
        )

        assertEquals(1100.0, sessionDetail.totalVolume, 0.001)
        assertEquals(2, sessionDetail.totalSetsCount)
        assertEquals(2, sessionDetail.sortedExercises.size)
    }
}
