package app.tend.ui.support

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.tend.model.DementiaType
import app.tend.model.ELSEWHERE
import app.tend.model.Need
import app.tend.model.REGIONS
import app.tend.model.Service
import app.tend.model.region
import app.tend.model.servicesFor
import app.tend.ui.SectionLabel
import app.tend.ui.TendCard
import app.tend.ui.VSpace
import app.tend.ui.theme.Palette

private const val ADD_A_COUNTRY = "https://github.com/RevoltOfTheAtoms/tend/blob/main/CONTRIBUTING.md#support-services-for-your-country"

/** Where the region sits in the UI, e.g. "England, United Kingdom"; blank until chosen. */
fun regionLabel(code: String): String = when (code) {
    "" -> ""
    ELSEWHERE -> "Somewhere else"
    else -> region(code)?.let { "${it.name}, ${it.country}" }.orEmpty()
}

@Composable
fun SupportScreen(regionCode: String, type: DementiaType, onRegionChange: (String) -> Unit, onBack: () -> Unit) {
    var picking by rememberSaveable { mutableStateOf(regionCode.isEmpty()) }
    val chosen = region(regionCode)

    Surface(color = Palette.Cream, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
                Text(if (picking) "Where do you live?" else "Support near you", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            }

            LazyColumn(Modifier.widthIn(max = 640.dp), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
                if (picking) {
                    REGIONS.groupBy { it.country }.forEach { (country, regions) ->
                        item { SectionLabel(country, inset = 8.dp) }
                        item {
                            TendCard(padding = 0.dp, modifier = Modifier.fillMaxWidth()) {
                                regions.forEachIndexed { i, r ->
                                    if (i > 0) HorizontalDivider(color = Palette.Line, modifier = Modifier.padding(start = 16.dp))
                                    RegionRow(r.name, r.code == regionCode) { onRegionChange(r.code); picking = false }
                                }
                            }
                        }
                    }
                    item {
                        TendCard(padding = 0.dp, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                            RegionRow("Somewhere else", regionCode == ELSEWHERE) { onRegionChange(ELSEWHERE); picking = false }
                        }
                    }
                    return@LazyColumn
                }

                item {
                    TendCard(padding = 0.dp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(regionLabel(regionCode), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            TextButton(onClick = { picking = true }) { Text("Change", color = Palette.Sage) }
                        }
                    }
                }

                if (chosen == null) {
                    item {
                        TendCard(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                            Text("No services for your country yet", style = MaterialTheme.typography.titleMedium)
                            VSpace(4.dp)
                            Text(
                                "In an emergency, call your local emergency number. Anyone can add their country's services to Tend.",
                                style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft,
                            )
                            VSpace(12.dp)
                            ServiceActions(Service(Need.READ, "Add your country", "", url = ADD_A_COUNTRY), webLabel = "Add your country")
                        }
                    }
                } else {
                    Need.entries.forEach { need ->
                        val services = chosen.servicesFor(type).filter { it.need == need }
                        if (services.isEmpty()) return@forEach
                        item { SectionLabel(if (need == Need.FOR_TYPE) "${type.label} dementia" else need.label, inset = 8.dp) }
                        items(services, key = { need.name + it.name }) { service ->
                            TendCard(
                                color = if (need == Need.URGENT) Palette.ClaySoft else Palette.Paper,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            ) {
                                Text(service.name, style = MaterialTheme.typography.titleMedium)
                                VSpace(2.dp)
                                Text(service.about, style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
                                service.cost?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft) }
                                VSpace(12.dp)
                                ServiceActions(service)
                            }
                        }
                    }
                }

                if (chosen != null) item {
                    VSpace(24.dp)
                    Text(
                        "Tend doesn't give medical advice. These services can.",
                        style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RegionRow(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Outlined.Check, contentDescription = null, tint = Palette.Sage)
    }
}

/** Call and website buttons. Tend has no internet access: both hand over to the phone's dialer or browser. */
@Composable
fun ServiceActions(service: Service, webLabel: String = "Website") {
    val uri = LocalUriHandler.current
    fun open(target: String) = runCatching { uri.openUri(target) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        service.phone?.let { phone ->
            OutlinedButton(onClick = { open("tel:" + phone.filter(Char::isDigit)) }) {
                Icon(Icons.Outlined.Call, contentDescription = null, tint = Palette.Sage, modifier = Modifier.padding(end = 8.dp))
                // Non-breaking spaces keep the number on one line when the text is large.
                Text("Call " + phone.replace(' ', '\u00A0'), color = Palette.Ink)
            }
        }
        service.url?.let { url ->
            OutlinedButton(onClick = { open(url) }) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = Palette.Sage, modifier = Modifier.padding(end = 8.dp))
                Text(webLabel, color = Palette.Ink)
            }
        }
    }
}

/** A compact row for the Guide: the service's name and one button, Call when it has a number. */
@Composable
fun SupportLine(service: Service) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(service.name, style = MaterialTheme.typography.titleSmall)
            if (service.phone != null) service.cost?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft) }
        }
        ServiceActions(if (service.phone != null) service.copy(url = null) else service)
    }
}

/** Shown in the Guide before a region is chosen. */
@Composable
fun ChooseRegionLine(onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Text("Choose where you live for local support", style = MaterialTheme.typography.titleSmall, color = Palette.Sage)
    }
}
