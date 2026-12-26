package app.tend.data

import android.content.Context
import androidx.core.content.edit
import app.tend.model.DementiaType
import app.tend.model.ELSEWHERE
import app.tend.model.Limits
import app.tend.model.cleanLine
import app.tend.model.region
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class CareProfile(context: Context) {
    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)
    private val _profile = MutableStateFlow(read())
    val profile: StateFlow<Profile> = _profile.asStateFlow()

    private fun read() = Profile(
        name = cleanLine(prefs.getString("name", "").orEmpty(), Limits.LOVED_ONE_NAME),
        type = enumOr(prefs.getString("type", null), DementiaType.NOT_SURE),
        onboarded = prefs.getBoolean("onboarded", false),
        tutorialSeen = prefs.getBoolean("tutorialSeen", false),
        theme = enumOr(prefs.getString("theme", null), ThemeMode.SYSTEM),
        eveningCheckIn = prefs.getBoolean("eveningCheckIn", true),
        hideOnLockScreen = prefs.getBoolean("hideOnLockScreen", false),
        region = prefs.getString("region", "").orEmpty().takeIf { it == ELSEWHERE || region(it) != null }.orEmpty(),
        lastCopyAt = prefs.getLong("lastCopyAt", 0),
    )

    private inline fun <reified E : Enum<E>> enumOr(name: String?, default: E): E =
        runCatching { enumValueOf<E>(name!!) }.getOrDefault(default)

    private fun update(block: android.content.SharedPreferences.Editor.() -> Unit) {
        prefs.edit(action = block)
        _profile.value = read()
    }

    fun save(name: String, type: DementiaType) = update {
        putString("name", cleanLine(name, Limits.LOVED_ONE_NAME)); putString("type", type.name); putBoolean("onboarded", true)
    }

    fun setType(type: DementiaType) = update { putString("type", type.name) }
    fun setTutorialSeen(seen: Boolean) = update { putBoolean("tutorialSeen", seen) }
    fun setTheme(mode: ThemeMode) = update { putString("theme", mode.name) }
    fun setEveningCheckIn(on: Boolean) = update { putBoolean("eveningCheckIn", on) }
    fun setHideOnLockScreen(on: Boolean) = update { putBoolean("hideOnLockScreen", on) }
    fun setRegion(code: String) = update { putString("region", code) }
    fun setLastCopyAt(at: Long) = update { putLong("lastCopyAt", at) }
    fun clear() = update { clear() }

    /** Replaces every setting with [p], from a restored copy; read() checks each value again. */
    fun restore(p: Profile) = update {
        clear()
        putString("name", cleanLine(p.name, Limits.LOVED_ONE_NAME)); putString("type", p.type.name)
        putBoolean("onboarded", true); putBoolean("tutorialSeen", p.tutorialSeen); putString("theme", p.theme.name)
        putBoolean("eveningCheckIn", p.eveningCheckIn); putBoolean("hideOnLockScreen", p.hideOnLockScreen)
        putString("region", p.region)
    }
}
