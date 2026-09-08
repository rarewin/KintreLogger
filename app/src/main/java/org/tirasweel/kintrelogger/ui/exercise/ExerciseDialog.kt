package org.tirasweel.kintrelogger.ui.exercise

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.tirasweel.kintrelogger.data.entity.ExerciseEntity
import org.tirasweel.kintrelogger.data.model.BodyPart

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseDialog(
    exerciseToEdit: ExerciseEntity? = null,
    onDismiss: () -> Unit,
    onConfirm: (id: Long, name: String, bodyPart: BodyPart, memo: String) -> Unit
) {
    var name by remember { mutableStateOf(exerciseToEdit?.name ?: "") }
    var selectedBodyPart by remember { mutableStateOf(exerciseToEdit?.bodyPart ?: BodyPart.CHEST) }
    var memo by remember { mutableStateOf(exerciseToEdit?.memo ?: "") }
    var isNameError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (exerciseToEdit == null) "種目の新規登録" else "種目の編集",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (it.isNotBlank()) isNameError = false
                    },
                    label = { Text("種目名 *") },
                    placeholder = { Text("例: ベンチプレス") },
                    isError = isNameError,
                    supportingText = {
                        if (isNameError) {
                            Text("種目名を入力してください")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "対象部位",
                    style = MaterialTheme.typography.titleSmall
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BodyPart.entries.forEach { bodyPart ->
                        val isSelected = bodyPart == selectedBodyPart
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedBodyPart = bodyPart },
                            label = { Text(bodyPart.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = bodyPart.color.copy(alpha = 0.25f),
                                selectedLabelColor = bodyPart.color
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = memo,
                    onValueChange = { memo = it },
                    label = { Text("メモ（任意）") },
                    placeholder = { Text("マシンの高さやフォーム注意点など") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isBlank()) {
                        isNameError = true
                    } else {
                        onConfirm(
                            exerciseToEdit?.id ?: 0L,
                            name.trim(),
                            selectedBodyPart,
                            memo.trim()
                        )
                    }
                }
            ) {
                Text("保存")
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
