package org.tirasweel.kintrelogger.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.tirasweel.kintrelogger.data.dao.ExerciseDao
import org.tirasweel.kintrelogger.data.dao.TemplateDao
import org.tirasweel.kintrelogger.data.dao.WorkoutDao
import org.tirasweel.kintrelogger.data.entity.ExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutExerciseEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSessionEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutSetEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutTemplateEntity
import org.tirasweel.kintrelogger.data.entity.WorkoutTemplateExerciseEntity

@Database(
    entities = [
        ExerciseEntity::class,
        WorkoutSessionEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
        WorkoutTemplateEntity::class,
        WorkoutTemplateExerciseEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun templateDao(): TemplateDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `workout_templates` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `created_at` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `workout_template_exercises` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `template_id` INTEGER NOT NULL,
                        `exercise_id` INTEGER NOT NULL,
                        `order_index` INTEGER NOT NULL,
                        FOREIGN KEY(`template_id`) REFERENCES `workout_templates`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`exercise_id`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_template_exercises_template_id` ON `workout_template_exercises` (`template_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_template_exercises_exercise_id` ON `workout_template_exercises` (`exercise_id`)")
            }
        }

        fun getDatabase(
            context: Context,
            scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
        ): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                var db: AppDatabase? = null
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kintre_logger.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .addCallback(InitialDataCallback({ db!!.exerciseDao() }, scope))
                    .build()
                db = instance
                INSTANCE = instance
                instance
            }
        }
    }
}
