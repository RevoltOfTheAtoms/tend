package app.tend.fuzz

import app.tend.model.MINUTES_PER_DAY
import app.tend.model.formatMinute
import app.tend.model.slotFor
import org.junit.Assert.assertEquals
import org.junit.Test

class RoutineTimeTest {
    @Test
    fun timesFallInTheRightSlot() {
        assertEquals(0, slotFor(0))
        assertEquals(0, slotFor(11 * 60 + 59))
        assertEquals(1, slotFor(12 * 60))
        assertEquals(1, slotFor(16 * 60 + 59))
        assertEquals(2, slotFor(17 * 60))
        assertEquals(2, slotFor(MINUTES_PER_DAY - 1))
    }

    @Test
    fun timesFormatAs24Hour() {
        assertEquals("00:00", formatMinute(0))
        assertEquals("08:05", formatMinute(8 * 60 + 5))
        assertEquals("23:59", formatMinute(MINUTES_PER_DAY - 1))
    }
}
