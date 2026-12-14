package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DeadlineDateUtils
import com.example.data.TaskPriority
import com.example.data.WorkTask
import com.example.ui.theme.KronoAmberGlow
import com.example.ui.theme.KronoGlassBorder
import com.example.ui.theme.KronoGlassDark
import com.example.ui.theme.KronoGlassSurfaceElevated
import com.example.ui.theme.KronoInkOnWhite
import com.example.ui.theme.KronoOrangeRim
import com.example.ui.theme.KronoPureWhite
import com.example.ui.theme.KronoSuccess
import com.example.ui.theme.KronoTextMuted
import com.example.ui.theme.KronoTextPrimary
import com.example.ui.theme.KronoTextSecondary

@Composable
fun HeroFocusWidget(
    task: WorkTask,
    currentIndex: Int,
    totalCount: Int,
    onPrevTask: () -> Unit,
    onNextTask: () -> Unit,
    onPriorityClick: (TaskPriority) -> Unit,
    onShiftDays: (Int) -> Unit,
    onOpenDeadlineEditor: () -> Unit,
    onToggleComplete: () -> Unit,
    onNewTaskClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val accent = task.priorityEnum.accentColor()
    val deadlineText = task.deadlineLabel.ifBlank {
        DeadlineDateUtils.formatShortDate(task.deadlineEpochMillis)
    }
    val countdown = DeadlineDateUtils.countdownText(task.deadlineEpochMillis, task.completed)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .kronoGlassSurface(
                shape = RoundedCornerShape(30.dp),
                fillColor = KronoGlassSurfaceElevated,
                borderColor = KronoGlassBorder
            )
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.16f),
                        Color.Transparent,
                        KronoOrangeRim.copy(alpha = 0.10f)
                    )
                )
            )
            .padding(20.dp)
            .testTag("hero_focus_widget")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Top bar: Circular < > steppers + status readout (mirroring sample image)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleGlassArrowButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrevTask()
                        },
                        contentDescription = stringResource(R.string.cd_prev_task),
                        testTag = "hero_prev_button"
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = KronoTextPrimary
                        )
                    }
                    CircleGlassArrowButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNextTask()
                        },
                        contentDescription = stringResource(R.string.cd_next_task),
                        testTag = "hero_next_button"
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = KronoTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${currentIndex + 1}/$totalCount · FOKUS",
                        style = MaterialTheme.typography.labelMedium,
                        color = KronoTextSecondary
                    )
                }

                // Countdown capsule
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.24f))
                        .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = countdown,
                        style = MaterialTheme.typography.labelMedium,
                        color = KronoTextPrimary
                    )
                }
            }

            // Middle row: Bold display title + right-side deadline metric (with strikethrough previous date)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.displayMedium.copy(
                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (task.completed) KronoTextMuted else KronoTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = task.notes.ifBlank {
                            "Prioriti ${task.priorityEnum.code} · ${task.priorityEnum.labelMalay}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = KronoTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Right-aligned deadline block (mirroring $149 / $199 strikethrough)
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenDeadlineEditor()
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("hero_deadline_trigger")
                ) {
                    Text(
                        text = deadlineText,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = KronoTextPrimary
                    )
                    if (!task.previousDeadlineLabel.isNullOrBlank() &&
                        task.previousDeadlineLabel != deadlineText
                    ) {
                        Text(
                            text = task.previousDeadlineLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                textDecoration = TextDecoration.LineThrough
                            ),
                            color = KronoTextMuted
                        )
                    } else {
                        Text(
                            text = "UBAH TARIKH",
                            style = MaterialTheme.typography.labelSmall,
                            color = KronoAmberGlow
                        )
                    }
                }
            }

            // Priority selector row (mirroring "Choose your size: 36 38 40")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.label_choose_priority),
                    style = MaterialTheme.typography.labelSmall,
                    color = KronoTextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TaskPriority.entries.forEach { priority ->
                        PriorityCircleButton(
                            priority = priority,
                            selected = task.priorityEnum == priority,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPriorityClick(priority)
                            },
                            modifier = Modifier.testTag("hero_priority_${priority.code}")
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    // Complete toggle orb
                    CompleteCheckOrb(
                        completed = task.completed,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleComplete()
                        },
                        modifier = Modifier.testTag("hero_complete_button")
                    )
                }
            }

            // Bottom quick action strip: Deadline quick-shift pills + Luminous White "+ Kerja Baru >" CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniGlassPill(
                        text = "-1H",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShiftDays(-1)
                        },
                        testTag = "hero_minus_day"
                    )
                    MiniGlassPill(
                        text = "+1H",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShiftDays(1)
                        },
                        testTag = "hero_plus_day"
                    )
                    MiniGlassPill(
                        text = "+7H",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShiftDays(7)
                        },
                        testTag = "hero_plus_week"
                    )
                }

                // Luminous White Pill CTA matching "Get the look >"
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNewTaskClick()
                    },
                    shape = RoundedCornerShape(50),
                    color = KronoPureWhite,
                    contentColor = KronoInkOnWhite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("hero_new_task_cta")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.cta_new_task),
                            style = MaterialTheme.typography.labelLarge,
                            color = KronoInkOnWhite
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveTaskWidgetCard(
    task: WorkTask,
    isSpotlighted: Boolean,
    onSelectSpotlight: () -> Unit,
    onPriorityClick: (TaskPriority) -> Unit,
    onShiftDays: (Int) -> Unit,
    onOpenEditor: () -> Unit,
    onToggleComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val accent = task.priorityEnum.accentColor()
    val deadlineText = task.deadlineLabel.ifBlank {
        DeadlineDateUtils.formatShortDate(task.deadlineEpochMillis)
    }
    val countdown = DeadlineDateUtils.countdownText(task.deadlineEpochMillis, task.completed)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .kronoGlassSurface(
                shape = RoundedCornerShape(26.dp),
                fillColor = if (isSpotlighted) Color(0x36FFF4F1) else Color(0x22FFF4F1),
                borderColor = if (isSpotlighted) KronoPureWhite.copy(alpha = 0.55f) else KronoGlassBorder,
                borderWidth = if (isSpotlighted) 1.5.dp else 1.dp
            )
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectSpotlight()
            }
            .padding(16.dp)
            .testTag("task_widget_${task.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header row: Priority badge, Title, Complete Check Orb
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (task.completed) 0.35f else 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = task.priorityEnum.code,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = KronoInkOnWhite
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (task.completed) KronoTextMuted else KronoTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = countdown,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (task.completed) KronoSuccess else accent
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenEditor()
                        },
                        modifier = Modifier.testTag("edit_task_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cd_edit_task),
                            tint = KronoTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    CompleteCheckOrb(
                        completed = task.completed,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleComplete()
                        },
                        modifier = Modifier.testTag("complete_task_${task.id}")
                    )
                }
            }

            if (task.notes.isNotBlank()) {
                Text(
                    text = task.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KronoTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Interactive Deadline Capsule + Quick Stepper Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .kronoSubtleGlass(shape = RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenEditor()
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DateRange,
                        contentDescription = null,
                        tint = KronoAmberGlow,
                        modifier = Modifier.size(16.dp)
                    )
                    Column {
                        Text(
                            text = deadlineText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = KronoTextPrimary
                        )
                        if (!task.previousDeadlineLabel.isNullOrBlank() &&
                            task.previousDeadlineLabel != deadlineText
                        ) {
                            Text(
                                text = task.previousDeadlineLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = KronoTextMuted
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniGlassPill(
                        text = "-1H",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShiftDays(-1)
                        },
                        testTag = "minus_day_${task.id}"
                    )
                    MiniGlassPill(
                        text = "+1H",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShiftDays(1)
                        },
                        testTag = "plus_day_${task.id}"
                    )
                    MiniGlassPill(
                        text = "UBAH",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenEditor()
                        },
                        testTag = "change_date_${task.id}"
                    )
                }
            }

            // Manual 1-tap Priority Switcher Bar (A B C D E)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "PRIORITI",
                    style = MaterialTheme.typography.labelSmall,
                    color = KronoTextMuted,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { priority ->
                        PriorityCircleButton(
                            priority = priority,
                            selected = task.priorityEnum == priority,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPriorityClick(priority)
                            },
                            modifier = Modifier.testTag("priority_${task.id}_${priority.code}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PriorityCircleButton(
    priority: TaskPriority,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) KronoPureWhite else KronoGlassDark,
        label = "prio_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) KronoInkOnWhite else KronoTextSecondary,
        label = "prio_fg"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "prio_scale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(bgColor)
            .border(
                width = 1.dp,
                color = if (selected) KronoPureWhite else KronoGlassBorder,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = priority.code,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun CompleteCheckOrb(
    completed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (completed) KronoSuccess else KronoGlassDark,
        label = "complete_bg"
    )
    val scale by animateFloatAsState(
        targetValue = if (completed) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "complete_scale"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 1.dp,
                color = if (completed) KronoSuccess else KronoGlassBorder,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = stringResource(R.string.cd_toggle_complete),
            tint = if (completed) KronoInkOnWhite else KronoTextSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun CircleGlassArrowButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    icon: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(KronoGlassDark)
            .border(1.dp, KronoGlassBorder, CircleShape)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            icon()
        }
    }
}

@Composable
private fun MiniGlassPill(
    text: String,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(KronoGlassDark)
            .border(1.dp, KronoGlassBorder, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = KronoTextPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}
