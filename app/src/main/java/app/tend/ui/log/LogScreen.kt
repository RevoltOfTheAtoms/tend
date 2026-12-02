package app.tend.ui.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    fun add(category: String, note: String) = viewModelScope.launch {
        if (!isKnownCategory(category)) return@launch
        dao.insert(Observation(category = category, note = cleanText(note, Limits.NOTE), at = System.currentTimeMillis()))
    }
    fun delete(o: Observation) = viewModelScope.launch { dao.deleteObservation(o.id) }
}

@Composable
fun logViewModel(): LogViewModel {
    val dao = LocalContext.current.tend.db.dao()
    return viewModel { LogViewModel(dao) }
}

fun Observation.date(): LocalDate = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate()
fun Observation.time(): String = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))

fun notes(count: Int) = if (count == 1) "1 note" else "$count notes"

fun dayLabel(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> d.format(DateTimeFormatter.ofPattern("EEEE d MMMM"))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(profile: Profile, onOpenSummary: () -> Unit) {
    val vm = logViewModel()
    val observations by vm.observations.collectAsStateWithLifecycle()
    var picked by remember { mutableStateOf<Category?>(null) }
    var deleting by remember { mutableStateOf<Observation?>(null) }
    val recentCount = observations.count { it.date() >= LocalDate.now().minusDays(30) }
    val full = GridItemSpan(2)

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { full }) { ScreenHeader(title = "What happened?", inset = 8.dp) }

        item(span = { full }) {
            TendCard(onClick = onOpenSummary, modifier = Modifier.padding(vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge("doctor", Palette.SageSoft, Palette.Sage)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("For the doctor", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (recentCount == 0) "Every note lands here, ready to share" else "${notes(recentCount)} in the last 30 days",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.InkSoft,
                        )
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = Palette.Muted)
                }
            }
        }

        items(categoriesFor(profile.type), key = { it.key }) { c ->
            TendCard(onClick = { picked = c }, padding = 16.dp, modifier = Modifier.heightIn(min = 116.dp)) {
                IconBadge(c.key, size = 36.dp)
                Spacer(Modifier.height(16.dp))
                Text(c.label, style = MaterialTheme.typography.bodyLarge)
            }
        }

        observations.groupBy { it.date() }.entries.take(14).forEach { (day, list) ->
            item(span = { full }, key = "d$day") { SectionLabel(dayLabel(day), inset = 8.dp) }
            items(list, key = { it.id }, span = { full }) { o -> ObservationRow(o, onLongPress = { deleting = o }) }
        }
    }

    picked?.let { c ->
        ModalBottomSheet(
            onDismissRequest = { picked = null },
            sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
            containerColor = Palette.Paper,
        ) {
            var note by remember { mutableStateOf("") }
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp).imePadding()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(c.key)
                    Spacer(Modifier.width(16.dp))
                    Text(c.label, style = MaterialTheme.typography.titleLarge)
                }
                VSpace(24.dp)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = limitInput(it, Limits.NOTE, multiline = true) },
                    placeholder = { Text("What happened? (optional)") },
                    minLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Palette.Sage, unfocusedBorderColor = Palette.Line),
                    modifier = Modifier.fillMaxWidth(),
                )
                VSpace(24.dp)
                Button(
                    onClick = { vm.add(c.key, note); picked = null },
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(containerColor = Palette.Sage),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { Text("Save note") }
            }
        }
    }

    deleting?.let { o ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this note?") },
            text = { Text("${category(o.category).label}, ${o.time()}") },
            confirmButton = { TextButton(onClick = { vm.delete(o); deleting = null }) { Text("Delete", color = Palette.Clay) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Keep") } },
            containerColor = Palette.Paper,
        )
    }
}

@Composable
fun ObservationRow(o: Observation, onLongPress: (() -> Unit)? = null) {
    val c = category(o.category)
    TendCard(onLongClick = onLongPress, padding = 16.dp, modifier = Modifier.fillMaxWidth()) {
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
