package org.tirasweel.kintrelogger.ui.daily

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.ui.text.style.TextOverflow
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
    val allTemplates by viewModel.allTemplates.collectAsState()
    val previousRecords by viewModel.previousRecords.collectAsState()
    val backupEvent by viewModel.backupEvent.collectAsState()
    val isBackupProcessing by viewModel.isBackupProcessing.collectAsState()

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showDatePicker by remember { mutableStateOf(false) }
    var showSelectExerciseDialog by remember { mutableStateOf(false) }
    var showSelectTemplateDialog by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }

    // Import confirmation dialog state
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var showImportConfirmDialog by remember { mutableStateOf(false) }

    // Storage Access Framework Launchers
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportData(context.contentResolver, uri)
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
    var defaultSetCountForNewSet by remember { mutableStateOf(3) }
    var previousRecordSummaryForDialog by remember { mutableStateOf<String?>(null) }

    // Exercise deletion confirmation
    var exerciseToDelete by remember { mutableStateOf<WorkoutExerciseWithDetails?>(null) }

    // Session memo state
    var isEditingMemo by remember { mutableStateOf(false) }
    var memoDraft by remember { mutableStateOf("") }
    var showDaySummary by remember { mutableStateOf(false) }

    val isToday = selectedDate == LocalDate.now()
    val exercises = sessionWithDetails?.sortedExercises ?: emptyList()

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
                                text = { Text("テンプレートから適用") },
                                onClick = {
                                    showOptionsMenu = false
                                    showSelectTemplateDialog = true
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.FitnessCenter,
                                        contentDescription = null
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("本日の種目をテンプレート保存") },
                                enabled = exercises.isNotEmpty(),
                                onClick = {
                                    showOptionsMenu = false
                                    showSaveTemplateDialog = true
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = null
                                    )
                                }
                            )
                            HorizontalDivider()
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
            // Compact Date Navigation Header
            val totalVolume = sessionWithDetails?.totalVolume ?: 0.0
            val totalSets = sessionWithDetails?.totalSetsCount ?: 0

            Surface(
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { viewModel.goToPreviousDay() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "前日へ",
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showDatePicker = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = selectedDate.toJapaneseDisplayString(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (exercises.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = "${exercises.size}種目",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                memoDraft = sessionWithDetails?.session?.memo ?: ""
                                showDaySummary = !showDaySummary
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "本日のサマリー・日報メモ",
                                tint = if (showDaySummary || sessionWithDetails?.session?.memo?.isNotBlank() == true) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.goToNextDay() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "翌日へ",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Collapsible Summary Panel & Memo (展開時のみ表示)
            AnimatedVisibility(visible = showDaySummary) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "種目数: ${exercises.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "総セット: $totalSets",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                if (totalVolume > 0.0) {
                                    Text(
                                        text = "総負荷: ${totalVolume.toInt()} kg",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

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
                                    showDaySummary = false
                                }
                            ) {
                                Text("メモを保存して閉じる")
                            }
                        }
                    }
                }
            }

            // Main List (2-column Grid)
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
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showSelectTemplateDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FitnessCenter,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("テンプレートから適用")
                            }
                            Button(
                                onClick = { showSelectExerciseDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("種目を追加")
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 80.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = exercises,
                        key = { it.workoutExercise.id }
                    ) { exerciseWithDetails ->
                        val previousRecord = previousRecords[exerciseWithDetails.exercise.id]
                        DailyExerciseCard(
                            item = exerciseWithDetails,
                            previousRecordSummary = previousRecord?.summaryText,
                            onAddSetClick = {
                                val lastSet = exerciseWithDetails.sortedSets.lastOrNull()
                                if (lastSet != null) {
                                    defaultWeightForNewSet = lastSet.weightKg
                                    defaultRepsForNewSet = lastSet.reps
                                    defaultSetCountForNewSet = 1
                                    previousRecordSummaryForDialog = null
                                } else if (previousRecord != null) {
                                    defaultWeightForNewSet = previousRecord.weightKg
                                    defaultRepsForNewSet = previousRecord.reps
                                    defaultSetCountForNewSet = previousRecord.setCount
                                    previousRecordSummaryForDialog = previousRecord.summaryText
                                } else {
                                    defaultWeightForNewSet = 0.0
                                    defaultRepsForNewSet = 10
                                    defaultSetCountForNewSet = 3
                                    previousRecordSummaryForDialog = null
                                }
                                setDialogTargetExercise = exerciseWithDetails
                                setDialogTargetSet = null
                            },
                            onEditSetClick = { set ->
                                defaultSetCountForNewSet = 1
                                previousRecordSummaryForDialog = null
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

    if (showSelectTemplateDialog) {
        SelectTemplateDialog(
            templates = allTemplates,
            onSelectTemplate = { templateId ->
                viewModel.applyTemplate(templateId)
                showSelectTemplateDialog = false
            },
            onDeleteTemplate = { templateId ->
                viewModel.deleteTemplate(templateId)
            },
            onDismiss = { showSelectTemplateDialog = false }
        )
    }

    if (showSaveTemplateDialog) {
        SaveTemplateDialog(
            exerciseCount = exercises.size,
            onDismiss = { showSaveTemplateDialog = false },
            onSave = { name ->
                viewModel.saveCurrentAsTemplate(name)
                showSaveTemplateDialog = false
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
            defaultSetCount = defaultSetCountForNewSet,
            previousRecordSummary = previousRecordSummaryForDialog,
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
                        viewModel.importData(context.contentResolver, uri)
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

data class GroupedWorkoutSet(
    val weightKg: Double,
    val reps: Int,
    val memo: String,
    val sets: List<WorkoutSetEntity>
) {
    val count: Int get() = sets.size
}

fun List<WorkoutSetEntity>.groupConsecutiveSets(): List<GroupedWorkoutSet> {
    if (isEmpty()) return emptyList()
    val groups = mutableListOf<GroupedWorkoutSet>()
    var currentGroupSets = mutableListOf<WorkoutSetEntity>()

    for (set in this) {
        val firstInGroup = currentGroupSets.firstOrNull()
        if (firstInGroup == null) {
            currentGroupSets.add(set)
        } else if (firstInGroup.weightKg == set.weightKg && firstInGroup.reps == set.reps && firstInGroup.memo == set.memo) {
            currentGroupSets.add(set)
        } else {
            val first = currentGroupSets.first()
            groups.add(GroupedWorkoutSet(first.weightKg, first.reps, first.memo, currentGroupSets.toList()))
            currentGroupSets = mutableListOf(set)
        }
    }
    if (currentGroupSets.isNotEmpty()) {
        val first = currentGroupSets.first()
        groups.add(GroupedWorkoutSet(first.weightKg, first.reps, first.memo, currentGroupSets.toList()))
    }
    return groups
}

@Composable
fun DailyExerciseCard(
    item: WorkoutExerciseWithDetails,
    previousRecordSummary: String? = null,
    onAddSetClick: () -> Unit,
    onEditSetClick: (WorkoutSetEntity) -> Unit,
    onDeleteSetClick: (Long) -> Unit,
    onDeleteExerciseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            // Header: BodyPart badge and delete icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BodyPartBadge(bodyPart = item.exercise.bodyPart)

                IconButton(
                    onClick = onDeleteExerciseClick,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "種目を削除",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Exercise Title (Compact & Ellipsis)
            Text(
                text = item.exercise.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
            )

            // Subtitle: Sets count and total volume, or previous record
            if (item.sets.isNotEmpty()) {
                Text(
                    text = "${item.sets.size}セット · ${item.totalVolume.toInt()}kg",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            } else if (previousRecordSummary != null) {
                Text(
                    text = "前回: $previousRecordSummary",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            } else {
                Text(
                    text = "セット未記録",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            // Sets list (Grouped)
            val groupedSets = item.sortedSets.groupConsecutiveSets()
            if (groupedSets.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    groupedSets.forEach { group ->
                        GroupedSetItem(
                            group = group,
                            onEditSet = onEditSetClick,
                            onDeleteSet = onDeleteSetClick
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Compact Add Set Button
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAddSetClick() }
            ) {
                Text(
                    text = "+ セット追加",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun GroupedSetItem(
    group: GroupedWorkoutSet,
    onEditSet: (WorkoutSetEntity) -> Unit,
    onDeleteSet: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    val weightDisplay = if (group.weightKg % 1.0 == 0.0) "${group.weightKg.toInt()}" else "${group.weightKg}"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f))
            .border(
                BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                RoundedCornerShape(6.dp)
            )
    ) {
        // Summary row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    if (group.count == 1) {
                        onEditSet(group.sets.first())
                    } else {
                        isExpanded = !isExpanded
                    }
                }
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$weightDisplay kg × ${group.reps}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (group.count > 1) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = if (group.count > 1) "${group.count}s" else "1s",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (group.count > 1) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }

                if (group.count > 1) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "内訳を閉じる" else "内訳を展開",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Expanded individual sets (when group.count > 1)
        AnimatedVisibility(visible = isExpanded && group.count > 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 4.dp, bottom = 4.dp)
            ) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(vertical = 2.dp)
                )
                group.sets.forEach { set ->
                    SetRow(
                        set = set,
                        onEdit = { onEditSet(set) },
                        onDelete = { onDeleteSet(set.id) }
                    )
                }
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
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Set number badge
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${set.setNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            // Weight & Reps
            val weightDisplay = if (set.weightKg % 1.0 == 0.0) "${set.weightKg.toInt()}" else "${set.weightKg}"
            Text(
                text = "$weightDisplay kg  ×  ${set.reps} 回",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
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
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "セット編集",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "セット削除",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
