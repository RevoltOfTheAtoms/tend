package app.tend

import android.content.ContentResolver
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tend.data.ThemeMode
import app.tend.ui.TendRoot
import app.tend.ui.settings.RestoreDialogs
import app.tend.ui.settings.RestoreViewModel
import app.tend.ui.settings.restoreFactory
import app.tend.ui.theme.TendTheme

class MainActivity : ComponentActivity() {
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
                TendRoot()
                RestoreDialogs(firstRun = !profile.onboarded)
            }
        }
        if (savedInstanceState == null) openTappedCopy()
    }

    /** A copy tapped in a file app. It goes the same way as *Restore from a copy*: nothing changes before a yes. */
    private fun openTappedCopy() {
        // Android repeats the first intent when Tend is reopened from recent apps.
        val reopened = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        val uri = intent.data?.takeIf { intent.action == Intent.ACTION_VIEW && it.scheme == ContentResolver.SCHEME_CONTENT }
        if (uri != null && !reopened) ViewModelProvider(this, restoreFactory(tend))[RestoreViewModel::class].open(uri)
    }
}
