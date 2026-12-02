package app.tend.ui.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import app.tend.data.Profile
import app.tend.data.RoutineDone
import app.tend.data.RoutineTask
import app.tend.data.TendDao
import app.tend.data.sanitized
import app.tend.tend
import app.tend.model.Limits
import app.tend.model.cleanLine
import app.tend.ui.IconBadge
import app.tend.ui.ROUTINE_ICONS
import app.tend.ui.ScreenHeader
import app.tend.ui.SectionLabel
import app.tend.ui.TendCard
import app.tend.ui.TickRing
import app.tend.ui.quick
import app.tend.ui.settle
import app.tend.ui.theme.Palette
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class TodayState(
    val tasks: List<RoutineTask> = emptyList(),
    val done: Set<Long> = emptySet(),
    val day: LocalDate = LocalDate.now(),
) {
    val doneCount: Int get() = tasks.count { it.id in done }
    val allDone: Boolean get() = tasks.isNotEmpty() && doneCount == tasks.size
}

/** Emits the current date, re-checked every 30s, so an open app rolls over at midnight. */
private fun currentDay() = flow {
    while (true) {
        emit(LocalDate.now())
        delay(30_000)
    }
}.distinctUntilChanged()

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(private val dao: TendDao) : ViewModel() {
    val state = currentDay()
        .flatMapLatest { day -> combine(dao.tasks(), dao.doneOn(day.toString())) { tasks, done -> TodayState(tasks.map(RoutineTask::sanitized), done.toSet(), day) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayState())

    fun toggle(task: RoutineTask) = viewModelScope.launch {
        val current = state.value
        val row = RoutineDone(task.id, current.day.toString())
        if (task.id in current.done) dao.unmark(row) else dao.markDone(row)
    }

    fun add(title: String, icon: String, slot: Int) = viewModelScope.launch {
        val clean = cleanLine(title, Limits.TASK_TITLE)
        if (clean.isEmpty() || icon !in ROUTINE_ICONS || slot !in SLOTS.indices) return@launch
        dao.insert(RoutineTask(title = clean, icon = icon, slot = slot))
    }
    fun delete(task: RoutineTask) = viewModelScope.launch { dao.deleteTask(task.id) }
}

/** label to icon key, indexed by slot. */
val SLOTS = listOf("Morning" to "morning", "Afternoon" to "afternoon", "Evening" to "sleep")

@Composable
fun TodayScreen(profile: Profile, onEditProfile: () -> Unit, onOpenSettings: () -> Unit) {
    val dao = LocalContext.current.tend.db.dao()
    val vm = viewModel { TodayViewModel(dao) }
    val state by vm.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    var adding by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<RoutineTask?>(null) }

    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            ScreenHeader(
                eyebrow = state.day.format(DateTimeFormatter.ofPattern("EEEE d MMMM")),
                title = if (profile.name.isBlank()) "Today" else "${profile.name}'s day",
                titleAction = {
                    IconButton(onClick = onEditProfile) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit ${profile.displayName}'s details", tint = Palette.Muted, modifier = Modifier.size(20.dp))
                    }
                },
                trailing = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = Palette.Muted)
                    }
                },
            )
        }
        item { ProgressCard(state) }

        SLOTS.forEachIndexed { slot, (label, icon) ->
            val tasks = state.tasks.filter { it.slot == slot }
            if (tasks.isNotEmpty()) {
                item(key = "slot$slot") { SectionLabel(label, icon = icon) }
                items(tasks, key = { it.id }) { task ->
                    TaskRow(
                        task = task,
                        done = task.id in state.done,
                        onToggle = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            vm.toggle(task)
                        },
                        onLongPress = { removing = task },
                    )
                }
            }
        }

        item {
            TextButton(onClick = { adding = true }, modifier = Modifier.padding(start = 12.dp, top = 12.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = Palette.Sage, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add to routine", style = MaterialTheme.typography.labelLarge, color = Palette.Sage)
            }
        }
    }

    if (adding) AddTaskSheet(onDismiss = { adding = false }, onAdd = { t, i, s -> vm.add(t, i, s); adding = false })
    removing?.let { task ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remove from routine?", style = MaterialTheme.typography.titleLarge) },
            text = { Text(task.title, style = MaterialTheme.typography.bodyLarge) },
            confirmButton = { TextButton(onClick = { vm.delete(task); removing = null }) { Text("Remove", color = Palette.Clay) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Keep", color = Palette.Ink) } },
            containerColor = Palette.Paper,
        )
    }
}

@Composable
private fun ProgressCard(state: TodayState) {
    val total = state.tasks.size
    val fraction = if (total == 0) 0f else state.doneCount.toFloat() / total
    val animated by animateFloatAsState(fraction, settle(), label = "progress")
    val bg by animateColorAsState(if (state.allDone) Palette.Sage else Palette.Paper, settle(), label = "bg")
    val ink = if (state.allDone) Palette.Paper else Palette.Ink

    TendCard(color = bg, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), padding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                val track = if (state.allDone) Palette.Paper.copy(alpha = 0.25f) else Palette.Raised
                val arc = if (state.allDone) Palette.Paper else Palette.Sage
                Canvas(Modifier.size(64.dp)) {
                    val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(track, -90f, 360f, false, style = stroke)
                    drawArc(arc, -90f, 360f * animated, false, style = stroke)
                }
                Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = ink)
            }
            Spacer(Modifier.width(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (state.allDone) "All done today" else "${total - state.doneCount} left today",
                    style = MaterialTheme.typography.titleLarge,
                    color = ink,
                )
                Text(
                    "${state.doneCount} of $total done",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ink.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun TaskRow(task: RoutineTask, done: Boolean, onToggle: () -> Unit, onLongPress: () -> Unit) {
    val text by animateColorAsState(if (done) Palette.Muted else Palette.Ink, quick(), label = "text")

    TendCard(
        onClick = onToggle,
        onLongClick = onLongPress,
        padding = 12.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            .semantics { role = Role.Checkbox; stateDescription = if (done) "Done" else "Not done" },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(task.icon, if (done) Palette.SageSoft else Palette.Cream, if (done) Palette.Sage else Palette.InkSoft)
            Spacer(Modifier.width(12.dp))
            Text(
                task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = text,
                textDecoration = if (done) TextDecoration.LineThrough else null,
                modifier = Modifier.weight(1f),
            )
            TickRing(done, Modifier.padding(end = 4.dp))
        }
    }
}
