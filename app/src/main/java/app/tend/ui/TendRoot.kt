package app.tend.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.tend.tend
import app.tend.ui.about.AboutScreen
import app.tend.ui.guide.GuideScreen
import app.tend.ui.log.LogScreen
import app.tend.ui.log.SummaryScreen
import app.tend.ui.hospital.HospitalScreen
import app.tend.ui.missing.HerbertScreen
import app.tend.ui.missing.MissingScreen
import app.tend.ui.people.PeopleScreen
import app.tend.ui.settings.SettingsScreen
import app.tend.ui.support.SupportScreen
import app.tend.ui.setup.SetupScreen
import app.tend.ui.tutorial.TutorialScreen
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import app.tend.ui.theme.Palette
import app.tend.ui.quick
import app.tend.ui.today.TodayScreen

private enum class Tab(val label: String, val icon: ImageVector) {
    Today("Today", Icons.Outlined.TaskAlt),
    Log("Log", Icons.Outlined.EditNote),
    Guide("Guide", Icons.AutoMirrored.Outlined.MenuBook),
    People("People", Icons.Outlined.PeopleOutline),
    Settings("Settings", Icons.Outlined.Settings),
}

@Composable
fun TendRoot() {
    val app = LocalContext.current.tend
    val profile by app.profile.profile.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.Today) }
    var showSummary by rememberSaveable { mutableStateOf(false) }
    var editingProfile by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showSupport by rememberSaveable { mutableStateOf(false) }
    var showMissing by rememberSaveable { mutableStateOf(false) }
    var showHerbert by rememberSaveable { mutableStateOf(false) }
    var showHospital by rememberSaveable { mutableStateOf(false) }
    var replayTutorial by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (showAbout) {
        BackHandler { showAbout = false }
        AboutScreen(onBack = { showAbout = false })
        return
    }

    if (showSupport) {
        BackHandler { showSupport = false }
        SupportScreen(regionCode = profile.region, type = profile.type, onRegionChange = app.profile::setRegion, onBack = { showSupport = false })
        return
    }

    // After Support, which all three can open and come back from.
    if (showHerbert) {
        BackHandler { showHerbert = false }
        HerbertScreen(regionCode = profile.region, onOpenSupport = { showSupport = true }, onBack = { showHerbert = false })
        return
    }

    if (showMissing) {
        BackHandler { showMissing = false }
        MissingScreen(
            regionCode = profile.region,
            onOpenSupport = { showSupport = true },
            onOpenHerbert = { showHerbert = true },
            onBack = { showMissing = false },
        )
        return
    }

    if (showHospital) {
        BackHandler { showHospital = false }
        HospitalScreen(regionCode = profile.region, onOpenSupport = { showSupport = true }, onBack = { showHospital = false })
        return
    }

    // First boot opens on the tour, before any setup; also replayable from Settings.
    if (!profile.tutorialSeen || replayTutorial) {
        TutorialScreen(name = profile.name, onDone = { app.profile.setTutorialSeen(true); replayTutorial = false })
        return
    }

    if (!profile.onboarded || editingProfile) {
        BackHandler(enabled = editingProfile) { editingProfile = false }
        SetupScreen(
            initial = profile,
            isEditing = profile.onboarded,
            onDone = { name, type -> app.profile.save(name, type); editingProfile = false },
            onAbout = { showAbout = true },
        )
        return
    }

    if (showSummary) {
        BackHandler { showSummary = false }
        SummaryScreen(profile = profile, onBack = { showSummary = false })
        return
    }

    BackHandler(enabled = tab != Tab.Today) { tab = Tab.Today }
    Scaffold(
        containerColor = Palette.Cream,
        bottomBar = {
            NavigationBar(containerColor = Palette.Paper) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = t == tab,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = null) },
                        // Large text would break labels mid-word ("Peopl-e"); shrink to fit instead.
                        label = { Text(t.label, maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = LocalTextStyle.current.fontSize)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Palette.Sage,
                            selectedTextColor = Palette.Sage,
                            indicatorColor = Palette.SageSoft,
                            unselectedIconColor = Palette.Muted,
                            unselectedTextColor = Palette.Muted,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        // Cap reading width on tablets and unfolded foldables.
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn(quick()) togetherWith fadeOut(quick()) },
            modifier = Modifier.widthIn(max = 640.dp),
            label = "tab",
        ) { current ->
            when (current) {
                Tab.Today -> TodayScreen(profile = profile, onEditProfile = { editingProfile = true })
                Tab.Log -> LogScreen(profile = profile, onOpenSummary = { showSummary = true })
                Tab.Guide -> GuideScreen(
                    profile = profile,
                    onTypeChange = app.profile::setType,
                    onOpenSupport = { showSupport = true },
                    onOpenMissing = { showMissing = true },
                    onOpenHospital = { showHospital = true },
                )
                Tab.People -> PeopleScreen(profile = profile)
                Tab.Settings -> SettingsScreen(
                    profile = profile,
                    onEditProfile = { editingProfile = true },
                    onThemeChange = app.profile::setTheme,
                    onEveningCheckInChange = app.profile::setEveningCheckIn,
                    onHideOnLockScreenChange = app.profile::setHideOnLockScreen,
                    onReplayTutorial = { replayTutorial = true },
                    onAbout = { showAbout = true },
                    onOpenSupport = { showSupport = true },
                    onDeleteEverything = { scope.launch { app.deleteEverything(); tab = Tab.Today } },
                )
            }
        }
        }
    }
}
