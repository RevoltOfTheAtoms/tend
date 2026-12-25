package app.tend.ui.people

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.tend.ui.DeleteButton
import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import app.tend.data.Person
import app.tend.data.Profile
import app.tend.data.TendDao
import app.tend.data.isInside
import app.tend.data.sanitized
import kotlinx.coroutines.flow.map
import app.tend.model.Limits
import app.tend.model.cleanLine
import app.tend.model.cleanText
import app.tend.model.limitInput
import app.tend.model.takeCodePoints
import android.graphics.BitmapFactory
import app.tend.tend
import app.tend.ui.ScreenHeader
import app.tend.ui.TendCard
import app.tend.ui.VSpace
import app.tend.ui.theme.Palette
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class PeopleViewModel(private val dao: TendDao, private val photoDir: File, private val resolver: ContentResolver) : ViewModel() {
    val people = dao.people().map { rows -> rows.map { it.sanitized(photoDir) } }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(person: Person, newPhoto: Uri?) = viewModelScope.launch {
        val name = cleanLine(person.name, Limits.PERSON_NAME)
        if (name.isEmpty()) return@launch
        val imported = newPhoto?.let { withContext(Dispatchers.IO) { importPhoto(it) } }
        try {
            dao.upsert(
                person.copy(
                    name = name,
                    relation = cleanLine(person.relation, Limits.RELATION),
                    story = cleanText(person.story, Limits.STORY),
                    photoPath = imported ?: person.photoPath?.takeIf { isInside(it, photoDir) },
                ),
            )
        } catch (e: Exception) {
            if (imported != null) withContext(Dispatchers.IO) { deleteOwnPhoto(imported) } // the row still points at the old photo
            throw e
        }
        // Only once the row points at the new photo, so a failed save never loses the old one.
        if (imported != null) withContext(Dispatchers.IO) { deleteOwnPhoto(person.photoPath) }
    }

    fun delete(person: Person) = viewModelScope.launch {
        dao.delete(person)
        withContext(Dispatchers.IO) { deleteOwnPhoto(person.photoPath) }
    }

    /**
     * Copies a picked photo into app storage (picker URIs don't outlive the session).
     * Returns null, keeping the old photo, unless it is a real image under the size cap.
     */
    private fun importPhoto(uri: Uri): String? {
        if (resolver.getType(uri)?.startsWith("image/") != true) return null
        photoDir.mkdirs()
        val out = File(photoDir, "${UUID.randomUUID()}.img")
        val ok = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                out.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_PHOTO_BYTES) return@use false
                        output.write(buffer, 0, read)
                    }
                    true
                }
            } == true
        }.getOrDefault(false)
        val decodable = ok && BitmapFactory.Options().apply { inJustDecodeBounds = true }
            .also { BitmapFactory.decodeFile(out.path, it) }.outWidth > 0
        if (!decodable) out.delete()
        return out.absolutePath.takeIf { decodable }
    }

    private fun deleteOwnPhoto(path: String?) {
        if (path != null && isInside(path, photoDir)) File(path).delete() // never outside our own folder
    }

    private companion object {
        const val MAX_PHOTO_BYTES = 20L * 1024 * 1024
    }
}

private val TINTS = listOf(0xFFE3EEE8, 0xFFF8E6DC, 0xFFE6E9F4, 0xFFF4EED9, 0xFFEDE3F0).map { androidx.compose.ui.graphics.Color(it) }
// Tiles are pastel in both themes, so initials stay dark.
private val InitialInk = androidx.compose.ui.graphics.Color(0xB31F1B16)
private fun tintFor(name: String) = TINTS[(name.hashCode() and 0x7fffffff) % TINTS.size]

@Composable
fun PeopleScreen(profile: Profile) {
    val context = LocalContext.current
    val dao = context.tend.db.dao()
    val vm = viewModel { PeopleViewModel(dao, File(context.filesDir, "people"), context.contentResolver) }
    val people by vm.people.collectAsStateWithLifecycle()
    var viewing by remember { mutableStateOf<Person?>(null) }
    var editing by remember { mutableStateOf<Person?>(null) }

    viewing?.let { p ->
        val current = people.firstOrNull { it.id == p.id } ?: p
        BackHandler { viewing = null }
        PersonDetail(
            person = current,
            onBack = { viewing = null },
            onEdit = { editing = current },
            onDelete = { vm.delete(current); viewing = null },
        )
    } ?: LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(2) }) { ScreenHeader(eyebrow = "Look through together with ${profile.displayName}", title = "Their people", inset = 8.dp) }
        items(people, key = { it.id }) { p ->
            TendCard(onClick = { viewing = p }, padding = 12.dp) {
                Avatar(p, Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.medium))
                VSpace(12.dp)
                Text(p.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 4.dp))
                if (p.relation.isNotBlank()) {
                    Text(p.relation, style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }
        item {
            TendCard(color = Palette.SageSoft, onClick = { editing = Person(name = "", relation = "", story = "", photoPath = null) }, padding = 12.dp) {
                Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(Palette.Paper), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = Palette.Sage)
                    }
                }
                VSpace(12.dp)
                Text("Add someone", style = MaterialTheme.typography.titleMedium, color = Palette.Sage, modifier = Modifier.padding(horizontal = 4.dp))
                Text(" ", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    editing?.let { p -> PersonEditor(p, onDismiss = { editing = null }, onSave = { updated, photo -> vm.save(updated, photo); editing = null }) }
}

/** Their photo or first letter. Screen readers skip it, as the name is always written beside it. */
@Composable
private fun Avatar(p: Person, modifier: Modifier) {
    if (p.photoPath != null) {
        AsyncImage(model = File(p.photoPath), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier.background(tintFor(p.name)).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            Text(p.name.takeCodePoints(1).uppercase(), style = MaterialTheme.typography.headlineMedium, color = InitialInk)
        }
    }
}

@Composable
private fun PersonDetail(person: Person, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Remove ${person.name}?", style = MaterialTheme.typography.titleLarge) },
            text = { Text("Their photo and notes will be deleted from this phone.", style = MaterialTheme.typography.bodyLarge) },
            confirmButton = { DeleteButton("Remove") { confirming = false; onDelete() } },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("Keep", color = Palette.Ink) } },
            containerColor = Palette.Paper,
        )
    }
    Surface(color = Palette.Cream, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Box {
                Avatar(person, Modifier.fillMaxWidth().aspectRatio(1f))
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, start = 8.dp, end = 8.dp)) {
                    RoundIcon(onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back") }
                    Spacer(Modifier.weight(1f))
                    RoundIcon(onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
                    Spacer(Modifier.width(8.dp))
                    RoundIcon({ confirming = true }) { Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = Palette.Clay) }
                }
            }
            Column(Modifier.padding(24.dp)) {
                Text(person.name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                if (person.relation.isNotBlank()) Text(person.relation, style = MaterialTheme.typography.titleLarge, color = Palette.Sage)
                if (person.story.isNotBlank()) {
                    VSpace(24.dp)
                    TendCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Talk about", style = MaterialTheme.typography.labelMedium, color = Palette.InkSoft)
                        VSpace(8.dp)
                        Text(person.story, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundIcon(onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(Modifier.clip(CircleShape).background(Palette.Paper.copy(alpha = 0.92f))) {
        IconButton(onClick = onClick) { icon() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonEditor(initial: Person, onDismiss: () -> Unit, onSave: (Person, Uri?) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var relation by remember { mutableStateOf(initial.relation) }
    var story by remember { mutableStateOf(initial.story) }
    var photo by remember { mutableStateOf<Uri?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) photo = it }
    val fieldColors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Palette.Sage, unfocusedBorderColor = Palette.Outline)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)), containerColor = Palette.Paper) {
        Column(Modifier.imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(if (initial.id == 0L) "Add someone" else "Edit ${initial.name}", style = MaterialTheme.typography.titleLarge)
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                    .clickable(role = Role.Button) { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val shown = photo ?: initial.photoPath?.let { File(it) }
                Box(Modifier.size(88.dp).clip(CircleShape).background(Palette.Cream), contentAlignment = Alignment.Center) {
                    if (shown != null) AsyncImage(model = shown, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else Icon(Icons.Outlined.AddAPhoto, contentDescription = null, tint = Palette.InkSoft)
                }
                Spacer(Modifier.width(16.dp))
                Text(if (shown != null) "Change photo" else "Add a photo", style = MaterialTheme.typography.titleMedium, color = Palette.Sage)
            }
            OutlinedTextField(
                value = name, onValueChange = { name = limitInput(it, Limits.PERSON_NAME) }, label = { Text("Name") }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = relation, onValueChange = { relation = limitInput(it, Limits.RELATION) }, label = { Text("Who they are") },
                placeholder = { Text("Granddaughter, neighbour\u2026") }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = story, onValueChange = { story = limitInput(it, Limits.STORY, multiline = true) }, label = { Text("Things to talk about") },
                placeholder = { Text("Loves gardening. Visited Cornwall together in 1998\u2026") }, minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.medium, colors = fieldColors, modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSave(initial.copy(name = name, relation = relation, story = story), photo) },
                enabled = cleanLine(name, Limits.PERSON_NAME).isNotEmpty(),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = Palette.Sage),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text("Save") }
        }
    }
}
