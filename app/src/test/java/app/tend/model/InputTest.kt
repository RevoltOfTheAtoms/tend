package app.tend.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** Known hostile cases. Random input is fuzzed by Jazzer in .clusterfuzzlite. */
class InputTest {
    @Test
    fun knownHostileInputsAreNeutralised() {
        assertEquals("bidi override must be stripped", "Mum", cleanLine("\u202DMum\u202C", 24))
        assertEquals("Sam", cleanLine("  S\u200Ba\u0000m \n", 40))
        assertEquals("a\n\nb", cleanText("a\r\n\r\n\r\n\r\nb", 500))
        assertEquals("", cleanLine("\uFEFF\u200B\t \n", 40))
        val family = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67"
        assertEquals("emoji sequence must survive", family, cleanLine(family, 40))
        assertEquals("\uD83D\uDE00", limitInput("\uD83D\uDE00\uD83D\uDE00", 1))
        assertEquals("lone surrogate must go", "ab", cleanLine("a\uD800b", 40))
    }

    @Test
    fun loggedTimesStayBetweenAYearAgoAndNow() {
        val day = 86_400_000L
        val now = 1_800_000_000_000L
        val yearAgo = now - Limits.LOG_DAYS_BACK * day
        assertEquals(now - 3 * day, clampLogTime(now - 3 * day, now))
        assertEquals(now, clampLogTime(now + day, now))
        assertEquals(now, clampLogTime(Long.MAX_VALUE, now))
        assertEquals(yearAgo, clampLogTime(0, now))
        assertEquals(yearAgo, clampLogTime(Long.MIN_VALUE, now))
    }

    @Test
    fun editingAnOldNoteKeepsItsTime() {
        val day = 86_400_000L
        val now = 1_800_000_000_000L
        val twoYearsAgo = now - 730 * day
        assertEquals("unchanged time is kept", twoYearsAgo, clampLogTime(twoYearsAgo, now, kept = twoYearsAgo))
        assertEquals("a newly picked time is still limited", now - Limits.LOG_DAYS_BACK * day, clampLogTime(twoYearsAgo - day, now, kept = twoYearsAgo))
        assertEquals("a new note is never in the future", now, clampLogTime(now + day, now, kept = null))
    }
}
