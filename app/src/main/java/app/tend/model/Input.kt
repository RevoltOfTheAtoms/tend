package app.tend.model

/** Maximum lengths, in characters as people see them (code points). */
object Limits {
    const val LOVED_ONE_NAME = 24
    const val PERSON_NAME = 40
    const val RELATION = 40
    const val TASK_TITLE = 40
    const val NOTE = 500
    const val STORY = 600
    const val SLOTS = 3 // morning, afternoon, evening
    const val LOG_DAYS_BACK = 365
}

const val MINUTES_PER_DAY = 24 * 60

/** The routine slot a time of day falls in: morning before 12:00, afternoon before 17:00, then evening. */
fun slotFor(minute: Int): Int = when {
    minute < 12 * 60 -> 0
    minute < 17 * 60 -> 1
    else -> 2
}

fun formatMinute(minute: Int): String = "%02d:%02d".format(minute / 60, minute % 60)

/**
 * A note can be dated up to [Limits.LOG_DAYS_BACK] days back, never in the future. An edit that leaves
 * the time as it was ([kept]) keeps it, so changing an old note's words never moves it in the history.
 */
fun clampLogTime(at: Long, now: Long, kept: Long? = null): Long =
    if (at == kept) at else at.coerceIn(now - Limits.LOG_DAYS_BACK * 86_400_000L, now)

private const val ZERO_WIDTH_JOINER = '\u200D' // keeps emoji sequences like family emoji intact

/**
 * Invisible or control characters that could hide text, flip its direction or break layout:
 * ISO controls and Unicode format characters (bidi overrides, zero-width spaces, BOM).
 */
private fun isUnsafe(c: Char) =
    Character.isISOControl(c) || (Character.getType(c) == Character.FORMAT.toInt() && c != ZERO_WIDTH_JOINER)

/** Drops lone surrogate halves, which are not valid text and can corrupt storage or sharing. */
private fun String.withoutLoneSurrogates(): String {
    val out = StringBuilder(length)
    var i = 0
    while (i < length) {
        val c = this[i]
        when {
            c.isHighSurrogate() && i + 1 < length && this[i + 1].isLowSurrogate() -> { out.append(c).append(this[i + 1]); i += 2 }
            c.isSurrogate() -> i++
            else -> { out.append(c); i++ }
        }
    }
    return out.toString()
}

/** Truncates by code point so an emoji is never cut in half. */
fun String.takeCodePoints(max: Int): String =
    if (codePointCount(0, length) <= max) this else substring(0, offsetByCodePoints(0, max))

/**
 * For `onValueChange`: strips hidden characters (including pasted ones) and caps length while typing,
 * without trimming spaces the person is mid-way through. Single-line fields also turn line breaks into spaces.
 */
fun limitInput(raw: String, max: Int, multiline: Boolean = false): String =
    raw.withoutLoneSurrogates()
        .map { if (!multiline && (it == '\n' || it == '\r' || it == '\t')) ' ' else it }
        .filter { (multiline && it == '\n') || !isUnsafe(it) }
        .joinToString("")
        .takeCodePoints(max)

/** A single-line field (names, titles): no controls, one space between words, trimmed, capped. */
fun cleanLine(raw: String, max: Int): String =
    raw.withoutLoneSurrogates()
        .map { if (it == '\n' || it == '\r' || it == '\t') ' ' else it }
        .filterNot(::isUnsafe)
        .joinToString("")
        .replace(Regex(" {2,}"), " ")
        .trim()
        .takeCodePoints(max)
        .trimEnd()

/** A multi-line field (notes, stories): keeps line breaks, at most one blank line in a row, capped. */
fun cleanText(raw: String, max: Int): String =
    raw.withoutLoneSurrogates()
        .replace("\r\n", "\n").replace('\r', '\n').replace('\t', ' ')
        .filter { it == '\n' || !isUnsafe(it) }
        .lines()
        .joinToString("\n") { it.replace(Regex(" {2,}"), " ").trim() }
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
        .takeCodePoints(max)
        .trimEnd()

fun isKnownCategory(key: String) = CATEGORIES.any { it.key == key }
