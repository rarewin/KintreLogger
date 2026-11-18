package org.tirasweel.kintrelogger.data.backup

import org.tirasweel.kintrelogger.data.model.BodyPart

data class ExportData(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val exercises: List<ExportExercise>,
    val sessions: List<ExportSession>
)

data class ExportExercise(
    val name: String,
    val bodyPart: BodyPart,
    val memo: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class ExportSession(
    val date: String,
    val memo: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val exercises: List<ExportWorkoutExercise>
)

data class ExportWorkoutExercise(
    val exerciseName: String,
    val bodyPart: BodyPart,
    val orderIndex: Int,
    val sets: List<ExportWorkoutSet>
)

data class ExportWorkoutSet(
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val memo: String = ""
)

data class ImportResult(
    val importedSessionsCount: Int,
    val newExercisesCount: Int
)
