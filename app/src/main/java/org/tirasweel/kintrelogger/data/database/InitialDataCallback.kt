package org.tirasweel.kintrelogger.data.database

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.tirasweel.kintrelogger.data.dao.ExerciseDao
import org.tirasweel.kintrelogger.data.entity.ExerciseEntity
import org.tirasweel.kintrelogger.data.model.BodyPart

class InitialDataCallback(
    private val exerciseDaoProvider: () -> ExerciseDao,
    private val scope: CoroutineScope
) : RoomDatabase.Callback() {

    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        scope.launch(Dispatchers.IO) {
            populateInitialExercises()
        }
    }

    private suspend fun populateInitialExercises() {
        val exerciseDao = exerciseDaoProvider()
        if (exerciseDao.countExercises() == 0) {
            val presets = listOf(
                // 胸
                ExerciseEntity(name = "ベンチプレス", bodyPart = BodyPart.CHEST),
                ExerciseEntity(name = "インクラインダンベルプレス", bodyPart = BodyPart.CHEST),
                ExerciseEntity(name = "ダンベルフライ", bodyPart = BodyPart.CHEST),
                ExerciseEntity(name = "ディップス", bodyPart = BodyPart.CHEST),

                // 背中
                ExerciseEntity(name = "デッドリフト", bodyPart = BodyPart.BACK),
                ExerciseEntity(name = "チンニング（懸垂）", bodyPart = BodyPart.BACK),
                ExerciseEntity(name = "ラットプルダウン", bodyPart = BodyPart.BACK),
                ExerciseEntity(name = "ベントオーバーロウ", bodyPart = BodyPart.BACK),

                // 脚
                ExerciseEntity(name = "スクワット", bodyPart = BodyPart.LEGS),
                ExerciseEntity(name = "レッグプレス", bodyPart = BodyPart.LEGS),
                ExerciseEntity(name = "レッグエクステンション", bodyPart = BodyPart.LEGS),
                ExerciseEntity(name = "レッグカール", bodyPart = BodyPart.LEGS),

                // 肩
                ExerciseEntity(name = "ショルダープレス", bodyPart = BodyPart.SHOULDERS),
                ExerciseEntity(name = "サイドレイズ", bodyPart = BodyPart.SHOULDERS),
                ExerciseEntity(name = "フェイスプル", bodyPart = BodyPart.SHOULDERS),

                // 腕
                ExerciseEntity(name = "バーベルカール", bodyPart = BodyPart.ARMS),
                ExerciseEntity(name = "ハンマーカール", bodyPart = BodyPart.ARMS),
                ExerciseEntity(name = "トライセプスエクステンション", bodyPart = BodyPart.ARMS),

                // 腹筋
                ExerciseEntity(name = "クランチ", bodyPart = BodyPart.ABS),
                ExerciseEntity(name = "レッグレイズ", bodyPart = BodyPart.ABS),
                ExerciseEntity(name = "アブローラー", bodyPart = BodyPart.ABS)
            )
            exerciseDao.insertExercises(presets)
        }
    }
}
