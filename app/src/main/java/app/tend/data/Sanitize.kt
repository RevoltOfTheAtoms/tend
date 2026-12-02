package app.tend.data

import app.tend.model.Limits
import app.tend.model.MINUTES_PER_DAY
import app.tend.model.cleanLine
import app.tend.model.cleanText
import app.tend.model.isKnownCategory
import java.io.File

// Rows read back from the database are input too: they may predate validation or have been edited outside the app.

fun RoutineTask.sanitized() = copy(
    title = cleanLine(title, Limits.TASK_TITLE).ifEmpty { "Untitled" },
    slot = slot.coerceIn(0, Limits.SLOTS - 1),
    minute = minute?.takeIf { it in 0 until MINUTES_PER_DAY },
)

/** Null for a category this version doesn't know, so it can't be miscounted as another one. */
fun Observation.sanitized(): Observation? =
    if (isKnownCategory(category)) copy(note = cleanText(note, Limits.NOTE)) else null

fun Person.sanitized(photoDir: File) = copy(
    name = cleanLine(name, Limits.PERSON_NAME).ifEmpty { "Someone" },
    relation = cleanLine(relation, Limits.RELATION),
    story = cleanText(story, Limits.STORY),
    photoPath = photoPath?.takeIf { isInside(it, photoDir) },
)

/** True only for a file directly inside [dir], after resolving `..` and symlinks. */
fun isInside(path: String, dir: File): Boolean =
    runCatching { File(path).canonicalFile.parentFile == dir.canonicalFile }.getOrDefault(false)
