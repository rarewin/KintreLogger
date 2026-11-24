package org.tirasweel.kintrelogger

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.tirasweel.kintrelogger.data.entity.WorkoutSetEntity
import org.tirasweel.kintrelogger.ui.daily.toPreviousRecord

class TemplateAndPreviousRecordTest {

    @Test
    fun testEmptySetsReturnNullPreviousRecord() {
        val sets = emptyList<WorkoutSetEntity>()
        assertNull(sets.toPreviousRecord())
    }

    @Test
    fun testUniformSetsSummary() {
        val sets = listOf(
            WorkoutSetEntity(id = 1, workoutExerciseId = 1, setNumber = 1, weightKg = 60.0, reps = 10),
            WorkoutSetEntity(id = 2, workoutExerciseId = 1, setNumber = 2, weightKg = 60.0, reps = 10),
            WorkoutSetEntity(id = 3, workoutExerciseId = 1, setNumber = 3, weightKg = 60.0, reps = 10)
        )
        val record = sets.toPreviousRecord()
        assertNotNull(record)
        assertEquals(60.0, record!!.weightKg, 0.001)
        assertEquals(10, record.reps)
        assertEquals(3, record.setCount)
        assertEquals("60kg × 10 (3s)", record.summaryText)
    }

    @Test
    fun testSingleSetSummary() {
        val sets = listOf(
            WorkoutSetEntity(id = 1, workoutExerciseId = 1, setNumber = 1, weightKg = 82.5, reps = 5)
        )
        val record = sets.toPreviousRecord()
        assertNotNull(record)
        assertEquals(82.5, record!!.weightKg, 0.001)
        assertEquals(5, record.reps)
        assertEquals(1, record.setCount)
        assertEquals("82.5kg × 5", record.summaryText)
    }

    @Test
    fun testVaryingSetsSummaryUsesTopSet() {
        val sets = listOf(
            WorkoutSetEntity(id = 1, workoutExerciseId = 1, setNumber = 1, weightKg = 60.0, reps = 10),
            WorkoutSetEntity(id = 2, workoutExerciseId = 1, setNumber = 2, weightKg = 70.0, reps = 8),
            WorkoutSetEntity(id = 3, workoutExerciseId = 1, setNumber = 3, weightKg = 65.0, reps = 6)
        )
        val record = sets.toPreviousRecord()
        assertNotNull(record)
        assertEquals(70.0, record!!.weightKg, 0.001)
        assertEquals(8, record.reps)
        assertEquals(3, record.setCount)
        assertEquals("70kg × 8 等 (3s)", record.summaryText)
    }
}
