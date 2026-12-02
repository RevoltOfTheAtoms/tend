package app.tend.fuzz

import app.tend.data.Observation
import app.tend.data.Profile
import app.tend.model.CATEGORIES
import app.tend.model.DementiaType
import app.tend.model.categoriesFor
import app.tend.model.category
import app.tend.ui.log.shareText
import app.tend.ui.log.summarise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Fuzzes what is read back from the database, which may hold old, odd or tampered rows. */
class SummaryFuzzTest {
    private val now = System.currentTimeMillis()

    private fun observation(r: Random) = Observation(
        id = r.nextLong(),
        category = if (r.nextInt(4) == 0) Fuzz.string(r, 40) else CATEGORIES.random(r).key,
        note = Fuzz.string(r),
        at = when (r.nextInt(5)) {
            0 -> r.nextLong(-8_000_000_000_000_000L, 8_000_000_000_000_000L) // far past and future
            1 -> 0L
            else -> now - r.nextLong(0, 60L * 24 * 60 * 60 * 1000)
        },
    )

    @Test
    fun summaryAndShareTextNeverCrashAndStayConsistent() =
        Fuzz.forAll("summary", { r -> List(r.nextInt(0, 60)) { observation(r) } to Profile(name = Fuzz.string(r, 24), type = DementiaType.entries.random(r)) }) { (notes, profile) ->
            val (recent, counts) = summarise(notes)
            assertEquals("counts must add up", recent.size, counts.sumOf { it.count })
            assertTrue("sorted by frequency", counts.zipWithNext().all { (a, b) -> a.count >= b.count })
            val text = shareText(profile, recent, counts)
            assertTrue(text.isNotEmpty())
        }

    @Test
    fun unknownCategoryKeysFallBackInsteadOfCrashing() =
        Fuzz.forAll("category", { Fuzz.string(it, 40) }) { key ->
            assertTrue(category(key) in CATEGORIES)
        }

    @Test
    fun everyTypeHasTheSharedFoundations() {
        val shared = CATEGORIES.filter { it.types.isEmpty() }
        DementiaType.entries.forEach { type -> assertTrue(categoriesFor(type).containsAll(shared)) }
    }
}
