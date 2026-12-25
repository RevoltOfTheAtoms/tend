package app.tend.ui.log

import app.tend.data.Observation
import app.tend.data.Profile
import app.tend.model.CATEGORIES
import app.tend.model.category
import app.tend.model.DementiaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class SummaryTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = System.currentTimeMillis()

    @Test
    fun countsOnlyLast30DaysMostFrequentFirst() {
        val notes = listOf(
            Observation(1, "repeat", "", now),
            Observation(2, "repeat", "", now - 2 * day),
            Observation(3, "sleep", "", now - 3 * day),
            Observation(4, "sleep", "", now - 40 * day),
        )
        val (recent, counts) = summarise(notes)
        assertEquals(3, recent.size)
        assertEquals(listOf("repeat" to 2, "sleep" to 1), counts.map { it.key to it.count })
    }

    @Test
    fun shareTextSkipsExamplesWithoutNotesAndUnknownDiagnosis() {
        val (recent, counts) = summarise(listOf(Observation(1, "sleep", "", now)))
        val text = shareText(Profile(name = "Mum"), recent, counts)
        assertTrue(text.startsWith("Notes about Mum"))
        assertFalse("Written notes" in text)
        assertFalse("Diagnosis" in text)
    }

    @Test
    fun shareTextIncludesNotesAndKnownDiagnosis() {
        val (recent, counts) = summarise(listOf(Observation(1, "seeing", "Saw a cat that wasn't there", now)))
        val text = shareText(Profile(name = "Dad", type = DementiaType.LEWY_BODY), recent, counts)
        assertTrue("Diagnosis noted by family: Lewy body" in text)
        assertTrue("Saw a cat that wasn't there" in text)
    }

    @Test
    fun aNoteDatedInTheFutureIsLeftOut() {
        val future = System.currentTimeMillis() + 400L * 24 * 60 * 60 * 1000
        assertTrue(summarise(listOf(Observation(1, "sleep", "", future))).first.isEmpty())
    }

    @Test
    fun oddStoredRowsNeverBreakTheSummary() {
        val notes = listOf(Long.MIN_VALUE, Long.MAX_VALUE, 0L, now).flatMap { at ->
            listOf("sleep", "unknown", "", "\u202E").map { Observation(at, it, "\uD800\u0000", at) }
        }
        val (recent, counts) = summarise(notes)
        assertEquals("counts must add up", recent.size, counts.sumOf { it.count })
        assertTrue(shareText(Profile(name = "\u202E"), recent, counts).isNotEmpty())
        listOf("", "unknown", "\u0000").forEach { assertTrue(category(it) in CATEGORIES) }
    }

    // Fixed dates, so the period boundary is tested exactly. Notes are made at local times, like the app does.
    private val today = LocalDate.of(2026, 3, 29) // the day UK clocks go forward, so one day is 23 hours long
    private fun at(date: LocalDate, hour: Int, minute: Int = 0) =
        date.atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** [n] written notes, newest first like the database gives them, several a day, all inside the period. */
    private fun notesFor(n: Int) = (0 until n).map { i ->
        Observation(i + 1L, if (i % 2 == 0) "sleep" else "repeat", "Note number ${i + 1}", at(today.minusDays(i % 30L), 20 - i / 30))
    }.sortedByDescending { it.at }

    private fun assertComplete(notes: List<Observation>) {
        val (recent, counts) = summarise(notes, today)
        assertEquals(notes, recent)
        assertEquals(notes.size, counts.sumOf { it.count })
        assertEquals("the screen lists every written note, in order", notes, written(recent))
        val text = shareText(Profile(name = "Mum"), recent, counts)
        val lines = text.lines().filter { it.startsWith("\u2022") && "Note number" in it }
        assertEquals("the shared text has one line per written note", notes.size, lines.size)
        notes.zip(lines).forEach { (o, line) -> assertTrue(line, line.endsWith(": ${o.note}") && o.time() in line) }
    }

    @Test fun keepsFewerThanEight() = assertComplete(notesFor(5))
    @Test fun keepsMoreThanEight() = assertComplete(notesFor(9))
    @Test fun keepsMoreThanFifteen() = assertComplete(notesFor(16))
    @Test fun keeps25() = assertComplete(notesFor(25))
    @Test fun keeps75() = assertComplete(notesFor(75))
    @Test fun keeps200() = assertComplete(notesFor(200))

    @Test
    fun notesOnTheSameDayStaySeparate() {
        val day = today.minusDays(3)
        val notes = listOf(
            Observation(3, "sleep", "Up at 3am", at(day, 3)),
            Observation(2, "sleep", "Up at 3am", at(day, 3)),
            Observation(1, "repeat", "Asked for Dad", at(day, 1)),
        )
        assertComplete(notes.map { it.copy(note = "Note number ${it.id}: ${it.note}") })
    }

    @Test
    fun periodIsTodayAndThe29DaysBefore() {
        val first = today.minusDays(29)
        val notes = listOf(
            Observation(1, "sleep", "today", at(today, 23, 59)),
            Observation(2, "sleep", "first day", at(first, 0, 0)),
            Observation(3, "sleep", "day before", at(first.minusDays(1), 23, 59)),
        )
        val (recent, _) = summarise(notes, today)
        assertEquals(listOf("today", "first day"), recent.map { it.note })
    }

    @Test
    fun blankNotesCountButAreNotListed() {
        val notes = listOf(
            Observation(1, "sleep", "Restless", at(today, 9)),
            Observation(2, "sleep", "  ", at(today, 8)),
            Observation(3, "repeat", "", at(today, 7)),
        )
        val (recent, counts) = summarise(notes, today)
        assertEquals(3, recent.size)
        assertEquals(listOf("sleep" to 2, "repeat" to 1), counts.map { it.key to it.count })
        assertEquals(listOf("Restless"), written(recent).map { it.note })
        val text = shareText(Profile(name = "Mum"), recent, counts)
        assertEquals(1, text.lines().count { it.startsWith("\u2022") && it.contains("Restless") })
        assertTrue("${category("sleep").label}: 2" in text)
    }
}
