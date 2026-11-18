package org.tirasweel.kintrelogger.data.backup

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.tirasweel.kintrelogger.data.database.AppDatabase
import org.tirasweel.kintrelogger.data.entity.ExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSessionEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSetEntity
import org.tirasweel.kintrelogger.data.model.BodyPart
import java.io.InputStream
import java.io.OutputStream

class DataBackupManager(private val database: AppDatabase) {

    private val exerciseDao = database.exerciseDao()
    private val workoutDao = database.workoutDao()

    suspend fun exportData(outputStream: OutputStream): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val exercises = exerciseDao.getAllExercisesList()
            val sessionsWithDetails = workoutDao.getAllSessionsWithDetails()

            val rootJson = JSONObject()
            rootJson.put("version", 1)
            rootJson.put("exportedAt", System.currentTimeMillis())

            // Exercises
            val exercisesArray = JSONArray()
            exercises.forEach { exercise ->
                val exerciseJson = JSONObject().apply {
                    put("name", exercise.name)
                    put("bodyPart", exercise.bodyPart.name)
                    put("memo", exercise.memo)
                    put("createdAt", exercise.createdAt)
                }
                exercisesArray.put(exerciseJson)
            }
            rootJson.put("exercises", exercisesArray)

            // Workout Sessions
            val sessionsArray = JSONArray()
            sessionsWithDetails.forEach { sessionDetails ->
                val session = sessionDetails.session
                val sessionJson = JSONObject().apply {
                    put("date", session.date)
                    put("memo", session.memo)
                    put("createdAt", session.createdAt)

                    val sessionExercisesArray = JSONArray()
                    sessionDetails.sortedExercises.forEach { exerciseWithDetails ->
                        val exerciseJson = JSONObject().apply {
                            put("exerciseName", exerciseWithDetails.exercise.name)
                            put("bodyPart", exerciseWithDetails.exercise.bodyPart.name)
                            put("orderIndex", exerciseWithDetails.workoutExercise.orderIndex)

                            val setsArray = JSONArray()
                            exerciseWithDetails.sortedSets.forEach { set ->
                                val setJson = JSONObject().apply {
                                    put("setNumber", set.setNumber)
                                    put("weightKg", set.weightKg)
                                    put("reps", set.reps)
                                    put("memo", set.memo)
                                }
                                setsArray.put(setJson)
                            }
                            put("sets", setsArray)
                        }
                        sessionExercisesArray.put(exerciseJson)
                    }
                    put("exercises", sessionExercisesArray)
                }
                sessionsArray.put(sessionJson)
            }
            rootJson.put("sessions", sessionsArray)

            outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(rootJson.toString(2))
            }
        }
    }

    suspend fun importData(inputStream: InputStream): Result<ImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val jsonString = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val rootJson = JSONObject(jsonString)

            val version = rootJson.optInt("version", 1)
            if (version > 1) {
                throw IllegalArgumentException("サポートされていないバックアップバージョンです: $version")
            }

            var newExercisesCount = 0
            var importedSessionsCount = 0

            database.withTransaction {
                // 1. 既存の種目をマップ（種目名(trim) + 部位 -> ID）としてキャッシュ
                val existingExercises = exerciseDao.getAllExercisesList()
                val exerciseMap = existingExercises.associateBy {
                    Pair(it.name.trim(), it.bodyPart)
                }.mapValues { it.value.id }.toMutableMap()

                // 2. 種目マスタの取り込み
                val exercisesArray = rootJson.optJSONArray("exercises") ?: JSONArray()
                for (i in 0 until exercisesArray.length()) {
                    val exJson = exercisesArray.getJSONObject(i)
                    val name = exJson.getString("name").trim()
                    val bodyPartStr = exJson.getString("bodyPart")
                    val bodyPart = runCatching { BodyPart.valueOf(bodyPartStr) }.getOrDefault(BodyPart.OTHER)
                    val memo = exJson.optString("memo", "")
                    val createdAt = exJson.optLong("createdAt", System.currentTimeMillis())

                    val key = Pair(name, bodyPart)
                    if (!exerciseMap.containsKey(key)) {
                        val newId = exerciseDao.insertExercise(
                            ExerciseEntity(
                                name = name,
                                bodyPart = bodyPart,
                                memo = memo,
                                createdAt = createdAt
                            )
                        )
                        exerciseMap[key] = newId
                        newExercisesCount++
                    }
                }

                // 3. ワークアウト履歴の取り込み
                val sessionsArray = rootJson.optJSONArray("sessions") ?: JSONArray()
                for (i in 0 until sessionsArray.length()) {
                    val sessionJson = sessionsArray.getJSONObject(i)
                    val date = sessionJson.getString("date")
                    val memo = sessionJson.optString("memo", "")
                    val createdAt = sessionJson.optLong("createdAt", System.currentTimeMillis())

                    // 既存セッションが存在する場合は削除して置換（カスケード削除で以前の種目・セットもクリア）
                    val existingSession = workoutDao.getSessionByDate(date)
                    if (existingSession != null) {
                        workoutDao.deleteSession(existingSession)
                    }

                    // セッション作成
                    val sessionId = workoutDao.insertSession(
                        WorkoutSessionEntity(
                            date = date,
                            memo = memo,
                            createdAt = createdAt
                        )
                    )

                    // セッション内種目の取り込み
                    val sessionExercisesArray = sessionJson.optJSONArray("exercises") ?: JSONArray()
                    for (j in 0 until sessionExercisesArray.length()) {
                        val weJson = sessionExercisesArray.getJSONObject(j)
                        val exerciseName = weJson.getString("exerciseName").trim()
                        val bodyPartStr = weJson.optString("bodyPart", BodyPart.OTHER.name)
                        val bodyPart = runCatching { BodyPart.valueOf(bodyPartStr) }.getOrDefault(BodyPart.OTHER)
                        val orderIndex = weJson.optInt("orderIndex", j)

                        val key = Pair(exerciseName, bodyPart)
                        val exerciseId = exerciseMap[key] ?: run {
                            // exercises配列に記載がなかった場合の自動登録フォールバック
                            val newId = exerciseDao.insertExercise(
                                ExerciseEntity(
                                    name = exerciseName,
                                    bodyPart = bodyPart,
                                    memo = ""
                                )
                            )
                            exerciseMap[key] = newId
                            newExercisesCount++
                            newId
                        }

                        val workoutExerciseId = workoutDao.insertWorkoutExercise(
                            WorkoutExerciseEntity(
                                sessionId = sessionId,
                                exerciseId = exerciseId,
                                orderIndex = orderIndex
                            )
                        )

                        // セット一覧の取り込み
                        val setsArray = weJson.optJSONArray("sets") ?: JSONArray()
                        val setsToInsert = mutableListOf<WorkoutSetEntity>()
                        for (k in 0 until setsArray.length()) {
                            val setJson = setsArray.getJSONObject(k)
                            val setNumber = setJson.optInt("setNumber", k + 1)
                            val weightKg = setJson.optDouble("weightKg", 0.0)
                            val reps = setJson.optInt("reps", 10)
                            val setMemo = setJson.optString("memo", "")

                            setsToInsert.add(
                                WorkoutSetEntity(
                                    workoutExerciseId = workoutExerciseId,
                                    setNumber = setNumber,
                                    weightKg = weightKg,
                                    reps = reps,
                                    memo = setMemo
                                )
                            )
                        }
                        if (setsToInsert.isNotEmpty()) {
                            workoutDao.insertWorkoutSets(setsToInsert)
                        }
                    }
                    importedSessionsCount++
                }
            }

            ImportResult(
                importedSessionsCount = importedSessionsCount,
                newExercisesCount = newExercisesCount
            )
        }
    }
}
