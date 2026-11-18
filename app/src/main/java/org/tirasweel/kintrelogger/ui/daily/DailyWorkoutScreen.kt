package org.tirasweel.kintrelogger.ui.daily

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.tirasweel.kintrelogger.data.entity.WorkoutSetEntity
import org.tirasweel.kintrelogger.data.relation.WorkoutExerciseWithDetails
import org.tirasweel.kintrelogger.ui.components.BodyPartBadge
import org.tirasweel.kintrelogger.ui.components.DatePickerModal
import org.tirasweel.kintrelogger.ui.components.toJapaneseDisplayString
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyWorkoutScreen(
    viewModel: DailyWorkoutViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val selectedDate by viewModel.selectedDate.collectAsState()
    val sessionWithDetails by viewModel.currentSessionWithDetails.collectAsState()
    val allExercises by viewModel.allExercises.collectAsState()
    val backupEvent by viewModel.backupEvent.collectAsState()
    val isBackupProcessing by viewModel.isBackupProcessing.collectAsState()

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showDatePicker by remember { mutableStateOf(false) }
    var showSelectExerciseDialog by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }

    // Import confirmation dialog state
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var showImportConfirmDialog by remember { mutableStateOf(false) }

    // Storage Access Framework Launchers
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                viewModel.exportData(outputStream)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingImportUri = uri
            showImportConfirmDialog = true
        }
    }

    LaunchedEffect(backupEvent) {
        backupEvent?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearBackupEvent()
        }
    }

    // Set dialog state
    var setDialogTargetExercise by remember { mutableStateOf<WorkoutExerciseWithDetails?>(null) }
    var setDialogTargetSet by remember { mutableStateOf<WorkoutSetEntity?>(null) }
    var defaultWeightForNewSet by remember { mutableStateOf(0.0) }
    var defaultRepsForNewSet by remember { mutableStateOf(10) }

    // Exercise deletion confirmation
    var exerciseToDelete by remember { mutableStateOf<WorkoutExerciseWithDetails?>(null) }

    // Session memo state
    var isEditingMemo by remember { mutableStateOf(false) }
    var memoDraft by remember { mutableStateOf("") }

    val isToday = selectedDate == LocalDate.now()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "筋トレ記録",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    if (!isToday) {
                        FilledTonalButton(
                            onClick = { viewModel.goToToday() },
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Text("今日")
                        }
                    }

                    Box {
                        IconButton(onClick = { showOptionsMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "メニュー"
                            )
                        }

                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("データのエクスポート") },
                                onClick = {
                                    showOptionsMenu = false
                                    val defaultFileName = "kintre_backup_${LocalDate.now()}.json"
                                    exportLauncher.launch(defaultFileName)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.FileDownload,
                                        contentDescription = null
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("データのインポート") },
                                onClick = {
                                    showOptionsMenu = false
                                    importLauncher.launch(
                                        arrayOf("application/json", "application/octet-stream", "*/*")
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.FileUpload,
                                        contentDescription = null
                                    )
                                }
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showSelectExerciseDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "種目を追加"
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Date Navigation Header
            Surface(
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { viewModel.goToPreviousDay() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "前日へ"
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showDatePicker = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = selectedDate.toJapaneseDisplayString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(onClick = { viewModel.goToNextDay() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "翌日へ"
                        )
                    }
                }
            }

            // Summary Bar & Memo
            val exercises = sessionWithDetails?.sortedExercises ?: emptyList()
            val totalVolume = sessionWithDetails?.totalVolume ?: 0.0
            val totalSets = sessionWithDetails?.totalSetsCount ?: 0

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "種目数: ${exercises.size}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "総セット: $totalSets",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    if (totalVolume > 0.0) {
                        Text(
                            text = "総負荷: ${totalVolume.toInt()} kg",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                TextButton(
                    onClick = {
                        memoDraft = sessionWithDetails?.session?.memo ?: ""
                        isEditingMemo = !isEditingMemo
                    }
                ) {
                    Text(if (isEditingMemo) "メモ閉じる" else "日報メモ")
                }
            }

            AnimatedVisibility(visible = isEditingMemo) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    OutlinedTextField(
                        value = memoDraft,
                        onValueChange = { memoDraft = it },
                        label = { Text("本日のメモ（体調・体重など）") },
                        placeholder = { Text("例: 体重68.5kg、ベンチの調子が良かった") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                viewModel.updateSessionMemo(memoDraft)
                                isEditingMemo = false
                            }
                        ) {
                            Text("メモ保存")
                        }
                    }
                }
            }

            // Main List
            if (exercises.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = "本日の筋トレ記録はまだありません",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { showSelectExerciseDialog = true },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("種目を追加して記録を開始")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = exercises,
                        key = { it.workoutExercise.id }
                    ) { exerciseWithDetails ->
                        DailyExerciseCard(
                            item = exerciseWithDetails,
                            onAddSetClick = {
                                val lastSet = exerciseWithDetails.sortedSets.lastOrNull()
                                if (lastSet != null) {
                                    defaultWeightForNewSet = lastSet.weightKg
                                    defaultRepsForNewSet = lastSet.reps
                                    setDialogTargetExercise = exerciseWithDetails
                                    setDialogTargetSet = null
                                } else {
                                    scope.launch {
                                        val previousRecord = viewModel.getLastRecordedSetForExercise(exerciseWithDetails.exercise.id)
                                        defaultWeightForNewSet = previousRecord?.weightKg ?: 0.0
                                        defaultRepsForNewSet = previousRecord?.reps ?: 10
                                        setDialogTargetExercise = exerciseWithDetails
                                        setDialogTargetSet = null
                                    }
                                }
                            },
                            onEditSetClick = { set ->
                                setDialogTargetExercise = exerciseWithDetails
                                setDialogTargetSet = set
                            },
                            onDeleteSetClick = { setId ->
                                viewModel.removeSet(setId)
                            },
                            onDeleteExerciseClick = {
                                exerciseToDelete = exerciseWithDetails
                            }
                        )
                    }
                }
            }
        }
    }

    // Dialogs
    if (showDatePicker) {
        DatePickerModal(
            selectedDate = selectedDate,
            onDateSelected = { newDate ->
                viewModel.changeDate(newDate)
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showSelectExerciseDialog) {
        val alreadyAddedIds = sessionWithDetails?.exercises?.map { it.exercise.id }?.toSet() ?: emptySet()
        SelectExerciseDialog(
            allExercises = allExercises,
            alreadyAddedExerciseIds = alreadyAddedIds,
            onDismiss = { showSelectExerciseDialog = false },
            onExerciseSelected = { exerciseId ->
                viewModel.addExerciseToDaily(exerciseId)
                showSelectExerciseDialog = false
            }
        )
    }

    if (setDialogTargetExercise != null) {
        val exercise = setDialogTargetExercise!!
        AddEditSetDialog(
            exerciseName = exercise.exercise.name,
            setToEdit = setDialogTargetSet,
            nextSetNumber = (exercise.sets.maxOfOrNull { it.setNumber } ?: 0) + 1,
            defaultWeightKg = defaultWeightForNewSet,
            defaultReps = defaultRepsForNewSet,
            onDismiss = {
                setDialogTargetExercise = null
                setDialogTargetSet = null
            },
            onConfirm = { weight, reps, setCount, memo ->
                val targetSet = setDialogTargetSet
                if (targetSet == null) {
                    viewModel.addSets(exercise.workoutExercise.id, weight, reps, setCount, memo)
                } else {
                    viewModel.updateSet(targetSet.copy(weightKg = weight, reps = reps, memo = memo))
                }
                setDialogTargetExercise = null
                setDialogTargetSet = null
            }
        )
    }

    if (exerciseToDelete != null) {
        AlertDialog(
            onDismissRequest = { exerciseToDelete = null },
            title = { Text("種目の削除") },
            text = { Text("本日の記録から「${exerciseToDelete?.exercise?.name}」と記録されたセットを削除しますか？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        exerciseToDelete?.let {
                            viewModel.removeExerciseFromDaily(it.workoutExercise.id)
                        }
                        exerciseToDelete = null
                    }
                ) {
                    Text("削除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { exerciseToDelete = null }) {
                    Text("キャンセル")
                }
            }
        )
    }

    if (showImportConfirmDialog && pendingImportUri != null) {
        val uri = pendingImportUri!!
        AlertDialog(
            onDismissRequest = {
                showImportConfirmDialog = false
                pendingImportUri = null
            },
            title = { Text("データのインポート確認") },
            text = {
                Text("選択したファイルからデータを取り込みます。\n\n・未登録の種目は自動で新規登録されます。\n・同一日付の記録が存在する場合は、バックアップ側の内容で上書き更新されます。\n\nインポートを実行しますか？")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showImportConfirmDialog = false
                        pendingImportUri = null
                        context.contentResolver.openInputStream(uri)?.use { inputStream ->
                            viewModel.importData(inputStream)
                        }
                    }
                ) {
                    Text("インポート実行")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showImportConfirmDialog = false
                        pendingImportUri = null
                    }
                ) {
                    Text("キャンセル")
                }
            }
        )
    }

    if (isBackupProcessing) {
        AlertDialog(
            onDismissRequest = { /* 処理中はキャンセル不可 */ },
            title = { Text("処理中...") },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(36.dp))
                    Text("データを処理しています。しばらくお待ちください。")
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
fun DailyExerciseCard(
    item: WorkoutExerciseWithDetails,
    onAddSetClick: () -> Unit,
    onEditSetClick: (WorkoutSetEntity) -> Unit,
    onDeleteSetClick: (Long) -> Unit,
    onDeleteExerciseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header: Exercise name, BodyPart badge, volume, and delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BodyPartBadge(bodyPart = item.exercise.bodyPart)
                    Text(
                        text = item.exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDeleteExerciseClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "種目を削除",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (item.sets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "合計: ${item.sets.size}セット (${item.totalReps}回)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (item.totalVolume > 0.0) {
                        Text(
                            text = "最高: ${if (item.maxWeight % 1.0 == 0.0) item.maxWeight.toInt() else item.maxWeight}kg / ボリューム: ${item.totalVolume.toInt()}kg",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(6.dp))

            // Sets list
            if (item.sortedSets.isEmpty()) {
                Text(
                    text = "まだセットが記録されていません",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                item.sortedSets.forEach { set ->
                    SetRow(
                        set = set,
                        onEdit = { onEditSetClick(set) },
                        onDelete = { onDeleteSetClick(set.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Add Set Button
            OutlinedButton(
                onClick = onAddSetClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("セットを追加")
            }
        }
    }
}

@Composable
fun SetRow(
    set: WorkoutSetEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Set number badge
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${set.setNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            // Weight & Reps
            val weightDisplay = if (set.weightKg % 1.0 == 0.0) "${set.weightKg.toInt()}" else "${set.weightKg}"
            Text(
                text = "$weightDisplay kg  ×  ${set.reps} 回",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )

            if (set.memo.isNotBlank()) {
                Text(
                    text = "(${set.memo})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "セット編集",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "セット削除",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
