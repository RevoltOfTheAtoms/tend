package app.tend.ui.hospital

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.tend.model.HOSPITAL_PACK
import app.tend.model.HOSPITAL_STAY
import app.tend.model.HOSPITAL_TELL
import app.tend.model.Need
import app.tend.model.region
import app.tend.ui.Bullets
import app.tend.ui.InfoCard
import app.tend.ui.InfoPage
import app.tend.ui.support.ChooseRegionLine
import app.tend.ui.support.ServiceActions
import app.tend.ui.theme.Palette

/** What to pack and tell staff, and the form that does some of the telling. Tend never keeps or sends the form itself. */
@Composable
fun HospitalScreen(regionCode: String, onOpenSupport: () -> Unit, onBack: () -> Unit) {
    val form = region(regionCode)?.services?.firstOrNull { it.need == Need.HOSPITAL }
    InfoPage("Going into hospital", onBack) {
        item {
            Text(
                "Hospital can be noisy and confusing for someone with dementia. These help staff look after them well.",
                style = MaterialTheme.typography.bodyLarge, color = Palette.InkSoft, modifier = Modifier.padding(8.dp),
            )
        }
        item {
            InfoCard("Help staff get to know them") {
                when {
                    regionCode.isEmpty() -> {
                        Text("There's a free form you can fill in for them, and it depends on where you live.", style = MaterialTheme.typography.bodyLarge)
                        ChooseRegionLine(onOpenSupport)
                    }
                    form == null -> Text(
                        "Ask the hospital if they have a form about what matters to a patient. Some call it a hospital passport.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    else -> {
                        Text(form.name, style = MaterialTheme.typography.titleSmall)
                        Text(form.about, style = MaterialTheme.typography.bodyLarge)
                        ServiceActions(form, webLabel = form.org)
                    }
                }
            }
        }
        item {
            InfoCard("What to pack") {
                Bullets(HOSPITAL_PACK)
                Text(
                    "Put their name on everything, and leave valuables at home if you can. Keep this list handy in case they have to go in suddenly.",
                    style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft,
                )
            }
        }
        item { InfoCard("What to tell staff") { Bullets(HOSPITAL_TELL) } }
        item { InfoCard("While they're there") { Bullets(HOSPITAL_STAY) } }
    }
}
