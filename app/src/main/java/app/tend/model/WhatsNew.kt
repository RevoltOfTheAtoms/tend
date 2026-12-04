package app.tend.model

/**
 * The family-facing lines for [version] in CHANGELOG.md text: the "- " items right under its
 * "## [version]" heading, before any "### " detail section (those are for the release notes).
 * Items may wrap onto indented lines. Markdown emphasis is kept for the screen to style.
 */
fun whatsNew(changelog: String, version: String): List<String> {
    val items = mutableListOf<String>()
    changelog.lineSequence()
        .dropWhile { !it.startsWith("## [$version]") }.drop(1)
        .takeWhile { !it.startsWith("## [") && !it.startsWith("### ") && !it.startsWith("[") }
        .forEach { line ->
            when {
                line.startsWith("- ") -> items += line.removePrefix("- ").trim()
                line.startsWith("  ") && line.isNotBlank() && items.isNotEmpty() -> items[items.lastIndex] += " " + line.trim()
            }
        }
    return items
}
