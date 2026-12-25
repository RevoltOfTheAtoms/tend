package app.tend.ui.log

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tend.data.Observation
import app.tend.data.Profile
import app.tend.model.DIAGNOSIS
import app.tend.model.DementiaType
import app.tend.model.category
import app.tend.ui.IconBadge
import app.tend.ui.iconFor
import app.tend.ui.SectionLabel
import app.tend.ui.TendCard
import app.tend.ui.VSpace
import app.tend.ui.theme.Palette
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** How far back For the doctor looks, and the card on the Log tab that opens it. */
internal const val DAYS = 30

data class CategoryCount(val key: String, val count: Int)

/** Notes from the last [DAYS] calendar days: today and the 29 before it, never one still to come. Keeps the order given (newest first). */
fun summarise(all: List<Observation>, today: LocalDate = LocalDate.now()): Pair<List<Observation>, List<CategoryCount>> {
    val since = today.minusDays(DAYS - 1L)
    val recent = all.filter { it.date() in since..today }
    val counts = recent.groupingBy { it.category }.eachCount().map { CategoryCount(it.key, it.value) }.sortedByDescending { it.count }
    return recent to counts
}

/** Every note in [recent] with words in it, none left out: the screen and the shared text both list these. */
fun written(recent: List<Observation>): List<Observation> = recent.filter { it.note.isNotBlank() }

fun shareText(profile: Profile, recent: List<Observation>, counts: List<CategoryCount>): String = buildString {
    val fmt = DateTimeFormatter.ofPattern("d MMM")
    appendLine("Notes about ${profile.displayName}, last $DAYS days")
    if (profile.type != DementiaType.NOT_SURE) appendLine("Diagnosis noted by family: ${profile.type.label}")
    appendLine()
    appendLine("How often:")
    counts.forEach { appendLine("\u2022 ${category(it.key).label}: ${it.count}") }
    val notes = written(recent)
    if (notes.isNotEmpty()) {
        appendLine()
        appendLine("Written notes:")
        notes.forEach { appendLine("\u2022 ${it.date().format(fmt)} ${it.time()}, ${category(it.category).label}: ${it.note}") }
    }
    appendLine()
    append("Recorded by family in the Tend app.")
}

@Composable
fun SummaryScreen(profile: Profile, onBack: () -> Unit) {
    val vm = logViewModel()
    val all by vm.observations.collectAsStateWithLifecycle()
    val (recent, counts) = remember(all) { summarise(all) }
    val context = LocalContext.current
    val max = counts.maxOfOrNull { it.count } ?: 1

    Surface(color = Palette.Cream, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
                Text("For the doctor", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            }

            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
                item {
                    TendCard(modifier = Modifier.fillMaxWidth()) {
                        Text(recent.size.toString(), style = MaterialTheme.typography.headlineMedium, color = Palette.Sage)
                        Text(if (recent.size == 1) "note in the last $DAYS days" else "notes in the last $DAYS days", style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft)
                    }
                }

                if (recent.isEmpty()) {
                    item {
                        VSpace(16.dp)
                        TendCard(color = Palette.SageSoft, modifier = Modifier.fillMaxWidth()) {
                            Text("Nothing logged yet", style = MaterialTheme.typography.titleMedium)
                            VSpace(4.dp)
                            Text(
                                "Each note from the Log tab lands here with its date, ready to share before an appointment.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Palette.InkSoft,
                            )
                        }
                    }
                } else {
                    item { SectionLabel("How often", inset = 8.dp) }
                    items(counts, key = { it.key }) { c ->
                        val cat = category(c.key)
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(iconFor(cat.key), contentDescription = null, tint = Palette.Muted, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(cat.label, style = MaterialTheme.typography.bodyLarge)
                                Box(Modifier.fillMaxWidth().height(8.dp).clip(MaterialTheme.shapes.small).background(Palette.Line)) {
                                    Box(
                                        Modifier.fillMaxHeight().fillMaxWidth(c.count / max.toFloat())
                                            .clip(MaterialTheme.shapes.small).background(Palette.Sage),
                                    )
                                }
                            }
                            Spacer(Modifier.width(16.dp))
                            Text(c.count.toString(), style = MaterialTheme.typography.titleLarge)
                        }
                    }

                    val withNotes = written(recent)
                    if (withNotes.isNotEmpty()) {
                        item { SectionLabel("Written notes", inset = 8.dp) }
                        items(withNotes, key = { it.id }) { o ->
                            Column(Modifier.padding(vertical = 4.dp)) {
                                Text(
                                    "${dayLabel(o.date())} \u00B7 ${o.time()}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Palette.InkSoft,
                                    modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                                )
                                ObservationRow(o)
                            }
                        }
                    }
                }

                if (profile.type == DementiaType.NOT_SURE) {
                    item {
                        VSpace(24.dp)
                        TendCard(color = Palette.ClaySoft, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(DIAGNOSIS.icon, Palette.Paper, Palette.Clay)
                                Spacer(Modifier.width(16.dp))
                                Text(DIAGNOSIS.title, style = MaterialTheme.typography.titleMedium)
                            }
                            VSpace(12.dp)
                            DIAGNOSIS.steps.forEach {
                                Text("\u2022  $it", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText(profile, recent, counts))
                    context.startActivity(Intent.createChooser(send, "Share summary"))
                },
                enabled = recent.isNotEmpty(),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Sage),
                modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Share summary")
            }
        }
    }
}
