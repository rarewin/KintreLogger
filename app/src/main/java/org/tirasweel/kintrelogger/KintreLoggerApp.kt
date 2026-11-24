package org.tirasweel.kintrelogger

import android.app.Application
import org.tirasweel.kintrelogger.data.backup.DataBackupManager
import org.tirasweel.kintrelogger.data.database.AppDatabase
import org.tirasweel.kintrelogger.data.repository.ExerciseRepository
import org.tirasweel.kintrelogger.data.repository.TemplateRepository
import org.tirasweel.kintrelogger.data.repository.WorkoutRepository

class KintreLoggerApp : Application() {

    val database: AppDatabase by lazy {
        AppDatabase.getDatabase(this)
    }

    val exerciseRepository: ExerciseRepository by lazy {
        ExerciseRepository(database.exerciseDao())
    }

    val workoutRepository: WorkoutRepository by lazy {
        WorkoutRepository(database.workoutDao())
    }

    val templateRepository: TemplateRepository by lazy {
        TemplateRepository(database.templateDao(), database.workoutDao(), workoutRepository)
    }

    val dataBackupManager: DataBackupManager by lazy {
        DataBackupManager(database)
    }
}
