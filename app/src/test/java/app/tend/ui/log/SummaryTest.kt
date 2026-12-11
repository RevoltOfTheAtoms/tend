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
        assertFalse("Examples" in text)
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
    fun oddStoredRowsNeverBreakTheSummary() {
        val notes = listOf(Long.MIN_VALUE, Long.MAX_VALUE, 0L, now).flatMap { at ->
            listOf("sleep", "unknown", "", "\u202E").map { Observation(at, it, "\uD800\u0000", at) }
        }
        val (recent, counts) = summarise(notes)
        assertEquals("counts must add up", recent.size, counts.sumOf { it.count })
        assertTrue(shareText(Profile(name = "\u202E"), recent, counts).isNotEmpty())
        listOf("", "unknown", "\u0000").forEach { assertTrue(category(it) in CATEGORIES) }
    }
}
