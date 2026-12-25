package app.tend.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.tend.data.Profile
import app.tend.model.DementiaType
import app.tend.model.Limits
import app.tend.model.limitInput
import app.tend.ui.VSpace
import app.tend.ui.settings.rememberRestore
import app.tend.ui.theme.Palette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(initial: Profile, isEditing: Boolean, onDone: (String, DementiaType) -> Unit, onAbout: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var type by rememberSaveable { mutableStateOf(initial.type) }
    val focus = LocalFocusManager.current

    Surface(color = Palette.Cream, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        ) {
            VSpace(24.dp)
            Text("Tend", style = MaterialTheme.typography.titleLarge, color = Palette.Sage)
            VSpace(16.dp)
            Text(
                if (isEditing) "About them" else "Who are you looking after?",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
            VSpace(8.dp)
            Text(
                "A calm place for the family to keep routines, notes and support in one spot.",
                style = MaterialTheme.typography.bodyLarge,
                color = Palette.InkSoft,
            )
            TextButton(onClick = onAbout, contentPadding = PaddingValues(horizontal = 0.dp)) {
                Text("How Tend works", style = MaterialTheme.typography.labelLarge, color = Palette.Sage)
            }

            VSpace(32.dp)
            Text("What do you call them?", style = MaterialTheme.typography.titleMedium)
            VSpace(12.dp)
            OutlinedTextField(
                value = name,
                onValueChange = { name = limitInput(it, Limits.LOVED_ONE_NAME) },
                placeholder = { Text("Mum, Dad, Nan\u2026") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Palette.Paper,
                    unfocusedContainerColor = Palette.Paper,
                    focusedBorderColor = Palette.Sage,
                    unfocusedBorderColor = Palette.Outline,
                ),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "What do you call them?" },
            )

            VSpace(32.dp)
            Text("Type of dementia", style = MaterialTheme.typography.titleMedium)
            VSpace(4.dp)
            Text(
                "Changes the guidance and what you can log. You can change it any time.",
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.InkSoft,
            )
            VSpace(16.dp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DementiaType.entries.forEach { t ->
                    FilterChip(
                        selected = t == type,
                        onClick = { type = t },
                        label = { Text(t.label, style = MaterialTheme.typography.bodyLarge) },
                        shape = MaterialTheme.shapes.medium,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Palette.Paper,
                            selectedContainerColor = Palette.Sage,
                            selectedLabelColor = Palette.Paper,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true, selected = t == type,
                            borderColor = Palette.Outline, selectedBorderColor = Palette.Sage,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            VSpace(32.dp)
            Button(
                onClick = { onDone(name, type) },
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Sage),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(if (isEditing) "Save" else "Begin", style = MaterialTheme.typography.labelLarge) }
            if (!isEditing) {
                VSpace(8.dp)
                TextButton(onClick = rememberRestore(firstRun = true), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Restore from a copy", style = MaterialTheme.typography.labelLarge, color = Palette.Sage)
                }
            }
            VSpace(32.dp)
        }
    }
}
