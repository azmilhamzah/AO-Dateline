package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.KronoSfx
import com.example.audio.KronoSoundEngine
import com.example.data.DeadlineDateUtils
import com.example.data.TaskPriority
import com.example.data.WorkTask
import com.example.ui.theme.KronoAmberGlow
import com.example.ui.theme.KronoError
import com.example.ui.theme.KronoGlassBorder
import com.example.ui.theme.KronoGlassDark
import com.example.ui.theme.KronoInkOnWhite
import com.example.ui.theme.KronoPlumBase
import com.example.ui.theme.KronoPureWhite
import com.example.ui.theme.KronoTextPrimary
import com.example.ui.theme.KronoTextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
    editingTask: WorkTask?,
    soundEngine: KronoSoundEngine,
    onDismiss: () -> Unit,
    onSave: (title: String, priority: TaskPriority, deadlineMillis: Long, notes: String) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(editingTask) { mutableStateOf(editingTask?.title ?: "") }
    var notes by remember(editingTask) { mutableStateOf(editingTask?.notes ?: "") }
    var selectedPriority by remember(editingTask) {
        mutableStateOf(editingTask?.priorityEnum ?: TaskPriority.B)
    }
    var deadlineMillis by remember(editingTask) {
        mutableLongStateOf(
            editingTask?.deadlineEpochMillis ?: DeadlineDateUtils.shiftDays(
                DeadlineDateUtils.todayUtcMidnightMillis(),
                7
            )
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = KronoPlumBase,
        contentColor = KronoTextPrimary,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingTask == null) {
                        stringResource(R.string.sheet_title_new)
                    } else {
                        stringResource(R.string.sheet_title_edit)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = KronoTextPrimary
                )
                if (editingTask != null && onDelete != null) {
                    IconButton(
                        onClick = {
                            soundEngine.play(KronoSfx.TAP)
                            onDelete(editingTask.id)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("sheet_delete_task")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_task),
                            tint = KronoError
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text(stringResource(R.string.field_task_title)) },
                placeholder = { Text(stringResource(R.string.placeholder_task_title)) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KronoPureWhite,
                    unfocusedBorderColor = KronoGlassBorder,
                    focusedTextColor = KronoTextPrimary,
                    unfocusedTextColor = KronoTextPrimary,
                    focusedLabelColor = KronoPureWhite,
                    unfocusedLabelColor = KronoTextSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_title_input")
            )

            // Priority selector A..E
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "TAHAP PRIORITI · ${selectedPriority.labelMalay}",
                    style = MaterialTheme.typography.labelMedium,
                    color = KronoTextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TaskPriority.entries.forEach { prio ->
                        PriorityCircleButton(
                            priority = prio,
                            selected = selectedPriority == prio,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                soundEngine.playPriority(prio.code)
                                selectedPriority = prio
                            },
                            modifier = Modifier.testTag("sheet_priority_${prio.code}")
                        )
                    }
                }
            }

            // Futuristic Deadline Presets + Custom Picker Trigger (non-calendar first!)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.field_deadline),
                        style = MaterialTheme.typography.labelMedium,
                        color = KronoTextSecondary
                    )
                    Text(
                        text = DeadlineDateUtils.formatFullDateWithYear(deadlineMillis),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = KronoAmberGlow
                    )
                }

                val today = DeadlineDateUtils.todayUtcMidnightMillis()
                val presets = listOf(
                    "Hari Ini" to today,
                    "Esok" to DeadlineDateUtils.shiftDays(today, 1),
                    "+3 Hari" to DeadlineDateUtils.shiftDays(today, 3),
                    "+1 Minggu" to DeadlineDateUtils.shiftDays(today, 7),
                    "+1 Bulan" to DeadlineDateUtils.shiftDays(today, 30)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { (label, millis) ->
                        val active = deadlineMillis == millis
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) KronoPureWhite else KronoGlassDark)
                                .border(
                                    1.dp,
                                    if (active) KronoPureWhite else KronoGlassBorder,
                                    RoundedCornerShape(50)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    soundEngine.play(KronoSfx.DEADLINE_SHIFT)
                                    deadlineMillis = millis
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) KronoInkOnWhite else KronoTextPrimary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(KronoAmberGlow.copy(alpha = 0.22f))
                            .border(1.dp, KronoAmberGlow, RoundedCornerShape(50))
                            .clickable {
                                soundEngine.play(KronoSfx.TAP)
                                showDatePicker = true
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                            .testTag("sheet_open_date_picker")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = KronoAmberGlow,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.cta_pick_exact_date),
                                style = MaterialTheme.typography.labelMedium,
                                color = KronoTextPrimary
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 500) notes = it },
                label = { Text(stringResource(R.string.field_notes)) },
                placeholder = { Text(stringResource(R.string.placeholder_notes)) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KronoPureWhite,
                    unfocusedBorderColor = KronoGlassBorder,
                    focusedTextColor = KronoTextPrimary,
                    unfocusedTextColor = KronoTextPrimary,
                    focusedLabelColor = KronoPureWhite,
                    unfocusedLabelColor = KronoTextSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_notes_input")
            )

            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isNotEmpty()) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(trimmed, selectedPriority, deadlineMillis, notes.trim())
                        onDismiss()
                    }
                },
                enabled = title.trim().isNotEmpty(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KronoPureWhite,
                    contentColor = KronoInkOnWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("sheet_save_button")
            ) {
                Text(
                    text = if (editingTask == null) {
                        stringResource(R.string.cta_create_task)
                    } else {
                        stringResource(R.string.cta_save_changes)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = deadlineMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { picked ->
                            soundEngine.play(KronoSfx.DEADLINE_SHIFT)
                            deadlineMillis = picked
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.cta_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cta_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
