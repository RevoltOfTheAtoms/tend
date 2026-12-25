package app.tend.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Holds the palette to WCAG 2.1 AA: 4.5 to 1 for words, 3 to 1 for the edges of what people tap or type in. */
class ContrastTest {
    @Test fun light() = check(Light)
    @Test fun dark() = check(Dark)

    private fun check(c: TendColors) {
        val pages = listOf(c.cream, c.paper)
        listOf(c.ink, c.inkSoft, c.muted, c.sage, c.clay).forEach { words -> pages.forEach { atLeast(4.5f, words, it) } }
        listOf(c.ink, c.inkSoft, c.sage).forEach { words -> listOf(c.sageSoft, c.claySoft).forEach { atLeast(4.5f, words, it) } }
        atLeast(4.5f, c.paper, c.sage)
        (pages + c.claySoft).forEach { atLeast(3f, c.outline, it) }
    }

    private fun atLeast(wanted: Float, a: Color, b: Color) {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        val ratio = (light + 0.05f) / (dark + 0.05f)
        assertTrue("$a on $b is only $ratio to 1, not $wanted", ratio >= wanted)
    }
}
