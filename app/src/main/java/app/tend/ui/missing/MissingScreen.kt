package app.tend.ui.missing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.tend.model.HERBERT_AFTER
import app.tend.model.HERBERT_GATHER
import app.tend.model.MISSING_HABITS
import app.tend.model.MISSING_NOW
import app.tend.model.Need
import app.tend.model.region
import app.tend.ui.LinkCard
import app.tend.ui.SectionLabel
import app.tend.ui.Steps
import app.tend.ui.TendCard
import app.tend.ui.support.ChooseRegionLine
import app.tend.ui.support.ServiceActions
import app.tend.ui.support.SupportLine
import app.tend.ui.theme.Palette

/** What to do right now if they're missing, then how to plan ahead. Opened from the Guide, for every type of dementia. */
@Composable
fun MissingScreen(regionCode: String, onOpenSupport: () -> Unit, onOpenHerbert: () -> Unit, onBack: () -> Unit) {
    val services = region(regionCode)?.services.orEmpty()
    val emergency = services.firstOrNull { it.need == Need.URGENT && it.phone != null }
    Page("If they go missing", onBack) {
        item {
            InfoCard("If they're missing now", Palette.ClaySoft) {
                Steps(MISSING_NOW)
                when {
                    emergency != null -> SupportLine(emergency)
                    regionCode.isEmpty() -> ChooseRegionLine(onOpenSupport)
                    else -> Text("Call your local emergency number", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
        item { SectionLabel("Plan ahead", inset = 8.dp) }
        // The form is a UK police one, so it's left out for "Somewhere else".
        if (regionCode.isEmpty() || services.any { it.need == Need.MISSING }) item {
            LinkCard("form", "The Herbert Protocol", "A form that helps the police find them sooner", onOpenHerbert, Modifier.padding(vertical = 4.dp))
        }
        item { InfoCard("Small things that help") { Steps(MISSING_HABITS) } }
    }
}

/** Explains the form and hands over to the page that has it. Tend never keeps or sends the form itself. */
@Composable
fun HerbertScreen(regionCode: String, onOpenSupport: () -> Unit, onBack: () -> Unit) {
    val form = region(regionCode)?.services?.firstOrNull { it.need == Need.MISSING }
    Page("The Herbert Protocol", onBack) {
        item {
            Text(
                "A form you fill in now, in case they ever go missing. It gives the police what they need straight away, so you don't have to remember it all on a hard day.",
                style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft, modifier = Modifier.padding(8.dp),
            )
        }
        item {
            InfoCard("Get the form") {
                when {
                    regionCode.isEmpty() -> ChooseRegionLine(onOpenSupport)
                    form == null -> Text(
                        "This form is used by police in the UK. Where you live, ask your local police if they have something like it.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    else -> {
                        Text(form.about, style = MaterialTheme.typography.bodyLarge)
                        ServiceActions(form, webLabel = form.org)
                    }
                }
            }
        }
        item {
            InfoCard("What to gather") {
                HERBERT_GATHER.forEach {
                    Row {
                        Text("\u2022", style = MaterialTheme.typography.bodyLarge, color = Palette.Sage, modifier = Modifier.width(16.dp))
                        Text(it, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Text("Fill in as much as you can. It doesn't have to be complete.", style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
            }
        }
        item { InfoCard("Once it's filled in") { Steps(HERBERT_AFTER) } }
        item {
            Text(
                "Tend doesn't keep the form or send it to anyone.",
                style = MaterialTheme.typography.bodyMedium, color = Palette.Muted, modifier = Modifier.padding(8.dp),
            )
        }
    }
}

@Composable
private fun Page(title: String, onBack: () -> Unit, content: LazyListScope.() -> Unit) {
    Surface(color = Palette.Cream, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            }
            LazyColumn(Modifier.widthIn(max = 640.dp), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp), content = content)
        }
    }
}

@Composable
private fun InfoCard(title: String, color: Color = Palette.Paper, content: @Composable () -> Unit) {
    TendCard(color = color, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}
