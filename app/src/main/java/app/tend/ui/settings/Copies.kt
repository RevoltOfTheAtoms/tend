package app.tend.ui.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.tend.data.Backup
import app.tend.data.BackupException
import app.tend.data.MIN_PASSWORD
import app.tend.data.isLocked
import app.tend.TendApp
import app.tend.tend
import app.tend.ui.DeleteButton
import app.tend.ui.ErrorText
import app.tend.ui.VSpace
import app.tend.ui.log.notes
import app.tend.ui.theme.Palette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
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

    val restore = rememberRestore()
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val locked = password
        val lost = wantsLock && locked == null // the screen was rebuilt, so the password is gone
        password = null
        wantsLock = false
        if (uri == null) return@rememberLauncherForActivityResult
        if (lost) {
            scope.finish { app.removeIfEmpty(uri) }
            say("Saving stopped, so the copy isn't left unlocked. Try again.")
            return@rememberLauncherForActivityResult
        }
        scope.finish {
            runCatching { app.saveCopyTo(uri, locked) }
                .onSuccess { app.profile.setLastCopyAt(System.currentTimeMillis()); say(if (locked != null) "Copy saved and locked with your password." else "Copy saved. Keep it somewhere private: it isn't locked.") }
                .onFailure { say("The copy couldn't be saved. Try another place.") }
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
                // Only a name, so families can tell them apart: restoring goes by what is inside.
                save.launch(if (chosen != null) "Tend copy $day.tendlocked" else "Tend copy $day.tend")
            },
        )
    }
}

/** Runs [block] to its end even if the family leaves the screen, so a copy is never half saved or half restored. */
private fun CoroutineScope.finish(block: suspend () -> Unit) = launch { withContext(NonCancellable) { block() } }

/**
 * The copy being restored, one at a time. Kept here, not on the screen, so turning the phone doesn't lose it. [saved]
 * remembers a locked copy even if Android closes Tend while the family looks up its password.
 */
class RestoreViewModel(private val app: TendApp, private val saved: SavedStateHandle) : ViewModel() {
    /** A locked copy waiting for its password. */
    var locked by mutableStateOf(saved.get<Uri>(LOCKED)); private set
    /** An unlocked copy tapped in another app, waiting for the family to say open it. Nothing in it is read before. */
    var tapped by mutableStateOf(saved.get<Uri>(TAPPED)); private set
    var opening by mutableStateOf(false); private set
    var problem by mutableStateOf<String?>(null)
    /** Read and checked, waiting for a yes. */
    var ready by mutableStateOf<Backup?>(null); private set
    /** Goes up with each restore. */
    var restored by mutableIntStateOf(0); private set
    private var reading: Job? = null

    /** Opens a file the family picked in Tend, locked or not. */
    fun open(uri: Uri) = start {
        try {
            if (startsLocked(uri)) askPassword(uri) else read(uri, null)
        } catch (e: Throwable) {
            say(whyNot(e))
        }
    }

    /**
     * Opens a file tapped in another app. Any app can send one, so nothing is unpacked before the family says so: a
     * locked copy waits for its password, an unlocked one for a yes to [openTappedCopy], and anything else is refused.
     */
    fun openTapped(uri: Uri) = start {
        try {
            when {
                startsLocked(uri) -> askPassword(uri)
                startsZip(uri) -> askToOpen(uri)
                else -> say("That file isn't a Tend copy.")
            }
        } catch (e: Throwable) {
            say(whyNot(e))
        }
    }

    fun openTappedCopy() {
        val uri = tapped ?: return
        start {
            try {
                read(uri, null)
            } catch (e: Throwable) {
                say(whyNot(e))
            }
        }
    }

    fun unlock(password: String) {
        val uri = locked ?: return
        reading = viewModelScope.launch {
            opening = true
            try {
                read(uri, password)
            } catch (e: Throwable) { // opening a locked copy takes 64 MB, which a small phone may not have
                problem = whyNot(e)
            }
            opening = false
        }
    }

    /** Opening another copy drops the one before, so a slow file can't take over a question about a newer one. */
    private fun start(block: suspend () -> Unit) {
        cancel()
        reading = viewModelScope.launch { block() }
    }

    private suspend fun startsLocked(uri: Uri) = withContext(Dispatchers.IO) { app.contentResolver.openInputStream(uri)!!.use(::isLocked) }

    /** An unlocked copy is a zip, which starts "PK", 3, 4. Only these bytes are read. */
    private suspend fun startsZip(uri: Uri) = withContext(Dispatchers.IO) {
        app.contentResolver.openInputStream(uri)!!.use { s -> List(4) { s.read() } == listOf(0x50, 0x4B, 3, 4) }
    }

    private fun askToOpen(uri: Uri?) {
        tapped = uri
        saved[TAPPED] = uri
    }

    private fun askPassword(uri: Uri?) {
        problem = null
        locked = uri
        saved[LOCKED] = uri
    }

    private suspend fun read(uri: Uri, password: String?) {
        // Runs to its end even when cancelled, so that its photos are always handed over and can be removed.
        val copy = withContext(NonCancellable) {
            withContext(Dispatchers.IO) { app.contentResolver.openInputStream(uri)!!.use { app.readCopy(it, password) } }
        }
        if (!currentCoroutineContext().isActive) app.discard(copy)
        currentCoroutineContext().ensureActive()
        ready = copy
        askPassword(null)
    }

    private fun whyNot(e: Throwable): String {
        if (e is CancellationException) throw e
        return (e as? BackupException)?.message ?: "That file couldn't be opened."
    }

    fun cancel() {
        reading?.cancel()
        opening = false
        askPassword(null)
        askToOpen(null)
        ready?.let(app::discard)
        ready = null
    }

    fun restore() {
        val copy = ready ?: return
        ready = null
        viewModelScope.finish {
            runCatching { app.restore(copy) }
                .onSuccess { restored++; say("Copy restored.") }
                .onFailure { app.discard(copy); say("The copy couldn't be restored. Nothing was changed.") }
        }
    }

    override fun onCleared() { ready?.let(app::discard) }

    private fun say(text: String) = Toast.makeText(app, text, Toast.LENGTH_LONG).show()

    private companion object { const val LOCKED = "locked"; const val TAPPED = "tapped" }
}

/** Makes the one [RestoreViewModel] that MainActivity and the screens share. */
fun restoreFactory(app: TendApp) = viewModelFactory { initializer { RestoreViewModel(app, createSavedStateHandle()) } }

@Composable
private fun restoreViewModel(): RestoreViewModel = viewModel(factory = restoreFactory(LocalContext.current.tend))

/** "Restore from a copy": returns what starts picking the file. [RestoreDialogs] asks the rest. */
@Composable
fun rememberRestore(): () -> Unit {
    val vm = restoreViewModel()
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.open(uri) }
    // Any type: phones and cloud drives disagree about what a copy is, and Tend checks the file itself.
    return { open.launch(arrayOf("*/*")) }
}

/**
 * Unlocks the opened copy if it's locked, or asks before opening a tapped one that isn't, then asks before using it.
 * Drawn over whatever screen is showing, because
 * a copy can also be opened from a file app. [firstRun] is a new phone, where there is nothing to lose yet.
 */
@Composable
fun RestoreDialogs(firstRun: Boolean) {
    val vm = restoreViewModel()
    if (vm.locked != null) UnlockDialog(vm)
    if (vm.tapped != null) {
        AlertDialog(
            onDismissRequest = vm::cancel,
            title = { Text("Open this copy?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "It isn't locked with a password. Only open a copy you saved yourself or got from someone you trust. Tend asks again before it changes anything.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = { DeleteButton("Open", color = Palette.Sage, onClick = vm::openTappedCopy) },
            dismissButton = { TextButton(onClick = vm::cancel) { Text("Cancel", color = Palette.Ink) } },
            containerColor = Palette.Paper,
        )
    }

    vm.ready?.let { backup ->
        AlertDialog(
            onDismissRequest = vm::cancel,
            title = { Text("Restore this copy?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "${copyDescription(backup)}. " + if (firstRun) "It brings back the notes, people, photos and settings saved in it."
                    else "It replaces all notes, people, photos and settings on this phone.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = { DeleteButton("Restore", color = Palette.Sage, onClick = vm::restore) },
            dismissButton = { TextButton(onClick = vm::cancel) { Text(if (firstRun) "Cancel" else "Keep this phone's", color = Palette.Ink) } },
            containerColor = Palette.Paper,
        )
    }
}

/** Asks whether to lock the copy. [onSave] gets the password, or null for a copy without one. */
@Composable
private fun LockDialog(onDismiss: () -> Unit, onSave: (String?) -> Unit) {
    val first = rememberTextFieldState()
    val again = rememberTextFieldState()
    var shown by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(first.text, again.text) { error = null }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lock this copy?", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Unlocked, anyone who gets the file can see everything in it. Locked, nobody can open it without the password, not even Tend.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                VSpace(16.dp)
                PasswordField(first, "Password", shown) { shown = !shown }
                VSpace(8.dp)
                PasswordField(again, "Password again", shown) { shown = !shown }
                error?.let { VSpace(8.dp); ErrorText(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = lockProblem(first.text.toString(), again.text.toString())
                if (error == null) onSave(first.text.toString())
            }) { Text("Save locked", color = Palette.Sage) }
        },
        dismissButton = { TextButton(onClick = { onSave(null) }) { Text("Save unlocked", color = Palette.Ink) } },
        containerColor = Palette.Paper,
    )
}

/** Asks for a locked copy's password. [unlock] returns what went wrong, or null once it opened. */
@Composable
private fun UnlockDialog(vm: RestoreViewModel) {
    val typed = rememberTextFieldState()
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(typed.text) { vm.problem = null }
    AlertDialog(
        onDismissRequest = { if (!vm.opening) vm.cancel() },
        title = { Text("Locked copy", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Enter the password it was saved with.", style = MaterialTheme.typography.bodyLarge)
                VSpace(16.dp)
                PasswordField(typed, "Password", shown) { shown = !shown }
                vm.problem?.let { VSpace(8.dp); ErrorText(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (!vm.opening && typed.text.isNotEmpty()) vm.unlock(typed.text.toString())
            }) { Text(if (vm.opening) "Opening…" else "Open", color = Palette.Sage) }
        },
        dismissButton = { TextButton(onClick = { if (!vm.opening) vm.cancel() }) { Text("Cancel", color = Palette.Ink) } },
        containerColor = Palette.Paper,
    )
}

/** A password box with an eye that shows what was typed, so a typo is easy to spot. It starts hidden. */
@Composable
private fun PasswordField(state: TextFieldState, label: String, shown: Boolean, onShow: () -> Unit) = OutlinedSecureTextField(
    state = state,
    label = { Text(label) },
    trailingIcon = {
        IconButton(onClick = onShow) {
            Icon(
                if (shown) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = if (shown) "Hide password" else "Show password",
                tint = Palette.Muted,
            )
        }
    },
    textObfuscationMode = if (shown) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
    inputTransformation = InputTransformation.maxLengthTrim(128),
    shape = MaterialTheme.shapes.medium,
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
    val missing = when (backup.missingPhotos) {
        0 -> ""
        1 -> ". 1 photo is missing or damaged in it"
        else -> ". ${backup.missingPhotos} photos are missing or damaged in it"
    }
    return "$saved: ${notes(backup.notes.size)}, $people$missing"
}
