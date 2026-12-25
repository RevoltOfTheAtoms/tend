package app.tend.data

import app.tend.model.DementiaType
import app.tend.model.ELSEWHERE

enum class ThemeMode(val label: String) { SYSTEM("Match phone"), LIGHT("Light"), DARK("Dark") }

data class Profile(
    val name: String = "",
    val type: DementiaType = DementiaType.NOT_SURE,
    val onboarded: Boolean = false,
    val tutorialSeen: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val eveningCheckIn: Boolean = true,
    /** Keep reminders off the lock screen entirely; they still sound. */
    val hideOnLockScreen: Boolean = false,
    /** A [app.tend.model.Region] code, [ELSEWHERE], or blank until the family picks one. */
    val region: String = "",
    /** When a copy was last saved from this phone, or the date of the one restored to it. 0 until then; not part of a copy. */
    val lastCopyAt: Long = 0,
) {
    val displayName: String get() = name.ifBlank { "them" }
}
