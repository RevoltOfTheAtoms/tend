package app.tend.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.tend.data.Backup
import app.tend.data.BackupException
import app.tend.tend
import app.tend.ui.log.notes
import app.tend.ui.theme.Palette
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** "Save a copy" and "Restore from a copy", for the Your data card. The copy is a zip file the family picks a place for. */
@Composable
fun CopyRows() {
    val context = LocalContext.current
    val app = context.tend
    val scope = rememberCoroutineScope()
    var restoring by remember { mutableStateOf<Backup?>(null) }
    fun say(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.use { app.saveCopy(it) } }
                .onSuccess { say("Copy saved. Keep it somewhere private: it isn't locked.") }
                .onFailure { say("The copy couldn't be saved. Try another place.") }
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching { context.contentResolver.openInputStream(uri)!!.use { app.readCopy(it) } }
                .onSuccess { restoring = it }
                .onFailure { say((it as? BackupException)?.message ?: "That file couldn't be opened.") }
        }
    }

    SettingsRow(
        icon = Icons.Outlined.SaveAlt,
        title = "Save a copy",
        subtitle = "Everything in Tend, to a file you choose",
        onClick = { save.launch("Tend copy ${LocalDate.now()}.zip") },
    )
    HorizontalDivider(color = Palette.Line, modifier = Modifier.padding(start = 56.dp))
    SettingsRow(
        icon = Icons.Outlined.Restore,
        title = "Restore from a copy",
        subtitle = "Replaces what's on this phone",
        onClick = { open.launch(arrayOf("application/zip", "application/octet-stream")) },
    )

    restoring?.let { backup ->
        val cancel = { restoring = null; scope.launch { app.discard(backup) }; Unit }
        AlertDialog(
            onDismissRequest = cancel,
            title = { Text("Restore this copy?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "${copyDescription(backup)}. It replaces all notes, people, photos and settings on this phone.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    restoring = null
                    scope.launch {
                        runCatching { app.restore(backup) }
                            .onSuccess { say("Copy restored.") }
                            .onFailure { app.discard(backup); say("The copy couldn't be restored. Nothing was changed.") }
                    }
                }) { Text("Restore", color = Palette.Sage) }
            },
            dismissButton = { TextButton(onClick = cancel) { Text("Keep this phone's", color = Palette.Ink) } },
            containerColor = Palette.Paper,
        )
    }
}

/** "Saved 3 December 2026: 42 notes, 3 people", for the restore question. */
fun copyDescription(backup: Backup, zone: ZoneId = ZoneId.systemDefault()): String {
    val saved = backup.exportedAt.takeIf { it > 0 }
        ?.let { "Saved " + Instant.ofEpochMilli(it).atZone(zone).format(DateTimeFormatter.ofPattern("d MMMM yyyy")) } ?: "This copy"
    val people = if (backup.people.size == 1) "1 person" else "${backup.people.size} people"
    return "$saved: ${notes(backup.notes.size)}, $people"
}
