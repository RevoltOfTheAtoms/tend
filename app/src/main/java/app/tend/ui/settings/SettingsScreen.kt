package app.tend.ui.settings

import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import app.tend.ui.DeleteButton
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.tend.BuildConfig
import app.tend.data.Profile
import app.tend.model.formatMinute
import app.tend.reminders.CHECK_IN_MINUTE
import app.tend.reminders.canRemindOnTime
import app.tend.reminders.notificationSettings
import app.tend.reminders.onTimeSettings
import app.tend.data.ThemeMode
import app.tend.ui.ScreenHeader
import app.tend.ui.SectionLabel
import app.tend.ui.TendCard
import app.tend.ui.VSpace
import app.tend.ui.support.regionLabel
import app.tend.ui.theme.Palette

@Composable
fun SettingsScreen(
    profile: Profile,
    onEditProfile: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onEveningCheckInChange: (Boolean) -> Unit,
    onHideOnLockScreenChange: (Boolean) -> Unit,
    onReplayTutorial: () -> Unit,
    onAbout: () -> Unit,
    onOpenSupport: () -> Unit,
    onDeleteEverything: () -> Unit,
) {
    val context = LocalContext.current
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() }
    var confirmingDelete by remember { mutableStateOf(false) }
    // Both are changed in Android's own pages, so read them again whenever Tend comes back.
    var notificationsOn by remember { mutableStateOf(true) }
    var onTime by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        notificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onTime = canRemindOnTime(context)
        onPauseOrDispose {}
    }

    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
        item { ScreenHeader(title = "Settings", inset = 8.dp) }
        item { SectionLabel("Who you're caring for", inset = 8.dp) }
        item {
            TendCard(padding = 0.dp, modifier = Modifier.fillMaxWidth()) {
                SettingsRow(
                    icon = Icons.Outlined.PersonOutline,
                    title = profile.name.ifBlank { "Add their name" },
                    subtitle = profile.type.label,
                    onClick = onEditProfile,
                )
            }
        }

        item { SectionLabel("Appearance", inset = 8.dp) }
        item {
            TendCard(modifier = Modifier.fillMaxWidth()) {
                Text("Theme", style = MaterialTheme.typography.titleMedium)
                VSpace(12.dp)
                // Wraps instead of pushing "Light" and "Dark" off the card at large text sizes.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = mode == profile.theme,
                            onClick = { onThemeChange(mode) },
                            label = { Text(mode.label) },
                            shape = MaterialTheme.shapes.small,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Palette.Sage,
                                selectedLabelColor = Palette.Paper,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true, selected = mode == profile.theme,
                                borderColor = Palette.Outline, selectedBorderColor = Palette.Sage,
                            ),
                            modifier = Modifier.heightIn(min = 40.dp),
                        )
                    }
                }
            }
        }

        item { SectionLabel("Reminders", inset = 8.dp) }
        item {
            TendCard(padding = 0.dp, modifier = Modifier.fillMaxWidth()) {
                SettingsRow(
                    icon = Icons.Outlined.Notifications,
                    title = "Notifications",
                    subtitle = if (notificationsOn) "On" else "Off",
                    onClick = { context.startActivity(notificationSettings(context)) },
                )
                HorizontalDivider(color = Palette.Line, modifier = Modifier.padding(start = 56.dp))
                SettingsRow(
                    icon = Icons.Outlined.Bedtime,
                    title = "Evening check-in",
                    subtitle = "${formatMinute(CHECK_IN_MINUTE)} \u00B7 items left, nothing logged",
                    onClick = { onEveningCheckInChange(!profile.eveningCheckIn) },
                    checked = profile.eveningCheckIn,
                )
                HorizontalDivider(color = Palette.Line, modifier = Modifier.padding(start = 56.dp))
                SettingsRow(
                    icon = Icons.Outlined.Lock,
                    title = "Hide on lock screen",
                    subtitle = if (profile.hideOnLockScreen) "Reminders still sound. Unlock to see them" else "Reminders show on the lock screen",
                    onClick = { onHideOnLockScreenChange(!profile.hideOnLockScreen) },
                    checked = profile.hideOnLockScreen,
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HorizontalDivider(color = Palette.Line, modifier = Modifier.padding(start = 56.dp))
                    SettingsRow(
                        icon = Icons.Outlined.Alarm,
                        title = "Remind on the minute",
                        subtitle = if (onTime) "On" else "Off, up to 10 minutes late",
                        onClick = { context.startActivity(onTimeSettings(context)) },
                    )
                }
            }
        }

        item { SectionLabel("Help", inset = 8.dp) }
        item {
            TendCard(padding = 0.dp, modifier = Modifier.fillMaxWidth()) {
                SettingsRow(Icons.Outlined.Call, "Support near you", regionLabel(profile.region).ifEmpty { "Choose where you live" }, onOpenSupport)
                HorizontalDivider(color = Palette.Line, modifier = Modifier.padding(start = 56.dp))
                SettingsRow(Icons.Outlined.Replay, "Replay the tour", "A quick walk through each tab", onReplayTutorial)
                HorizontalDivider(color = Palette.Line, modifier = Modifier.padding(start = 56.dp))
                SettingsRow(Icons.Outlined.Info, "About Tend", "What it's for and how to use it", onAbout)
            }
        }

        item { SectionLabel("Your data", inset = 8.dp) }
        item {
            TendCard(padding = 0.dp, modifier = Modifier.fillMaxWidth()) {
                CopyRows(profile.lastCopyAt)
                HorizontalDivider(color = Palette.Line, modifier = Modifier.padding(start = 56.dp))
                SettingsRow(
                    icon = Icons.Outlined.DeleteForever,
                    title = "Delete everything",
                    subtitle = "Notes, people, photos and settings on this phone",
                    onClick = { confirmingDelete = true },
                    tint = Palette.Clay,
                    chevron = false,
                )
            }
        }

        item {
            VSpace(24.dp)
            Text(
                listOfNotNull("Tend", version?.let { "version $it (#${BuildConfig.COMMIT})" }).joinToString(" "),
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.Muted,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text("Delete everything?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "All notes, people, photos and settings will be erased from this phone. This can't be undone.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                DeleteButton("Delete") { confirmingDelete = false; onDeleteEverything() }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text("Keep", color = Palette.Ink) } },
            containerColor = Palette.Paper,
        )
    }
}

@Composable
internal fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color = Palette.InkSoft,
    chevron: Boolean = true,
    checked: Boolean? = null,
) {
    val tap = if (checked == null) Modifier.clickable(role = Role.Button, onClick = onClick)
        else Modifier.toggleable(checked, role = Role.Switch) { onClick() }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).then(tap).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (tint == Palette.Clay) Palette.Clay else Palette.Ink)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
        }
        if (checked != null) Switch(checked = checked, onCheckedChange = null) else if (chevron) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = Palette.Muted)
    }
}
