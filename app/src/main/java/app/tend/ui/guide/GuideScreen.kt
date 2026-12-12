package app.tend.ui.guide

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.tend.data.Profile
import app.tend.model.DementiaType
import app.tend.model.FOUNDATIONS
import app.tend.model.GuideCard
import app.tend.model.Need
import app.tend.model.Service
import app.tend.model.region
import app.tend.model.URGENT
import app.tend.model.typeCards
import app.tend.ui.IconBadge
import app.tend.ui.ScreenHeader
import app.tend.ui.SectionLabel
import app.tend.ui.TendCard
import app.tend.ui.support.ChooseRegionLine
import app.tend.ui.support.ServiceActions
import app.tend.ui.support.SupportLine
import app.tend.ui.support.regionLabel
import app.tend.ui.theme.Palette
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider

@Composable
fun GuideScreen(profile: Profile, onTypeChange: (DementiaType) -> Unit, onOpenSupport: () -> Unit) {
    // null = no region chosen yet, so cards offer the choice instead of links.
    val services = if (profile.region.isEmpty()) null else region(profile.region)?.services.orEmpty()
    // The dementia helpline shows once, under Support near you; cards only add lines with another purpose.
    fun lines(need: Need) = if (need == Need.SPECIALIST) emptyList() else services?.filter { it.need == need }
    val helpline = services?.firstOrNull { it.need == Need.SPECIALIST }
    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
        item { ScreenHeader(title = "In the moment") }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DementiaType.entries) { t ->
                    FilterChip(
                        selected = t == profile.type,
                        onClick = { onTypeChange(t) },
                        label = { Text(t.label) },
                        shape = MaterialTheme.shapes.medium,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Palette.Paper,
                            selectedContainerColor = Palette.Sage,
                            selectedLabelColor = Palette.Paper,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true, selected = t == profile.type,
                            borderColor = Palette.Line, selectedBorderColor = Palette.Sage,
                        ),
                        modifier = Modifier.height(40.dp),
                    )
                }
            }
        }
        item { GuideItem(URGENT, lines(URGENT.need), onOpenSupport, background = Palette.ClaySoft, modifier = Modifier.padding(top = 16.dp)) }
        item {
            TendCard(onClick = onOpenSupport, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge("call")
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Support near you", style = MaterialTheme.typography.titleMedium)
                        Text(
                            regionLabel(profile.region).ifEmpty { "Helplines and services where you live" },
                            style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft,
                        )
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = Palette.Muted)
                }
                helpline?.let {
                    HorizontalDivider(color = Palette.Line, modifier = Modifier.padding(vertical = 16.dp))
                    SupportLine(it)
                }
            }
        }

        val specific = typeCards(profile.type)
        item { SectionLabel(if (profile.type == DementiaType.NOT_SURE) "Before a diagnosis" else profile.type.label) }
        // Shown once for the type, so the cards below only repeat what to call.
        val typeHelp = listOfNotNull(services?.firstOrNull { profile.type in it.typePages }) +
            services.orEmpty().filter { it.need == Need.FOR_TYPE && profile.type in it.types }
        if (typeHelp.isNotEmpty()) item { TypeHelp(profile.type, typeHelp) }
        items(specific, key = { "t" + it.title }) { GuideItem(it, lines(it.need), onOpenSupport) }

        item { SectionLabel("Everyday foundations") }
        items(FOUNDATIONS, key = { "f" + it.title }) { GuideItem(it, lines(it.need), onOpenSupport) }
    }
}

@Composable
private fun GuideItem(
    card: GuideCard,
    support: List<Service>?,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = Palette.Paper,
) {
    var open by rememberSaveable(card.title) { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "chevron")

    TendCard(
        color = background,
        onClick = { open = !open },
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).animateContentSize()
            .semantics { stateDescription = if (open) "Expanded" else "Collapsed" },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val urgent = background != Palette.Paper
            IconBadge(card.icon, if (urgent) Palette.Paper else Palette.Cream, if (urgent) Palette.Clay else Palette.InkSoft)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(card.title, style = MaterialTheme.typography.titleMedium)
                Text(card.summary, style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
            }
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = Palette.InkSoft, modifier = Modifier.rotate(turn))
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                card.steps.forEachIndexed { i, step ->
                    Row {
                        Text("${i + 1}", style = MaterialTheme.typography.titleMedium, color = Palette.Sage, modifier = Modifier.width(24.dp))
                        Text(step, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                if (support == null || support.isNotEmpty()) {
                    HorizontalDivider(color = Palette.Line)
                    if (support == null) ChooseRegionLine(onOpenSupport) else support.forEach { SupportLine(it) }
                } else if (card.need == Need.URGENT) {
                    // No services listed where they live yet, so the step's "urgent number below" still leads somewhere.
                    HorizontalDivider(color = Palette.Line)
                    Text("Call your local emergency number", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

/** Where to read more about the chosen type: the nation's own health page on it, then its specialist charity. */
@Composable
private fun TypeHelp(type: DementiaType, services: List<Service>) {
    TendCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("More on ${type.fullName}", style = MaterialTheme.typography.titleMedium)
            services.forEach { s -> ServiceActions(s.copy(phone = null, url = s.typePages[type] ?: s.url), webLabel = s.org) }
        }
    }
}
