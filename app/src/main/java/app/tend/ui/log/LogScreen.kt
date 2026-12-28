package app.tend.ui.log

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import app.tend.ui.DeleteButton
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.mutableLongStateOf
import app.tend.model.clampLogTime
import java.time.ZoneOffset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import app.tend.data.Observation
import app.tend.data.Profile
import app.tend.data.TendDao
import app.tend.data.sanitized
import kotlinx.coroutines.flow.map
import app.tend.model.Category
import app.tend.model.Limits
import app.tend.model.cleanText
import app.tend.model.isKnownCategory
import app.tend.model.limitInput
import app.tend.model.categoriesFor
import app.tend.model.category
import app.tend.tend
import app.tend.ui.IconBadge
import app.tend.ui.ScreenHeader
import app.tend.ui.SectionLabel
import app.tend.ui.TendCard
import app.tend.ui.VSpace
import app.tend.ui.theme.Palette
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class LogViewModel(private val dao: TendDao) : ViewModel() {
    val observations = dao.observations().map { rows -> rows.mapNotNull(Observation::sanitized) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    /** Adds a note, or replaces [existing] when editing one. */
    fun save(existing: Observation?, category: String, note: String, at: Long) = viewModelScope.launch {
        if (!isKnownCategory(category)) return@launch
        val o = Observation(
            id = existing?.id ?: 0,
            category = category,
            note = cleanText(note, Limits.NOTE),
            at = clampLogTime(at, System.currentTimeMillis(), kept = existing?.at),
        )
        if (existing == null) dao.insert(o) else dao.update(o)
    }
    fun delete(o: Observation) = viewModelScope.launch { dao.deleteObservation(o.id) }
}

@Composable
fun logViewModel(): LogViewModel {
    val dao = LocalContext.current.tend.db.dao()
    return viewModel { LogViewModel(dao) }
}

fun Observation.date(): LocalDate = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate()
fun Observation.time(): String = timeOf(at)
private fun timeOf(at: Long): String = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
private fun dateOf(at: Long): LocalDate = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate()

/** The note sheet: a new note in [category], or [existing] being edited. */
private data class Draft(val category: Category, val existing: Observation? = null)

/** Days with notes the Log shows at first, and how many more each "Show older notes" adds. */
private const val DAYS_SHOWN = 14

fun notes(count: Int) = if (count == 1) "1 note" else "$count notes"

fun dayLabel(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> d.format(DateTimeFormatter.ofPattern(if (d.year == today.year) "EEEE d MMMM" else "EEEE d MMMM yyyy"))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(profile: Profile, onOpenSummary: () -> Unit) {
    val vm = logViewModel()
    val observations by vm.observations.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf<Draft?>(null) }
    var deleting by remember { mutableStateOf<Observation?>(null) }
    var shownDays by rememberSaveable { mutableIntStateOf(DAYS_SHOWN) }
    // At the largest text size two tiles a row break words ("somethin-g"), so use one.
    val oneColumn = LocalDensity.current.fontScale >= 1.9f
    // Counted by For the doctor's own rule, so this card and the screen it opens always agree.
    val recentCount = summarise(observations).first.size

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (oneColumn) 1 else 2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { ScreenHeader(title = "What happened?", inset = 8.dp) }

        item(span = { GridItemSpan(maxLineSpan) }) {
            TendCard(onClick = onOpenSummary, modifier = Modifier.padding(vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge("doctor", Palette.SageSoft, Palette.Sage)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("For the doctor", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (recentCount == 0) "Every note lands here, ready to share" else "${notes(recentCount)} in the last $DAYS days",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.InkSoft,
                        )
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = Palette.Muted)
                }
            }
        }

        items(categoriesFor(profile.type), key = { it.key }) { c ->
            TendCard(onClick = { draft = Draft(c) }, padding = 16.dp) {
                IconBadge(c.key, size = 36.dp)
                Spacer(Modifier.height(16.dp))
                // Two lines reserved when tiles sit in pairs, so one-line labels don't make shorter tiles.
                Text(c.label, style = MaterialTheme.typography.bodyLarge, minLines = if (oneColumn) 1 else 2)
            }
        }

        val days = observations.groupBy { it.date() }.entries
        days.take(shownDays).forEach { (day, list) ->
            item(span = { GridItemSpan(maxLineSpan) }, key = "d$day") { SectionLabel(dayLabel(day), inset = 8.dp) }
            items(list, key = { it.id }, span = { GridItemSpan(maxLineSpan) }) { o -> ObservationRow(o, onClick = { draft = Draft(category(o.category), o) }, onLongPress = { deleting = o }) }
        }
        if (days.size > shownDays) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "older") {
                OutlinedButton(
                    onClick = { shownDays += DAYS_SHOWN },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 8.dp),
                ) { Text("Show older notes", color = Palette.Ink) }
            }
        }
    }

    draft?.let { d ->
        NoteSheet(
            draft = d,
            onDismiss = { draft = null },
            onSave = { note, at -> vm.save(d.existing, d.category.key, note, at); draft = null },
            onDelete = { deleting = d.existing; draft = null },
        )
    }

    deleting?.let { o ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this note?") },
            text = { Text("${category(o.category).label}, ${o.time()}") },
            confirmButton = { DeleteButton("Delete") { vm.delete(o); deleting = null } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Keep") } },
            containerColor = Palette.Paper,
        )
    }
}

@Composable
fun ObservationRow(o: Observation, onClick: (() -> Unit)? = null, onLongPress: (() -> Unit)? = null) {
    val c = category(o.category)
    TendCard(onClick = onClick, onLongClick = onLongPress, longClickLabel = "Delete", padding = 16.dp, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            IconBadge(c.key, size = 36.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(c.label, style = MaterialTheme.typography.titleMedium)
                if (o.note.isNotBlank()) Text(o.note, style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft)
            }
            Text(o.time(), style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteSheet(draft: Draft, onDismiss: () -> Unit, onSave: (note: String, at: Long) -> Unit, onDelete: () -> Unit) {
    val c = draft.category
    var note by remember { mutableStateOf(draft.existing?.note ?: "") }
    var at by remember { mutableLongStateOf(draft.existing?.at ?: System.currentTimeMillis()) }
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        containerColor = Palette.Paper,
    ) {
        Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(c.key)
                Spacer(Modifier.width(16.dp))
                Text(c.label, style = MaterialTheme.typography.titleLarge)
            }
            VSpace(24.dp)
            OutlinedTextField(
                value = note,
                onValueChange = { note = limitInput(it, Limits.NOTE, multiline = true) },
                label = { Text("What happened? (optional)") },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            )
            VSpace(16.dp)
            OutlinedButton(
                onClick = { pickingDate = true },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = Palette.InkSoft)
                Spacer(Modifier.width(8.dp))
                Text("${dayLabel(dateOf(at))}, ${timeOf(at)}", color = Palette.Ink, modifier = Modifier.weight(1f))
                Text("Change", color = Palette.Sage)
            }
            VSpace(24.dp)
            Button(
                onClick = { onSave(note, at) },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(if (draft.existing == null) "Save note" else "Save changes") }
            if (draft.existing != null) {
                VSpace(8.dp)
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Delete note", color = Palette.Clay)
                }
            }
        }
    }

    if (pickingDate) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val state = rememberDatePickerState(
            initialSelectedDateMillis = dateOf(at).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val d = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return !d.isAfter(today) && !d.isBefore(today.minusDays(Limits.LOG_DAYS_BACK.toLong()))
                }
                override fun isSelectableYear(year: Int) = year in today.year - 1..today.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        val day = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        val time = Instant.ofEpochMilli(at).atZone(zone).toLocalTime()
                        at = clampLogTime(day.atTime(time).atZone(zone).toInstant().toEpochMilli(), System.currentTimeMillis())
                    }
                    pickingDate = false
                    pickingTime = true
                }) { Text("Next") }
            },
            dismissButton = { TextButton(onClick = { pickingDate = false }) { Text("Cancel") } },
        ) { DatePicker(state = state, showModeToggle = false) }
    }

    if (pickingTime) {
        val zone = ZoneId.systemDefault()
        val current = Instant.ofEpochMilli(at).atZone(zone)
        val state = rememberTimePickerState(initialHour = current.hour, initialMinute = current.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            title = { Text("What time?") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    val picked = current.toLocalDate().atTime(state.hour, state.minute).atZone(zone).toInstant().toEpochMilli()
                    at = clampLogTime(picked, System.currentTimeMillis())
                    pickingTime = false
                }) { Text("Done") }
            },
            dismissButton = { TextButton(onClick = { pickingTime = false }) { Text("Cancel") } },
            containerColor = Palette.Paper,
        )
    }
}
