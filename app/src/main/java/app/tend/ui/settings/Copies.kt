package app.tend.ui.settings

import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.tend.data.Backup
import app.tend.data.BackupException
import app.tend.data.MIN_PASSWORD
import app.tend.data.isLocked
import app.tend.tend
import app.tend.ui.VSpace
import app.tend.ui.log.notes
import app.tend.ui.theme.Palette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * "Save a copy" and "Restore from a copy", for the Your data card. A copy is one file the family picks
 * a place for, locked with a password if they choose one (data/Lock.kt).
 */
@Composable
fun CopyRows(lastCopyAt: Long) {
    val context = LocalContext.current
    val app = context.tend
    val scope = rememberCoroutineScope()
    var choosingLock by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf<String?>(null) } // for the copy being saved; never saved to disk
    var wantsLock by rememberSaveable { mutableStateOf(false) } // survives the screen being rebuilt while picking
    fun say(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    /** Leaves no half-written file that could be mistaken for a good copy. Some places can't delete. */
    fun remove(uri: Uri) = runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }

    val restore = rememberRestore()
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val locked = password
        val lost = wantsLock && locked == null // the screen was rebuilt, so the password is gone
        password = null
        wantsLock = false
        if (uri == null) return@rememberLauncherForActivityResult
        if (lost) {
            remove(uri)
            say("Saving stopped, so the copy isn't left unlocked. Try again.")
            return@rememberLauncherForActivityResult
        }
        scope.finish {
            runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.use { app.saveCopy(it, locked) } }
                .onSuccess { app.profile.setLastCopyAt(System.currentTimeMillis()); say(if (locked != null) "Copy saved and locked with your password." else "Copy saved. Keep it somewhere private: it isn't locked.") }
                .onFailure { remove(uri); say("The copy couldn't be saved. Try another place.") }
        }
    }

    SettingsRow(
        icon = Icons.Outlined.SaveAlt,
        title = "Save a copy",
        subtitle = lastSaved(lastCopyAt),
        onClick = { choosingLock = true },
    )
    HorizontalDivider(color = Palette.Line, modifier = Modifier.padding(start = 56.dp))
    SettingsRow(
        icon = Icons.Outlined.Restore,
        title = "Restore from a copy",
        subtitle = "Replaces what's on this phone",
        onClick = restore,
    )

    if (choosingLock) {
        LockDialog(
            onDismiss = { choosingLock = false },
            onSave = { chosen ->
                choosingLock = false
                password = chosen
                wantsLock = chosen != null
                val day = LocalDate.now()
                save.launch(if (chosen != null) "Tend copy $day.age" else "Tend copy $day.zip")
            },
        )
    }
}

/** Runs [block] to its end even if the family leaves the screen, so a copy is never half saved or half restored. */
private fun CoroutineScope.finish(block: suspend () -> Unit) = launch { withContext(NonCancellable) { block() } }

/**
 * "Restore from a copy": pick the file, unlock it if it's locked, then agree to what it holds. Returns what
 * starts it. [firstRun] is setup on a new phone, where there is nothing to lose yet.
 */
@Composable
fun rememberRestore(firstRun: Boolean = false): () -> Unit {
    val context = LocalContext.current
    val app = context.tend
    val scope = rememberCoroutineScope()
    var unlocking by remember { mutableStateOf<Uri?>(null) } // a locked copy waiting for its password
    var restoring by remember { mutableStateOf<Backup?>(null) }
    fun say(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val locked = context.contentResolver.openInputStream(uri)!!.use(::isLocked)
                if (locked) { unlocking = uri; null } else context.contentResolver.openInputStream(uri)!!.use { app.readCopy(it) }
            }
                .onSuccess { if (it != null) restoring = it }
                .onFailure { say((it as? BackupException)?.message ?: "That file couldn't be opened.") }
        }
    }

    unlocking?.let { uri ->
        UnlockDialog(
            onDismiss = { unlocking = null },
            unlock = { typed ->
                runCatching { context.contentResolver.openInputStream(uri)!!.use { app.readCopy(it, typed) } }.fold(
                    onSuccess = { unlocking = null; restoring = it; null },
                    onFailure = { (it as? BackupException)?.message ?: "That file couldn't be opened." },
                )
            },
        )
    }

    restoring?.let { backup ->
        val cancel = { restoring = null; scope.launch { app.discard(backup) }; Unit }
        AlertDialog(
            onDismissRequest = cancel,
            title = { Text("Restore this copy?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "${copyDescription(backup)}. " + if (firstRun) "It brings back the notes, people, photos and settings saved in it."
                    else "It replaces all notes, people, photos and settings on this phone.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    restoring = null
                    scope.finish {
                        runCatching { app.restore(backup) }
                            .onSuccess { say("Copy restored.") }
                            .onFailure { app.discard(backup); say("The copy couldn't be restored. Nothing was changed.") }
                    }
                }) { Text("Restore", color = Palette.Sage) }
            },
            dismissButton = { TextButton(onClick = cancel) { Text(if (firstRun) "Cancel" else "Keep this phone's", color = Palette.Ink) } },
            containerColor = Palette.Paper,
        )
    }

    return { open.launch(arrayOf("application/octet-stream", "application/zip")) }
}

/** Asks whether to lock the copy. [onSave] gets the password, or null for a copy without one. */
@Composable
private fun LockDialog(onDismiss: () -> Unit, onSave: (String?) -> Unit) {
    val first = rememberTextFieldState()
    val again = rememberTextFieldState()
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(first.text, again.text) { error = null }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lock this copy?", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                Text(
                    "With a password, only someone who knows it can open the copy. If it's forgotten, nobody can open it, not even Tend.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                VSpace(16.dp)
                PasswordField(first, "Password")
                VSpace(8.dp)
                PasswordField(again, "Password again")
                error?.let { VSpace(8.dp); Text(it, color = Palette.Clay, style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = lockProblem(first.text.toString(), again.text.toString())
                if (error == null) onSave(first.text.toString())
            }) { Text("Save locked", color = Palette.Sage) }
        },
        dismissButton = { TextButton(onClick = { onSave(null) }) { Text("Save without", color = Palette.Ink) } },
        containerColor = Palette.Paper,
    )
}

/** Asks for a locked copy's password. [unlock] returns what went wrong, or null once it opened. */
@Composable
private fun UnlockDialog(onDismiss: () -> Unit, unlock: suspend (String) -> String?) {
    val scope = rememberCoroutineScope()
    val typed = rememberTextFieldState()
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(typed.text) { error = null }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Locked copy", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                Text("Enter the password it was saved with.", style = MaterialTheme.typography.bodyLarge)
                VSpace(16.dp)
                PasswordField(typed, "Password")
                error?.let { VSpace(8.dp); Text(it, color = Palette.Clay, style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (busy || typed.text.isEmpty()) return@TextButton
                busy = true
                scope.launch { error = unlock(typed.text.toString()); busy = false }
            }) { Text(if (busy) "Opening…" else "Open", color = Palette.Sage) }
        },
        dismissButton = { TextButton(onClick = { if (!busy) onDismiss() }) { Text("Cancel", color = Palette.Ink) } },
        containerColor = Palette.Paper,
    )
}

@Composable
private fun PasswordField(state: TextFieldState, label: String) = OutlinedSecureTextField(
    state = state,
    label = { Text(label) },
    inputTransformation = InputTransformation.maxLengthTrim(128),
    shape = MaterialTheme.shapes.medium,
    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Palette.Sage, unfocusedBorderColor = Palette.Line),
    modifier = Modifier.fillMaxWidth(),
)

/** What's wrong with a new password, or null when it can be used. */
fun lockProblem(first: String, again: String): String? = when {
    first.length < MIN_PASSWORD -> "Use at least $MIN_PASSWORD characters."
    first != again -> "The two passwords don't match."
    else -> null
}

private fun day(at: Long, zone: ZoneId): String = Instant.ofEpochMilli(at).atZone(zone).format(DateTimeFormatter.ofPattern("d MMMM yyyy"))

/**
 * What Settings says under Save a copy, with a gentle nudge once the last one is three months old. A date in the
 * future can't be right, so it counts as never saved.
 */
fun lastSaved(at: Long, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String {
    if (at !in 1..now) return "Everything in Tend, to a file you choose"
    val old = Instant.ofEpochMilli(at).atZone(zone).plusMonths(3) <= Instant.ofEpochMilli(now).atZone(zone)
    return "Last saved ${day(at, zone)}" + if (old) ". It may be time for a new one." else ""
}

/** "Saved 3 December 2026: 42 notes, 3 people", for the restore question. */
fun copyDescription(backup: Backup, zone: ZoneId = ZoneId.systemDefault()): String {
    val saved = backup.exportedAt.takeIf { it > 0 }
        ?.let { "Saved " + day(it, zone) } ?: "This copy"
    val people = if (backup.people.size == 1) "1 person" else "${backup.people.size} people"
    return "$saved: ${notes(backup.notes.size)}, $people"
}
