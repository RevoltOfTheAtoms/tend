package app.tend

import android.content.ContentResolver
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tend.data.ThemeMode
import app.tend.ui.TendRoot
import app.tend.ui.settings.RestoreDialogs
import app.tend.ui.settings.RestoreViewModel
import app.tend.ui.settings.restoreFactory
import app.tend.ui.theme.TendTheme

class MainActivity : ComponentActivity() {
    private val restore: RestoreViewModel by viewModels { restoreFactory(tend) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Notes and names stay out of the recent-apps screen. Not FLAG_SECURE: families may screenshot their own data.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setRecentsScreenshotEnabled(false)
        setContent {
            val profile by tend.profile.profile.collectAsStateWithLifecycle()
            val dark = when (profile.theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            TendTheme(dark = dark) {
                // Starts afresh after a restore: an open note or person belongs to the data it replaced.
                key(restore.restored) { TendRoot() }
                RestoreDialogs(firstRun = !profile.onboarded)
            }
        }
        if (savedInstanceState == null) openTappedCopy(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openTappedCopy(intent)
    }

    /** A copy tapped in a file app. Any app can send this, so nothing is unpacked before the password or a yes. */
    private fun openTappedCopy(intent: Intent) {
        // Android repeats the first intent when Tend is reopened from recent apps.
        val reopened = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        val uri = intent.data?.takeIf { intent.action == Intent.ACTION_VIEW && it.scheme == ContentResolver.SCHEME_CONTENT }
        if (uri != null && !reopened) restore.openTapped(uri)
    }
}
