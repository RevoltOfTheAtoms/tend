import app.tend.model.cleanLine
import app.tend.model.cleanText
import app.tend.model.limitInput
import com.code_intelligence.jazzer.api.FuzzedDataProvider

/** Everything a family types goes through these; the result must stay safe text within its limit. */
object CleanInputFuzzer {
    @JvmStatic
    fun fuzzerTestOneInput(data: FuzzedDataProvider) {
        val max = data.consumeInt(1, 4000)
        val multiline = data.consumeBoolean()
        val raw = data.consumeRemainingAsString()

        val typed = limitInput(raw, max, multiline)
        checkSafe(typed, max, multiline)
        check(typed == limitInput(typed, max, multiline)) { "limitInput not idempotent" }

        val saved = if (multiline) cleanText(raw, max) else cleanLine(raw, max)
        checkSafe(saved, max, multiline)
        check(saved == saved.trim()) { "not trimmed" }
        check(saved == if (multiline) cleanText(saved, max) else cleanLine(saved, max)) { "not idempotent" }
        if (multiline) check("\n\n\n" !in saved) { "more than one blank line" } else check("  " !in saved) { "double space" }
    }

    private fun checkSafe(s: String, max: Int, multiline: Boolean) {
        check(s.codePointCount(0, s.length) <= max) { "over limit" }
        s.forEachIndexed { i, c ->
            if (c.isHighSurrogate()) check(i + 1 < s.length && s[i + 1].isLowSurrogate()) { "lone high surrogate" }
            if (c.isLowSurrogate()) check(i > 0 && s[i - 1].isHighSurrogate()) { "lone low surrogate" }
            if (multiline && c == '\n') return@forEachIndexed
            check(!Character.isISOControl(c)) { "control character" }
            check(Character.getType(c) != Character.FORMAT.toInt() || c == '\u200D') { "hidden format character" }
        }
    }
}
