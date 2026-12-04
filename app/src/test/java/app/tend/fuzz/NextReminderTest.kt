package app.tend.fuzz

import app.tend.reminders.checkInText
import app.tend.reminders.datesDue
import app.tend.reminders.nextReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

class NextReminderTest {
    private val london = ZoneId.of("Europe/London")
    private fun at(day: Int, h: Int, m: Int, month: Int = 6) = ZonedDateTime.of(2026, month, day, h, m, 0, 0, london)

    @Test fun picksTheNextTimeToday() = assertEquals(at(2, 13, 0), nextReminder(listOf(8 * 60, 13 * 60), at(2, 9, 0)))

    @Test fun rollsToTomorrowOnceTodaysHavePassed() = assertEquals(at(3, 8, 0), nextReminder(listOf(8 * 60, 13 * 60), at(2, 20, 0)))

    @Test fun aReminderDueNowIsNotRepeated() = assertEquals(at(3, 8, 0), nextReminder(listOf(8 * 60), at(2, 8, 0)))

    @Test fun noTimesMeansNoAlarm() = assertNull(nextReminder(emptyList(), at(2, 8, 0)))

    @Test fun ignoresOutOfRangeMinutes() = assertNull(nextReminder(listOf(-1, 24 * 60, Int.MAX_VALUE), at(2, 8, 0)))

    // 29 March 2026: London clocks jump from 01:00 to 02:00.
    @Test fun survivesTheClocksGoingForward() = assertEquals(at(29, 8, 0, month = 3), nextReminder(listOf(8 * 60), at(28, 22, 0, month = 3)))

    @Test fun fuzzAlwaysWithinADayAndAfterNow() {
        val r = Random(7)
        repeat(20_000) {
            val now = at(1 + r.nextInt(28), r.nextInt(24), r.nextInt(60), month = 1 + r.nextInt(12))
            val next = nextReminder(List(r.nextInt(1, 6)) { r.nextInt(-100, 24 * 60 + 100) }, now) ?: return@repeat
            assertTrue(next.isAfter(now))
            assertTrue(!next.isAfter(now.plusDays(1).plusHours(1)))
        }
    }

    // An alarm for 20:41 that Android delivers at 20:50 must still cover an item at 20:45.
    @Test fun aLateAlarmCoversItemsDueSince() {
        assertEquals(listOf(at(2, 0, 0).toLocalDate()), datesDue(20 * 60 + 45, at(2, 20, 41), at(2, 20, 50)))
        assertEquals(emptyList<Any>(), datesDue(20 * 60 + 51, at(2, 20, 41), at(2, 20, 50)))
        assertEquals(emptyList<Any>(), datesDue(20 * 60 + 40, at(2, 20, 41), at(2, 20, 50)))
    }

    @Test fun aLateAlarmAcrossMidnightUsesEachItemsOwnDay() {
        assertEquals(listOf(at(3, 0, 0).toLocalDate()), datesDue(2, at(2, 23, 58), at(3, 0, 5)))
        assertEquals(listOf(at(2, 0, 0).toLocalDate()), datesDue(23 * 60 + 59, at(2, 23, 58), at(3, 0, 5)))
    }

    @Test fun neverReplaysMoreThanADay() = assertEquals(listOf(at(5, 0, 0).toLocalDate()), datesDue(9 * 60, at(1, 8, 0), at(5, 10, 0)))

    @Test fun theDueMinuteItselfCounts() = assertEquals(1, datesDue(8 * 60, at(2, 8, 0), at(2, 8, 0)).size)

    @Test fun checkInSaysWhatIsLeft() {
        assertNull(checkInText(0, loggedToday = true))
        assertEquals("1 routine item left", checkInText(1, loggedToday = true))
        assertEquals("Nothing logged today", checkInText(0, loggedToday = false))
        assertEquals("3 routine items left \u00B7 Nothing logged today", checkInText(3, loggedToday = false))
    }
}
