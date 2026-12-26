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
import androidx.compose.material3.Icon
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
import app.tend.model.whatsNew
import app.tend.ui.BackBar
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
private fun WhatsNew(version: String, changes: List<String>) {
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
            changes.forEach { item ->
                Row {
                    Text("\u2022", style = MaterialTheme.typography.bodyLarge, color = Palette.Sage, modifier = Modifier.width(16.dp))
                    Text(styled(item), style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft)
                }
            }
        }
    }
}

private data class HowTo(val icon: String, val title: String, val body: String)

private val HOW_TO = listOf(
    HowTo(
        "morning", "Today",
        "The day's routine, like medication, meals, drinks and fresh air. Tap an item when it's done and the ring fills. " +
            "Use Add to routine for your own, or press and hold an item to change or remove it. The ticks clear each morning.",
    ),
    HowTo(
        "alarm", "Reminders",
        "Give a routine item a time and Tend reminds you then, even when it's closed. You can snooze it for 10 minutes. " +
            "If it isn't ticked 15 minutes later, you get one more. At 20:00, an evening check-in tells you if anything is left " +
            "or nothing was logged. You can turn that off in Settings.",
    ),
    HowTo(
        "memory", "Log",
        "When something happens, like a repeated question, a confused moment or a good afternoon, tap what fits and add a few words if you like. " +
            "Each note keeps its date, so you can look back later. Tap a note to change it or when it happened, or press and hold to delete it.",
    ),
    HowTo(
        "doctor", "For the doctor",
        "At the top of Log, this counts how often things happened in the last 30 days and lists what you wrote, with dates. " +
            "Share it by message or email before an appointment, so you don't have to remember it all in the room.",
    ),
    HowTo(
        "words", "Guide",
        "Short advice for hard moments, like repeated questions, agitation, not being recognised or late-afternoon confusion. " +
            "It also has what to do if they go missing, and who to call where you live. Pick the type of dementia at the top " +
            "to see advice for it. If you're not sure yet, start with Getting a diagnosis.",
    ),
    HowTo(
        "recognise", "People",
        "Add family and friends with a photo and a few things to talk about, then look through them together. " +
            "A face and a story can help more than a name.",
    ),
)

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() }
    val changes = remember {
        runCatching { whatsNew(context.assets.open("CHANGELOG.md").bufferedReader().use { it.readText() }, BuildConfig.TEND_VERSION) }.getOrNull().orEmpty()
    }

    Surface(color = Palette.Cream, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            BackBar("About Tend", onBack)

            LazyColumn(Modifier.widthIn(max = 640.dp), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
                item {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "A private notebook for looking after someone with dementia",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            "Tend is for you and your family, not the person with dementia. Use it to keep up with the day's routine, " +
                                "write down what you notice and find advice when things get hard.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Palette.InkSoft,
                        )
                    }
                }

                if (changes.isNotEmpty()) {
                    item {
                        TendCard(padding = 0.dp, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            WhatsNew(BuildConfig.TEND_VERSION, changes)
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
                            Fact("Stays on this phone", "There's no account and nothing is uploaded. If you change phones, save a copy in Settings first and restore it on the new one.")
                            Fact("Type of dementia", "Change it any time in the Guide or in Settings. Tend shows advice and log choices to match.")
                            Fact("Not medical advice", "Tend has general advice on caring for someone. For anything about their health or medication, speak to their doctor.")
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
                                    "Call emergency services if their face droops, an arm is weak, their speech is slurred, they've had a serious fall, or you think they're in danger.",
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
