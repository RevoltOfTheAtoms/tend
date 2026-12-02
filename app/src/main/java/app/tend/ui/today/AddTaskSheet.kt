package app.tend.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.tend.model.Limits
import app.tend.model.cleanLine
import app.tend.model.limitInput
import app.tend.ui.ROUTINE_ICONS
import app.tend.ui.VSpace
import app.tend.ui.iconFor
import app.tend.ui.theme.Palette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTaskSheet(onDismiss: () -> Unit, onAdd: (String, String, Int) -> Unit) {
    var title by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf(ROUTINE_ICONS.keys.first()) }
    var slot by remember { mutableIntStateOf(0) }
    val focus = LocalFocusManager.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        containerColor = Palette.Paper,
    ) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp).imePadding()) {
            Text("Add to routine", style = MaterialTheme.typography.titleLarge)
            VSpace(20.dp)
            OutlinedTextField(
                value = title,
                onValueChange = { title = limitInput(it, Limits.TASK_TITLE) },
                placeholder = { Text("Phone call with Sam") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Palette.Sage, unfocusedBorderColor = Palette.Line),
                modifier = Modifier.fillMaxWidth(),
            )
            VSpace(20.dp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ROUTINE_ICONS.forEach { (key, name) ->
                    val selected = key == icon
                    Box(
                        Modifier.size(44.dp).clip(CircleShape)
                            .background(if (selected) Palette.SageSoft else Palette.Cream)
                            .border(1.5.dp, if (selected) Palette.Sage else Palette.Cream, CircleShape)
                            .clickable { icon = key },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(iconFor(key), contentDescription = name, tint = if (selected) Palette.Sage else Palette.InkSoft, modifier = Modifier.size(20.dp))
                    }
                }
            }
            VSpace(20.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SLOTS.forEachIndexed { i, (label, _) ->
                    FilterChip(
                        selected = slot == i,
                        onClick = { slot = i },
                        label = { Text(label) },
                        shape = MaterialTheme.shapes.small,
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Palette.SageSoft, selectedLabelColor = Palette.Ink),
                        modifier = Modifier.height(40.dp),
                    )
                }
            }
            VSpace(24.dp)
            Button(
                onClick = { onAdd(title, icon, slot) },
                enabled = cleanLine(title, Limits.TASK_TITLE).isNotEmpty(),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Sage),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("Add", style = MaterialTheme.typography.labelLarge) }
        }
    }
}
