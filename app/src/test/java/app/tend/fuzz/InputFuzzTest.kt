package app.tend.fuzz

import app.tend.model.Limits
import app.tend.model.cleanLine
import app.tend.model.cleanText
import app.tend.model.limitInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputFuzzTest {
    private val limits = listOf(Limits.LOVED_ONE_NAME, Limits.PERSON_NAME, Limits.TASK_TITLE, Limits.NOTE, Limits.STORY)

    private fun String.cpCount() = codePointCount(0, length)

    private fun assertWellFormed(s: String) {
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c.isHighSurrogate()) {
                assertTrue("lone high surrogate", i + 1 < s.length && s[i + 1].isLowSurrogate()); i += 2
            } else {
                assertFalse("lone low surrogate", c.isLowSurrogate()); i++
            }
        }
    }

    private fun assertNoHiddenCharacters(s: String, allowNewline: Boolean) {
        s.forEach { c ->
            if (allowNewline && c == '\n') return@forEach
            assertFalse("control character U+%04X".format(c.code), Character.isISOControl(c))
            assertFalse("format character U+%04X".format(c.code), Character.getType(c) == Character.FORMAT.toInt() && c != '\u200D')
        }
    }

    @Test
    fun cleanLineAlwaysProducesSafeSingleLineText() =
        Fuzz.forAll("cleanLine", { Fuzz.string(it) to limits.random(it) }) { (raw, max) ->
            val out = cleanLine(raw, max)
            assertTrue("over limit", out.cpCount() <= max)
            assertWellFormed(out)
            assertNoHiddenCharacters(out, allowNewline = false)
            assertEquals("not trimmed", out.trim(), out)
            assertFalse("double space", "  " in out)
            assertEquals("not idempotent", out, cleanLine(out, max))
        }

    @Test
    fun cleanTextAlwaysProducesSafeMultiLineText() =
        Fuzz.forAll("cleanText", { Fuzz.string(it) to limits.random(it) }) { (raw, max) ->
            val out = cleanText(raw, max)
            assertTrue("over limit", out.cpCount() <= max)
            assertWellFormed(out)
            assertNoHiddenCharacters(out, allowNewline = true)
            assertFalse("more than one blank line", "\n\n\n" in out)
            assertEquals("not trimmed", out.trim(), out)
            assertEquals("not idempotent", out, cleanText(out, max))
        }

    @Test
    fun limitInputCleansWhileTyping() =
        Fuzz.forAll("limitInput", { Triple(Fuzz.string(it), limits.random(it), it.nextBoolean()) }) { (raw, max, multiline) ->
            val out = limitInput(raw, max, multiline)
            assertTrue("over limit", out.cpCount() <= max)
            assertWellFormed(out)
            assertNoHiddenCharacters(out, allowNewline = multiline)
            assertEquals("not idempotent", out, limitInput(out, max, multiline))
        }

    @Test
    fun knownHostileInputsAreNeutralised() {
        assertEquals("bidi override must be stripped", "Mum", cleanLine("\u202DMum\u202C", 24))
        assertEquals("Sam", cleanLine("  S\u200Ba\u0000m \n", 40))
        assertEquals("a\n\nb", cleanText("a\r\n\r\n\r\n\r\nb", 500))
        assertEquals("", cleanLine("\uFEFF\u200B\t \n", 40))
        val family = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67"
        assertEquals("emoji sequence must survive", family, cleanLine(family, 40))
        assertEquals("\uD83D\uDE00", limitInput("\uD83D\uDE00\uD83D\uDE00", 1))
    }
}
