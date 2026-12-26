package app.tend.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Bathtub
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BreakfastDining
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DinnerDining
import androidx.compose.material.icons.outlined.Elderly
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LunchDining
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material.icons.outlined.Stairs
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.outlined.Yard
import androidx.compose.ui.graphics.vector.ImageVector

/** One outlined icon set for the whole app; content stores keys, never vectors. */
private val ICONS: Map<String, ImageVector> = mapOf(
    "memory" to Icons.Outlined.Psychology,
    "repeat" to Icons.Outlined.Replay,
    "confused" to Icons.AutoMirrored.Outlined.HelpOutline,
    "lost" to Icons.Outlined.Explore,
    "mood" to Icons.Outlined.SentimentDissatisfied,
    "agitated" to Icons.Outlined.Bolt,
    "sleep" to Icons.Outlined.Bedtime,
    "meds" to Icons.Outlined.Medication,
    "eating" to Icons.Outlined.Restaurant,
    "sudden" to Icons.Outlined.WarningAmber,
    "words" to Icons.Outlined.ChatBubbleOutline,
    "seeing" to Icons.Outlined.Visibility,
    "fluctuate" to Icons.Outlined.Waves,
    "fall" to Icons.Outlined.Elderly,
    "behaviour" to Icons.Outlined.TheaterComedy,
    "good" to Icons.Outlined.LocalFlorist,
    "breakfast" to Icons.Outlined.BreakfastDining,
    "lunch" to Icons.Outlined.LunchDining,
    "dinner" to Icons.Outlined.DinnerDining,
    "water" to Icons.Outlined.WaterDrop,
    "walk" to Icons.AutoMirrored.Outlined.DirectionsWalk,
    "bath" to Icons.Outlined.Bathtub,
    "clothes" to Icons.Outlined.Checkroom,
    "call" to Icons.Outlined.Call,
    "music" to Icons.Outlined.MusicNote,
    "garden" to Icons.Outlined.Yard,
    "puzzle" to Icons.Outlined.Extension,
    "recognise" to Icons.Outlined.PeopleOutline,
    "evening" to Icons.Outlined.WbTwilight,
    "self" to Icons.Outlined.Spa,
    "respite" to Icons.Outlined.Weekend,
    "doctor" to Icons.Outlined.MedicalServices,
    "keys" to Icons.Outlined.Key,
    "steps" to Icons.Outlined.Stairs,
    "slow" to Icons.Outlined.HourglassEmpty,
    "snack" to Icons.Outlined.Cookie,
    "voice" to Icons.Outlined.RecordVoiceOver,
    "morning" to Icons.Outlined.WbSunny,
    "afternoon" to Icons.Outlined.WbCloudy,
    "alarm" to Icons.Outlined.Alarm,
    "form" to Icons.Outlined.Description,
    "hospital" to Icons.Outlined.LocalHospital,
)

fun iconFor(key: String): ImageVector = ICONS[key] ?: Icons.Outlined.LocalFlorist

/** Routine icon keys with the name a screen reader announces. */
val ROUTINE_ICONS = linkedMapOf(
    "meds" to "Medication", "breakfast" to "Breakfast", "lunch" to "Lunch", "dinner" to "Dinner",
    "water" to "Drink", "walk" to "Walk", "bath" to "Wash", "clothes" to "Getting dressed",
    "call" to "Phone call", "music" to "Music", "garden" to "Garden", "puzzle" to "Activity", "sleep" to "Rest",
)
