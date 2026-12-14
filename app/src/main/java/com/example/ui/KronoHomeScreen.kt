package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.KronoSfx
import com.example.data.DeadlineDateUtils
import com.example.data.TaskPriority
import com.example.data.WorkTask
import com.example.ui.components.HeroFocusWidget
import com.example.ui.components.InteractiveTaskWidgetCard
import com.example.ui.components.KronoAtmosphericBackdrop
import com.example.ui.components.TaskEditorSheet
import com.example.ui.components.accentColor
import com.example.ui.components.kronoGlassSurface
import com.example.ui.theme.KronoAmberGlow
import com.example.ui.theme.KronoError
import com.example.ui.theme.KronoGlassBorder
import com.example.ui.theme.KronoGlassDark
import com.example.ui.theme.KronoInkOnWhite
import com.example.ui.theme.KronoOrangeRim
import com.example.ui.theme.KronoPureWhite
import com.example.ui.theme.KronoSuccess
import com.example.ui.theme.KronoTextMuted
import com.example.ui.theme.KronoTextPrimary
import com.example.ui.theme.KronoTextSecondary
import java.util.Calendar

@Composable
fun KronoHomeScreen(
    viewModel: TaskViewModel,
    userDisplayName: String?,
    onSignOutClick: () -> Unit
) {
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val heroIndex by viewModel.heroIndex.collectAsStateWithLifecycle()
    val sfxEnabled by viewModel.sfxEnabled.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    var showCreateSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<WorkTask?>(null) }

    LaunchedEffect(Unit) {
        viewModel.soundEngine.play(KronoSfx.WELCOME)
    }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    KronoAtmosphericBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            when (val state = tasksState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(color = KronoPureWhite)
                            Text(
                                text = "MENYELARAS WIDGET KERJA…",
                                style = MaterialTheme.typography.labelMedium,
                                color = KronoTextSecondary
                            )
                        }
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .kronoGlassSurface()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Ralat Sambungan",
                                style = MaterialTheme.typography.headlineMedium,
                                color = KronoError
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = KronoTextSecondary
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val allTasks = state.data
                    val orderedTasks = remember(allTasks, sortMode) {
                        when (sortMode) {
                            SortMode.PRIORITI -> allTasks.sortedWith(
                                compareBy<WorkTask> { it.completed }
                                    .thenBy { it.priorityEnum.rankOrder }
                                    .thenBy { it.deadlineEpochMillis }
                                    .thenBy { it.sortOrder }
                            )
                            SortMode.DATELINE -> allTasks.sortedWith(
                                compareBy<WorkTask> { it.completed }
                                    .thenBy { it.deadlineEpochMillis }
                                    .thenBy { it.priorityEnum.rankOrder }
                            )
                        }
                    }

                    val filteredTasks = remember(orderedTasks, selectedTab) {
                        when (selectedTab) {
                            DashboardTab.SEMUA -> orderedTasks
                            DashboardTab.UTAMA -> orderedTasks.filter {
                                !it.completed && (it.priorityEnum == TaskPriority.A || it.priorityEnum == TaskPriority.B)
                            }
                            DashboardTab.SELESAI -> orderedTasks.filter { it.completed }
                        }
                    }

                    val activeTasks = remember(orderedTasks) { orderedTasks.filter { !it.completed } }
                    val heroPool = if (filteredTasks.isNotEmpty()) filteredTasks else orderedTasks
                    val safeHeroIndex = if (heroPool.isEmpty()) 0 else heroIndex.coerceIn(0, heroPool.lastIndex)
                    val heroTask = heroPool.getOrNull(safeHeroIndex)

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isWide = maxWidth >= 660.dp
                        val horizontalPad = if (isWide) 28.dp else 18.dp
                        val taskRows = remember(filteredTasks, isWide) {
                            if (isWide) filteredTasks.chunked(2) else filteredTasks.map { listOf(it) }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 1040.dp)
                                .align(Alignment.TopCenter),
                            contentPadding = PaddingValues(
                                start = horizontalPad,
                                end = horizontalPad,
                                top = 12.dp,
                                bottom = 128.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // 1. Top Smoked Pill Navigation Bar
                            item(key = "header_nav") {
                                KronoHeaderBar(
                                    selectedTab = selectedTab,
                                    sfxEnabled = sfxEnabled,
                                    onSelectTab = viewModel::selectTab,
                                    onToggleSfx = viewModel::toggleSfx,
                                    onSignOut = {
                                        viewModel.soundEngine.play(KronoSfx.TAP)
                                        onSignOutClick()
                                    },
                                    isWide = isWide
                                )
                            }

                            // 2. Daily Welcome Banner (every day when opened)
                            item(key = "daily_welcome") {
                                DailyWelcomeWidget(
                                    userDisplayName = userDisplayName,
                                    activeCount = activeTasks.size,
                                    completedCount = allTasks.count { it.completed },
                                    urgentTask = activeTasks.minByOrNull { it.deadlineEpochMillis }
                                )
                            }

                            // 3. Interactive Hero Focus Stage Widget (inspired by sample image)
                            if (heroTask != null) {
                                item(key = "hero_focus") {
                                    HeroFocusWidget(
                                        task = heroTask,
                                        currentIndex = safeHeroIndex,
                                        totalCount = heroPool.size,
                                        onPrevTask = { viewModel.stepHeroIndex(-1, heroPool.size) },
                                        onNextTask = { viewModel.stepHeroIndex(1, heroPool.size) },
                                        onPriorityClick = { prio -> viewModel.changePriority(heroTask, prio) },
                                        onShiftDays = { delta -> viewModel.shiftDeadlineDays(heroTask, delta) },
                                        onOpenDeadlineEditor = { editingTask = heroTask },
                                        onToggleComplete = { viewModel.toggleCompleted(heroTask) },
                                        onNewTaskClick = {
                                            viewModel.soundEngine.play(KronoSfx.TAP)
                                            showCreateSheet = true
                                        }
                                    )
                                }
                            }

                            // 4. Sort & Section Header Pill Bar
                            item(key = "section_bar") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "WIDGET KERJA (${filteredTasks.size})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = KronoTextPrimary
                                        )
                                        Text(
                                            text = "Sentuh A–E atau butang dateline untuk ubah serta-merta",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = KronoTextMuted
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(KronoGlassDark)
                                            .border(1.dp, KronoGlassBorder, RoundedCornerShape(50))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.toggleSortMode()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("sort_toggle_pill"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = null,
                                            tint = KronoAmberGlow,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = sortMode.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KronoTextPrimary
                                        )
                                    }
                                }
                            }

                            // 5. Empty State or Adaptive Bento Widget Grid
                            if (filteredTasks.isEmpty()) {
                                item(key = "empty_state") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .kronoGlassSurface()
                                            .padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = KronoAmberGlow,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.empty_title),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = KronoTextPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.empty_subtitle),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = KronoTextSecondary
                                        )
                                    }
                                }
                            } else {
                                items(
                                    items = taskRows,
                                    key = { row -> row.joinToString("_") { it.id } }
                                ) { rowTasks ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        rowTasks.forEach { task ->
                                            val indexInPool = heroPool.indexOfFirst { it.id == task.id }
                                            InteractiveTaskWidgetCard(
                                                task = task,
                                                isSpotlighted = heroTask?.id == task.id,
                                                onSelectSpotlight = {
                                                    if (indexInPool >= 0) {
                                                        viewModel.setHeroIndex(indexInPool)
                                                    }
                                                },
                                                onPriorityClick = { prio ->
                                                    viewModel.changePriority(task, prio)
                                                },
                                                onShiftDays = { delta ->
                                                    viewModel.shiftDeadlineDays(task, delta)
                                                },
                                                onOpenEditor = {
                                                    viewModel.soundEngine.play(KronoSfx.TAP)
                                                    editingTask = task
                                                },
                                                onToggleComplete = {
                                                    viewModel.toggleCompleted(task)
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (isWide && rowTasks.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // 6. Floating Bottom Mini-Widget Dock (safe with navigationBarsPadding)
                        FloatingBottomFocusDock(
                            nextUrgentTask = activeTasks.minByOrNull { it.deadlineEpochMillis },
                            onQuickAdd = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.soundEngine.play(KronoSfx.TAP)
                                showCreateSheet = true
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                        )
                    }

                    if (showCreateSheet) {
                        TaskEditorSheet(
                            editingTask = null,
                            soundEngine = viewModel.soundEngine,
                            onDismiss = { showCreateSheet = false },
                            onSave = { title, priority, deadlineMillis, notes ->
                                viewModel.addTask(
                                    title = title,
                                    priority = priority,
                                    deadlineMillis = deadlineMillis,
                                    notes = notes,
                                    currentCount = allTasks.size
                                )
                            }
                        )
                    }

                    editingTask?.let { taskToEdit ->
                        TaskEditorSheet(
                            editingTask = taskToEdit,
                            soundEngine = viewModel.soundEngine,
                            onDismiss = { editingTask = null },
                            onSave = { title, priority, deadlineMillis, notes ->
                                viewModel.updateTaskDetails(
                                    task = taskToEdit,
                                    title = title,
                                    priority = priority,
                                    deadlineMillis = deadlineMillis,
                                    notes = notes
                                )
                            },
                            onDelete = { id -> viewModel.deleteTask(id) }
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp)
            )
        }
    }
}

@Composable
private fun KronoHeaderBar(
    selectedTab: DashboardTab,
    sfxEnabled: Boolean,
    onSelectTab: (DashboardTab) -> Unit,
    onToggleSfx: () -> Unit,
    onSignOut: () -> Unit,
    isWide: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Brand monogram matching top-left "JM JACKET MASTERS"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(KronoPureWhite),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "KN",
                        style = MaterialTheme.typography.labelMedium,
                        color = KronoInkOnWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = "KRONO STUDIO",
                    style = MaterialTheme.typography.labelLarge,
                    color = KronoTextPrimary
                )
            }

            if (isWide) {
                NavPillCapsule(
                    selectedTab = selectedTab,
                    onSelectTab = onSelectTab
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onToggleSfx,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(KronoGlassDark)
                        .border(
                            1.dp,
                            if (sfxEnabled) KronoAmberGlow.copy(alpha = 0.7f) else KronoGlassBorder,
                            CircleShape
                        )
                        .testTag("toggle_sfx_button")
                ) {
                    Icon(
                        imageVector = if (sfxEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = stringResource(R.string.cd_toggle_sfx),
                        tint = if (sfxEnabled) KronoAmberGlow else KronoTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(KronoGlassDark)
                        .border(1.dp, KronoGlassBorder, CircleShape)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = stringResource(R.string.cd_sign_out),
                        tint = KronoTextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (!isWide) {
            NavPillCapsule(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun NavPillCapsule(
    selectedTab: DashboardTab,
    onSelectTab: (DashboardTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(KronoGlassDark)
            .border(1.dp, KronoGlassBorder, RoundedCornerShape(50))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DashboardTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) KronoPureWhite else Color.Transparent)
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 16.dp, vertical = 9.dp)
                    .testTag("tab_${tab.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) KronoInkOnWhite else KronoTextSecondary,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun DailyWelcomeWidget(
    userDisplayName: String?,
    activeCount: Int,
    completedCount: Int,
    urgentTask: WorkTask?
) {
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Selamat Pagi"
            in 12..14 -> "Selamat Tengah Hari"
            in 15..18 -> "Selamat Petang"
            else -> "Selamat Malam"
        }
    }
    val firstName = userDisplayName?.trim()?.split(" ")?.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Bos"
    val todayHeader = remember { DeadlineDateUtils.formatTodayHeader() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(KronoAmberGlow)
            )
            Text(
                text = "$todayHeader · TAKLIMAT HARIAN",
                style = MaterialTheme.typography.labelSmall,
                color = KronoAmberGlow
            )
        }

        Text(
            text = "$greeting,\n$firstName.",
            style = MaterialTheme.typography.displayLarge,
            color = KronoTextPrimary
        )

        val summaryLine = if (urgentTask != null) {
            val cd = DeadlineDateUtils.countdownText(urgentTask.deadlineEpochMillis, false)
            "$activeCount tugasan aktif menanti · Paling hampir: ${urgentTask.title} ($cd)."
        } else {
            "Semua tugasan selesai ($completedCount selesai). Masa untuk rancang sasaran baru."
        }
        Text(
            text = summaryLine,
            style = MaterialTheme.typography.bodyLarge,
            color = KronoTextSecondary
        )
    }
}

@Composable
private fun FloatingBottomFocusDock(
    nextUrgentTask: WorkTask?,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .kronoGlassSurface(
                shape = RoundedCornerShape(30.dp),
                fillColor = KronoGlassDark
            )
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        KronoOrangeRim.copy(alpha = 0.14f)
                    )
                )
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            visible = nextUrgentTask != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.weight(1f)
        ) {
            if (nextUrgentTask != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(nextUrgentTask.priorityEnum.accentColor()),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = nextUrgentTask.priorityEnum.code,
                            style = MaterialTheme.typography.labelLarge,
                            color = KronoInkOnWhite,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column {
                        Text(
                            text = nextUrgentTask.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = KronoTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = DeadlineDateUtils.countdownText(nextUrgentTask.deadlineEpochMillis, false),
                            style = MaterialTheme.typography.labelSmall,
                            color = KronoAmberGlow
                        )
                    }
                }
            }
        }

        if (nextUrgentTask == null) {
            Text(
                text = stringResource(R.string.bottom_motto).replace("\n", " "),
                style = MaterialTheme.typography.bodyMedium,
                color = KronoTextSecondary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Surface(
            onClick = onQuickAdd,
            shape = RoundedCornerShape(50),
            color = KronoPureWhite,
            contentColor = KronoInkOnWhite,
            modifier = Modifier.testTag("dock_add_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.cta_add_short),
                    style = MaterialTheme.typography.labelLarge,
                    color = KronoInkOnWhite
                )
            }
        }
    }
}
