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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import app.tend.data.RoutineTask
import app.tend.model.Limits
import app.tend.model.formatMinute
import app.tend.model.slotFor
import app.tend.model.cleanLine
import app.tend.model.limitInput
import app.tend.ui.ROUTINE_ICONS
import app.tend.ui.VSpace
import app.tend.ui.iconFor
import app.tend.ui.theme.Palette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskSheet(
    initial: RoutineTask?,
    onDismiss: () -> Unit,
    onSave: (title: String, icon: String, slot: Int, minute: Int?) -> Unit,
    onRemove: (() -> Unit)?,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var icon by remember { mutableStateOf(initial?.icon ?: ROUTINE_ICONS.keys.first()) }
    var slot by remember { mutableIntStateOf(initial?.slot ?: 0) }
    var minute by remember { mutableStateOf(initial?.minute) }
    var pickingTime by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        containerColor = Palette.Paper,
    ) {
        Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
            Text(if (initial == null) "Add to routine" else "Edit routine", style = MaterialTheme.typography.titleLarge)
            VSpace(20.dp)
            OutlinedTextField(
                value = title,
                onValueChange = { title = limitInput(it, Limits.TASK_TITLE) },
                label = { Text("What to do") },
                placeholder = { Text("Phone call with Sam") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Palette.Sage, unfocusedBorderColor = Palette.Outline),
                modifier = Modifier.fillMaxWidth(),
            )
            VSpace(20.dp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ROUTINE_ICONS.forEach { (key, name) ->
                    val selected = key == icon
                    Box(
                        Modifier.size(48.dp).clip(CircleShape)
                            .background(if (selected) Palette.SageSoft else Palette.Cream)
                            .border(1.5.dp, if (selected) Palette.Sage else Palette.Cream, CircleShape)
                            .selectable(selected, role = Role.RadioButton) { icon = key },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(iconFor(key), contentDescription = name, tint = if (selected) Palette.Sage else Palette.InkSoft, modifier = Modifier.size(20.dp))
                    }
                }
            }
            VSpace(20.dp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SLOTS.forEachIndexed { i, (label, _) ->
                    FilterChip(
                        selected = slot == i,
                        onClick = { slot = i; if (minute?.let(::slotFor) != i) minute = null },
                        label = { Text(label) },
                        shape = MaterialTheme.shapes.small,
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Palette.SageSoft, selectedLabelColor = Palette.Ink),
                        modifier = Modifier.heightIn(min = 40.dp),
                    )
                }
            }
            VSpace(16.dp)
            OutlinedButton(
                onClick = { pickingTime = true },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, Palette.Outline),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = Palette.InkSoft)
                Spacer(Modifier.width(8.dp))
                Text(minute?.let(::formatMinute) ?: "Add a time (optional)", color = Palette.Ink, modifier = Modifier.weight(1f))
                if (minute != null) {
                    IconButton(onClick = { minute = null }) { Icon(Icons.Outlined.Close, contentDescription = "Remove time", tint = Palette.Muted) }
                }
            }
            VSpace(24.dp)
            Button(
                onClick = { onSave(title, icon, slot, minute) },
                enabled = cleanLine(title, Limits.TASK_TITLE).isNotEmpty(),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Sage),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(if (initial == null) "Add" else "Save changes", style = MaterialTheme.typography.labelLarge) }
            if (onRemove != null) {
                VSpace(8.dp)
                TextButton(onClick = onRemove, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Remove from routine", color = Palette.Clay)
                }
            }
        }
    }

    if (pickingTime) {
        val start = minute ?: (8 * 60)
        val state = rememberTimePickerState(initialHour = start / 60, initialMinute = start % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            title = { Text("What time?") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    val m = state.hour * 60 + state.minute
                    minute = m
                    slot = slotFor(m)
                    pickingTime = false
                }) { Text("Done") }
            },
            dismissButton = { TextButton(onClick = { pickingTime = false }) { Text("Cancel") } },
            containerColor = Palette.Paper,
        )
    }
}
