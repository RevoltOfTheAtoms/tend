package app.tend.model

/** A group of changes under one heading, like "Reminders". */
data class ChangeGroup(val title: String, val items: List<String>)

/**
 * The changes listed for [version] in CHANGELOG.md text: "### " headings with "- " items under them.
 * Item lines may wrap onto indented lines. Markdown emphasis is kept for the screen to style.
 */
fun whatsNew(changelog: String, version: String): List<ChangeGroup> {
    val lines = changelog.lineSequence()
        .dropWhile { !it.startsWith("## [$version]") }.drop(1)
        .takeWhile { !it.startsWith("## [") && !it.startsWith("[") }
    val groups = mutableListOf<ChangeGroup>()
    var title = ""
    val items = mutableListOf<String>()
    fun flush() {
        if (items.isNotEmpty()) groups += ChangeGroup(title, items.toList())
        items.clear()
    }
    for (line in lines) {
        when {
            line.startsWith("### ") -> { flush(); title = line.removePrefix("### ").trim() }
            line.startsWith("- ") -> items += line.removePrefix("- ").trim()
            line.startsWith("  ") && line.isNotBlank() && items.isNotEmpty() -> items[items.lastIndex] += " " + line.trim()
        }
    }
    flush()
    return groups
}
