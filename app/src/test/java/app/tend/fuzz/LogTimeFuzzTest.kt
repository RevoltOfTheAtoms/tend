package app.tend.fuzz

import app.tend.model.Limits
import app.tend.model.clampLogTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogTimeFuzzTest {
    private val day = 86_400_000L
    private val now = 1_800_000_000_000L

    @Test
    fun loggedTimesStayBetweenAYearAgoAndNow() =
        Fuzz.forAll("clampLogTime", { it.nextLong() }) { at ->
            val out = clampLogTime(at, now)
            assertTrue(out <= now)
            assertTrue(out >= now - Limits.LOG_DAYS_BACK * day)
        }

    @Test
    fun recentPastTimesAreKept() {
        assertEquals(now - 3 * day, clampLogTime(now - 3 * day, now))
        assertEquals(now, clampLogTime(now + day, now))
        assertEquals(now - Limits.LOG_DAYS_BACK * day, clampLogTime(0, now))
    }
}
