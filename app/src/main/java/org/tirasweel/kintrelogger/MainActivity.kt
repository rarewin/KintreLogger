package org.tirasweel.kintrelogger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import org.tirasweel.kintrelogger.ui.daily.DailyWorkoutViewModel
import org.tirasweel.kintrelogger.ui.exercise.ExerciseViewModel
import org.tirasweel.kintrelogger.ui.navigation.MainNavHost
import org.tirasweel.kintrelogger.ui.theme.KintreLoggerTheme

class MainActivity : ComponentActivity() {

    private val app by lazy { application as KintreLoggerApp }

    private val dailyWorkoutViewModel: DailyWorkoutViewModel by viewModels {
        DailyWorkoutViewModel.provideFactory(
            workoutRepository = app.workoutRepository,
            exerciseRepository = app.exerciseRepository,
            templateRepository = app.templateRepository,
            dataBackupManager = app.dataBackupManager
        )
    }

    private val exerciseViewModel: ExerciseViewModel by viewModels {
        ExerciseViewModel.provideFactory(
            repository = app.exerciseRepository
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KintreLoggerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainNavHost(
                        dailyWorkoutViewModel = dailyWorkoutViewModel,
                        exerciseViewModel = exerciseViewModel
                    )
                }
            }
        }
    }
}
