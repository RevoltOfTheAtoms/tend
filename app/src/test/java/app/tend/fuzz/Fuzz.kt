package app.tend.fuzz

import kotlin.random.Random

/**
 * Seeded random-input fuzzing that runs inside every unit-test build.
 * Defaults keep builds quick; go deeper with `-PfuzzIterations=200000 -PfuzzSeed=123`.
 * shortcut: generation is random, not coverage-guided; switch to Jazzer if a deeper search is ever needed.
 */
object Fuzz {
    val iterations: Int = System.getProperty("fuzz.iterations")?.toIntOrNull() ?: 3_000
    val seed: Long = System.getProperty("fuzz.seed")?.toLongOrNull() ?: 20261202L

    /** Runs [check] on generated inputs; a failure names the seed and iteration so it can be replayed. */
    fun <T> forAll(name: String, generate: (Random) -> T, check: (T) -> Unit) {
        val random = Random(seed)
        repeat(iterations) { i ->
            val input = generate(random)
            try {
                check(input)
            } catch (t: Throwable) {
                throw AssertionError("$name failed on iteration $i (seed $seed) for input: ${describe(input)}", t)
            }
        }
    }

    private fun describe(value: Any?): String = when (value) {
        is String -> value.map { if (it.code in 32..126) "$it" else "\\u%04x".format(it.code) }.joinToString("", "\"", "\"")
        else -> value.toString()
    }

    // Characters chosen to break naive text handling.
    private val hostile = listOf(
        "\u0000", "\u0007", "\u001B", "\u007F", "\u0085", "\n", "\r", "\r\n", "\t", "\u000B", "\u000C",
        "\u200B", "\u200C", "\u200D", "\u200E", "\u200F", "\u202A", "\u202B", "\u202C", "\u202D", "\u202E",
        "\u2066", "\u2067", "\u2068", "\u2069", "\uFEFF", "\u00AD", "\u2028", "\u2029", "\u3000", "\u00A0",
        "\uD83D", "\uDE00", "\uDE00\uD83D", "\uD83D\uDE00", "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67",
        "\u0301", "e\u0301", "\uFFFD", "\uFFFF", "\uD800", "\uDBFF\uDFFF",
        "'; DROP TABLE Person; --", "%s%n%x", "<script>", "../../etc/passwd", "\\", "\"", "'", "`",
        "\uFDFA", "\uD809\uDC2B", "\uA66C", "\u65E5\u672C\u8A9E", "\u0645\u0631\u062D\u0628\u0627", "\u05E9\u05DC\u05D5\u05DD", "Mum", " ", "  ",
    )

    fun string(random: Random, maxLength: Int = 1_200): String {
        val target = when (random.nextInt(10)) {
            0 -> 0
            1 -> random.nextInt(maxLength * 4) // far past any limit
            else -> random.nextInt(64)
        }
        val sb = StringBuilder()
        while (sb.length < target) {
            when (random.nextInt(5)) {
                0 -> sb.append(hostile.random(random))
                1 -> sb.append(random.nextInt(0, 0x10000).toChar()) // any UTF-16 unit, including lone surrogates
                2 -> sb.appendCodePoint(random.nextInt(0x10000, 0x110000)) // astral planes
                else -> sb.append(('a'..'z').random(random))
            }
        }
        return sb.toString()
    }
}
