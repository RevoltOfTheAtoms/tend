package app.tend.ui.tutorial

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.tend.ui.IconBadge
import app.tend.ui.VSpace
import app.tend.ui.quick
import app.tend.ui.theme.Palette
import kotlinx.coroutines.launch

private data class Page(val icon: String, val title: String, val body: String)

/** `name` is blank on first boot, before setup has asked for it. */
private fun pages(name: String) = listOf(
    Page(
        "self", "Looking after ${name.ifBlank { "your loved one" }}",
        "Tend is a private notebook that stays on this phone. A minute here and there keeps track of how " +
            "${if (name.isBlank()) "they're" else "$name is"} doing.",
    ),
    Page(
        "morning", "Today",
        "Tap each part of the routine as it's done, like medication, meals and a walk. Press and hold one to change it or give it a time, " +
            "and Tend will remind you then. The ring starts fresh each morning.",
    ),
    Page(
        "memory", "Log what you notice",
        "When something happens, tap what fits and add a few words. Tap a note later to fix it or change when it happened. " +
            "Over time this becomes a dated summary you can share with their doctor.",
    ),
    Page(
        "words", "Help in the moment",
        "The Guide has calm, practical steps for hard moments. Choose the type of dementia at the top, or leave it on Not sure yet.",
    ),
    Page(
        "recognise", "Their people",
        "Add family and friends with a photo and things to talk about, then look through them together.",
    ),
)

@Composable
fun TutorialScreen(name: String, onDone: () -> Unit) {
    val content = pages(name)
    val pager = rememberPagerState { content.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == content.lastIndex

    BackHandler(enabled = pager.currentPage > 0) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }

    Surface(color = Palette.Cream, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDone) { Text("Skip", style = MaterialTheme.typography.labelLarge, color = Palette.InkSoft) }
            }

            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { index ->
                val page = content[index]
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(Modifier.widthIn(max = 480.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(120.dp).clip(CircleShape).background(Palette.SageSoft), contentAlignment = Alignment.Center) {
                            IconBadge(page.icon, Palette.Paper, Palette.Sage, size = 72.dp)
                        }
                        VSpace(40.dp)
                        Text(
                            page.title,
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() },
                        )
                        VSpace(16.dp)
                        Text(page.body, style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft, textAlign = TextAlign.Center)
                    }
                }
            }

            Row(
                Modifier.padding(vertical = 24.dp).semantics { contentDescription = "Page ${pager.currentPage + 1} of ${content.size}" },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                content.indices.forEach { i ->
                    val selected = i == pager.currentPage
                    val width by animateDpAsState(if (selected) 24.dp else 8.dp, quick(), label = "dot")
                    val color by animateColorAsState(if (selected) Palette.Sage else Palette.InkSoft.copy(alpha = 0.3f), quick(), label = "dotColor")
                    Box(Modifier.height(8.dp).width(width).clip(CircleShape).background(color))
                }
            }

            Button(
                onClick = { if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Sage),
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp).heightIn(min = 48.dp),
            ) { Text(if (last) "Get started" else "Next", style = MaterialTheme.typography.labelLarge) }
        }
    }
}
