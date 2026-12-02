package app.tend.ui.about

import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.draw.rotate
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.tend.BuildConfig
import app.tend.model.ChangeGroup
import app.tend.model.whatsNew
import app.tend.ui.IconBadge
import app.tend.ui.SectionLabel
import app.tend.ui.TendCard
import app.tend.ui.VSpace
import app.tend.ui.theme.Palette

private const val REPO = "https://github.com/RevoltOfTheAtoms/tend"

/** Opens [url] in the browser; Tend itself has no internet access. */
@Composable
private fun LinkRow(title: String, subtitle: String, url: String) {
    val uriHandler = LocalUriHandler.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .clickable(onClickLabel = "Open in browser") { uriHandler.openUri(url) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
        }
        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = Palette.Muted)
    }
}

/** Markdown-lite: **bold** shows in the ink colour at medium weight; *italics* and `code` marks are dropped. */
@Composable
private fun styled(markdown: String) = buildAnnotatedString {
    markdown.replace("`", "").split("**").forEachIndexed { i, part ->
        val text = part.replace("*", "")
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = Palette.Ink)) { append(text) } else append(text)
    }
}

/** Closed by default: a heading people can open, then the version's changes as short bullets. */
@Composable
private fun WhatsNew(version: String, changes: List<ChangeGroup>) {
    var open by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .clickable(onClickLabel = if (open) "Hide" else "Show") { open = !open }
            .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge("good")
        Spacer(Modifier.width(16.dp))
        Text("What's new in $version", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
        Icon(Icons.Outlined.ExpandMore, contentDescription = null, tint = Palette.Muted, modifier = Modifier.rotate(turn))
    }
    AnimatedVisibility(visible = open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            changes.forEach { group ->
                if (group.title.isNotEmpty()) Text(group.title, style = MaterialTheme.typography.titleSmall)
                group.items.forEach { item ->
                    Row {
                        Text("\u2022", style = MaterialTheme.typography.bodyLarge, color = Palette.Sage, modifier = Modifier.width(16.dp))
                        Text(styled(item), style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft)
                    }
                }
            }
        }
    }
}

private data class HowTo(val icon: String, val title: String, val body: String)

private val HOW_TO = listOf(
    HowTo(
        "morning", "Today",
        "A gentle daily routine for medication, meals, drinks and fresh air. Tap an item when it's done and the ring fills. " +
            "Add your own with Add to routine, or press and hold an item to change or remove it. It starts fresh each morning.",
    ),
    HowTo(
        "alarm", "Reminders",
        "Give a routine item a time and Tend reminds you then, even with the app closed. Tick it, snooze it for 10 minutes, " +
            "or let it remind you once more 15 minutes later. An evening check-in at 20:00 says what's left; turn it off in Settings.",
    ),
    HowTo(
        "memory", "Log",
        "When something happens, like a repeated question, a confused moment or a good afternoon, tap what fits and add a few words if you like. " +
            "Small notes with dates become a clear picture over time. Tap a note to change it or when it happened, or press and hold to delete it.",
    ),
    HowTo(
        "doctor", "For the doctor",
        "At the top of Log, this gathers the last 30 days into how often things happened and real examples. " +
            "Share it by message or email before an appointment. Doctors find dated examples far more useful than general worries.",
    ),
    HowTo(
        "words", "Guide",
        "Short, calm advice for hard moments: repeated questions, agitation, not being recognised, late-afternoon confusion. " +
            "Pick the type of dementia at the top to see guidance for it. If you're not sure yet, start with Getting a diagnosis.",
    ),
    HowTo(
        "recognise", "People",
        "Add family and friends with a photo and a few things to talk about. Look through them together. " +
            "Faces with stories often bring back more than names do.",
    ),
)

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() }
    val changes = remember(version) {
        version?.let { v -> runCatching { whatsNew(context.assets.open("CHANGELOG.md").bufferedReader().use { it.readText() }, v) }.getOrNull() }.orEmpty()
    }

    Surface(color = Palette.Cream, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
                Text("About Tend", style = MaterialTheme.typography.titleLarge)
            }

            LazyColumn(Modifier.widthIn(max = 640.dp), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
                item {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "A shared notebook for looking after someone with dementia",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            "Tend is for the family, not the person with dementia. It keeps the day's routine, what you notice, " +
                                "advice for hard moments and the people in their life in one calm place.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Palette.InkSoft,
                        )
                    }
                }

                if (changes.isNotEmpty()) {
                    item {
                        TendCard(padding = 0.dp, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            WhatsNew(version.orEmpty(), changes)
                        }
                    }
                }

                item { SectionLabel("How to use it", inset = 8.dp) }
                items(HOW_TO, key = { it.title }) { step ->
                    TendCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row {
                            IconBadge(step.icon)
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(step.title, style = MaterialTheme.typography.titleMedium)
                                Text(step.body, style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft)
                            }
                        }
                    }
                }

                item { SectionLabel("Good to know", inset = 8.dp) }
                item {
                    TendCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Fact("Stays on this phone", "Everything you add is stored only on this device. There is no account and nothing is uploaded.")
                            Fact("Type of dementia", "Change it any time from the Guide tab or in Settings. It changes which guidance and log options you see.")
                            Fact("Not medical advice", "The guidance is general caregiving support. For anything about their health or medication, speak to their doctor.")
                        }
                    }
                }
                item {
                    TendCard(color = Palette.ClaySoft, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        Row {
                            IconBadge("sudden", Palette.Paper, Palette.Clay)
                            Spacer(Modifier.width(16.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("In an emergency", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Call emergency services if they have face drooping, arm weakness, slurred speech, a serious fall, or you think they're in danger.",
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                    }
                }
                item { SectionLabel("Open source", inset = 8.dp) }
                item {
                    TendCard(padding = 0.dp, modifier = Modifier.fillMaxWidth()) {
                        LinkRow("Source code on GitHub", "github.com/RevoltOfTheAtoms/tend", REPO)
                        HorizontalDivider(color = Palette.Line, modifier = Modifier.padding(horizontal = 16.dp))
                        LinkRow("All versions", "What changed in each release", "$REPO/blob/main/CHANGELOG.md")
                    }
                }
                item {
                    VSpace(24.dp)
                    Text(
                        listOfNotNull("Tend", version?.let { "version $it (#${BuildConfig.COMMIT})" }).joinToString(" "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.Muted,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Fact(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft)
    }
}
