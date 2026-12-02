package app.tend.data

import android.content.Context
import androidx.core.content.edit
import app.tend.model.DementiaType
import app.tend.model.Limits
import app.tend.model.cleanLine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) { SYSTEM("Match phone"), LIGHT("Light"), DARK("Dark") }

data class Profile(
    val name: String = "",
    val type: DementiaType = DementiaType.NOT_SURE,
    val onboarded: Boolean = false,
    val tutorialSeen: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val eveningCheckIn: Boolean = true,
) {
    val displayName: String get() = name.ifBlank { "them" }
}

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
    fun clear() = update { clear() }
}
