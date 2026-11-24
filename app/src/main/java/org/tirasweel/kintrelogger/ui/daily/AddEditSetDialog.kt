package org.tirasweel.kintrelogger.ui.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.tirasweel.kintrelogger.data.entity.WorkoutSetEntity

@Composable
fun AddEditSetDialog(
    exerciseName: String,
    setToEdit: WorkoutSetEntity? = null,
    nextSetNumber: Int = 1,
    defaultWeightKg: Double = 0.0,
    defaultReps: Int = 10,
    defaultSetCount: Int = 3,
    previousRecordSummary: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (weightKg: Double, reps: Int, setCount: Int, memo: String) -> Unit
) {
    val isEditing = setToEdit != null

    val initialWeight = setToEdit?.weightKg ?: defaultWeightKg
    val initialReps = setToEdit?.reps ?: defaultReps

    var weightText by remember {
        mutableStateOf(
            if (initialWeight > 0.0) {
                if (initialWeight % 1.0 == 0.0) initialWeight.toInt().toString() else initialWeight.toString()
            } else "0"
        )
    }
    var repsText by remember {
        mutableStateOf(if (initialReps > 0) initialReps.toString() else "10")
    }
    var setCountText by remember {
        mutableStateOf(if (isEditing) "1" else defaultSetCount.toString())
    }
    var memo by remember { mutableStateOf(setToEdit?.memo ?: "") }

    var isWeightError by remember { mutableStateOf(false) }
    var isRepsError by remember { mutableStateOf(false) }
    var isSetCountError by remember { mutableStateOf(false) }

    fun adjustWeight(delta: Double) {
        val current = weightText.toDoubleOrNull() ?: 0.0
        val updated = (current + delta).coerceAtLeast(0.0)
        weightText = if (updated % 1.0 == 0.0) updated.toInt().toString() else updated.toString()
        isWeightError = false
    }

    val parsedReps = repsText.toIntOrNull() ?: 0
    val parsedSetCount = if (isEditing) 1 else (setCountText.toIntOrNull() ?: 1)
    val parsedWeight = weightText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isEditing) {
                        "第 ${setToEdit.setNumber} セットの編集"
                    } else {
                        "セットの記録（回数 × セット数）"
                    },
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (previousRecordSummary != null && !isEditing) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "前回の実績: $previousRecordSummary",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // 1. Weight Input
                Column {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = {
                            weightText = it
                            isWeightError = it.toDoubleOrNull() == null
                        },
                        label = { Text("重量 (kg)") },
                        trailingIcon = { Text("kg") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = isWeightError,
                        supportingText = {
                            if (isWeightError) Text("有効な数値を入力してください")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssistChip(onClick = { adjustWeight(-5.0) }, label = { Text("-5") })
                        AssistChip(onClick = { adjustWeight(-2.5) }, label = { Text("-2.5") })
                        AssistChip(onClick = { adjustWeight(2.5) }, label = { Text("+2.5") })
                        AssistChip(onClick = { adjustWeight(5.0) }, label = { Text("+5") })
                    }
                }

                // 2. Reps and Sets (回数 × セット数)
                if (!isEditing) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "運動量（回数 × セット数）",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = repsText,
                                onValueChange = {
                                    repsText = it
                                    isRepsError = it.toIntOrNull() == null || it.toInt() <= 0
                                },
                                label = { Text("回数") },
                                trailingIcon = { Text("回") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                isError = isRepsError,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = "×",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = setCountText,
                                onValueChange = {
                                    setCountText = it
                                    isSetCountError = it.toIntOrNull() == null || it.toInt() <= 0
                                },
                                label = { Text("セット数") },
                                trailingIcon = { Text("set") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                isError = isSetCountError,
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Quick chips for Reps
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "回数:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            listOf(8, 10, 12, 15, 20).forEach { r ->
                                FilterChip(
                                    selected = repsText == r.toString(),
                                    onClick = {
                                        repsText = r.toString()
                                        isRepsError = false
                                    },
                                    label = { Text("${r}回") }
                                )
                            }
                        }

                        // Quick chips for Sets
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "セット:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            listOf(1, 2, 3, 4, 5).forEach { s ->
                                FilterChip(
                                    selected = setCountText == s.toString(),
                                    onClick = {
                                        setCountText = s.toString()
                                        isSetCountError = false
                                    },
                                    label = { Text("${s}セット") }
                                )
                            }
                        }

                        // Preview Box
                        if (parsedReps > 0 && parsedSetCount > 0 && !isWeightError) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val weightLabel = if (parsedWeight > 0.0) "${parsedWeight}kg" else "自重"
                                val endSetNumber = nextSetNumber + parsedSetCount - 1
                                val setRange = if (parsedSetCount == 1) {
                                    "第${nextSetNumber}セット"
                                } else {
                                    "第${nextSetNumber}〜${endSetNumber}セット"
                                }
                                val totalReps = parsedReps * parsedSetCount

                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "登録内容: $weightLabel × ${parsedReps}回 × ${parsedSetCount}セット",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "$setRange として計 $totalReps 回を一括追加します",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Editing single set
                    Column {
                        OutlinedTextField(
                            value = repsText,
                            onValueChange = {
                                repsText = it
                                isRepsError = it.toIntOrNull() == null || it.toInt() <= 0
                            },
                            label = { Text("回数 (reps)") },
                            trailingIcon = { Text("回") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = isRepsError,
                            supportingText = {
                                if (isRepsError) Text("1以上の整数を入力してください")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(8, 10, 12, 15, 20).forEach { r ->
                                FilterChip(
                                    selected = repsText == r.toString(),
                                    onClick = {
                                        repsText = r.toString()
                                        isRepsError = false
                                    },
                                    label = { Text("${r}回") }
                                )
                            }
                        }
                    }
                }

                // 3. Memo Input
                OutlinedTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    label = { Text("メモ（任意）") },
                    placeholder = { Text("例: ドロップセット, 追い込み, フォーム重視") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val weight = weightText.toDoubleOrNull()
                    val reps = repsText.toIntOrNull()
                    val setCount = if (isEditing) 1 else (setCountText.toIntOrNull() ?: 1)

                    if (weight == null) {
                        isWeightError = true
                        return@TextButton
                    }
                    if (reps == null || reps <= 0) {
                        isRepsError = true
                        return@TextButton
                    }
                    if (setCount <= 0) {
                        isSetCountError = true
                        return@TextButton
                    }

                    onConfirm(weight, reps, setCount, memo.trim())
                }
            ) {
                Text(
                    text = if (isEditing) {
                        "更新"
                    } else if (parsedSetCount > 1) {
                        "${parsedSetCount}セット追加"
                    } else {
                        "追加"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル")
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}
