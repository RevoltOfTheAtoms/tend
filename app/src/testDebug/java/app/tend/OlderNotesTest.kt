package app.tend

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.test.core.app.ApplicationProvider
import app.tend.data.Observation
import app.tend.ui.log.dayLabel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

/** The Log first shows the 14 most recent days with notes. Every older note must still be reachable. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OlderNotesTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun olderNotesCanBeShown() {
        val app = ApplicationProvider.getApplicationContext<TendApp>()
        runBlocking {
            loadDemoProfile(app)
            val dao = app.db.dao()
            dao.clearObservations()
            (0L until 20).forEach { daysAgo ->
                val at = LocalDate.now().minusDays(daysAgo).atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                dao.insert(Observation(category = "sleep", note = "Night $daysAgo", at = at))
            }
        }
        compose.waitUntil(10_000) { compose.onAllNodes(hasText("Log")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Log").performClick()
        val list = compose.onNode(hasScrollToNodeAction())
        list.performScrollToNode(hasText("Night 13"))
        assertEquals("only 14 days at first", 0, compose.onAllNodes(hasText("Night 14")).fetchSemanticsNodes().size)
        list.performScrollToNode(hasText("Show older notes"))
        compose.onNodeWithText("Show older notes").performClick()
        list.performScrollToNode(hasText("Night 19"))
        assertEquals("and no button once all are shown", 0, compose.onAllNodes(hasText("Show older notes")).fetchSemanticsNodes().size)
    }

    @Test fun anOlderYearIsNamed() {
        val lastYear = LocalDate.now().minusYears(1).withMonth(3).withDayOfMonth(2)
        assertEquals(true, dayLabel(lastYear).endsWith(lastYear.year.toString()))
        val thisYear = LocalDate.now().minusDays(3)
        if (thisYear.year == LocalDate.now().year) assertEquals(false, dayLabel(thisYear).endsWith(thisYear.year.toString()))
    }
}
