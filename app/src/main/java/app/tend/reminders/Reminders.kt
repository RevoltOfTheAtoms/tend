package app.tend.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import app.tend.MainActivity
import app.tend.R
import app.tend.data.RoutineDone
import app.tend.data.RoutineTask
import app.tend.model.MINUTES_PER_DAY
import app.tend.model.formatMinute
import app.tend.tend
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val CHANNEL = "reminders"
private const val EXTRA_AT = "at"
private const val EXTRA_TASK = "task"
private const val EXTRA_DAY = "day"
private const val ACTION_ROUTINE = "app.tend.ROUTINE"
private const val ACTION_AGAIN = "app.tend.AGAIN"
private const val ACTION_DONE = "app.tend.DONE"
private const val ACTION_SNOOZE = "app.tend.SNOOZE"
private const val ACTION_CHECK_IN = "app.tend.CHECK_IN"
private const val CHECK_IN_ID = -1 // routine notifications use task ids, which start at 1
const val CHECK_IN_MINUTE = 20 * 60
private const val REPEAT_MINUTES = 15L
private const val SNOOZE_MINUTES = 10L

/** The evening check-in text, or null when every item is ticked and something was logged today. */
fun checkInText(itemsLeft: Int, loggedToday: Boolean): String? = listOfNotNull(
    itemsLeft.takeIf { it > 0 }?.let { if (it == 1) "1 routine item left" else "$it routine items left" },
    "Nothing logged today".takeIf { !loggedToday },
).joinToString(" \u00B7 ").ifEmpty { null }

/** The first moment strictly after [now] whose time of day is one of [minutes], or null if there are none. */
fun nextReminder(minutes: Collection<Int>, now: ZonedDateTime): ZonedDateTime? =
    minutes.filter { it in 0 until MINUTES_PER_DAY }.minOfOrNull { minute ->
        val time = LocalTime.of(minute / 60, minute % 60) // wall-clock time, so a clock change does not shift it
        val today = ZonedDateTime.of(now.toLocalDate(), time, now.zone)
        if (today.isAfter(now)) today else ZonedDateTime.of(now.toLocalDate().plusDays(1), time, now.zone)
    }

/**
 * Each date on which [minute] falls inside [from]..[to], both included. An alarm can arrive late
 * (Doze, or the 10-minute window), so it covers everything due since it was meant to fire.
 */
fun datesDue(minute: Int, from: ZonedDateTime, to: ZonedDateTime): List<LocalDate> {
    if (minute !in 0 until MINUTES_PER_DAY) return emptyList()
    val time = LocalTime.of(minute / 60, minute % 60)
    val start = maxOf(from, to.minusDays(1)) // never replay more than a day of reminders
    return generateSequence(start.toLocalDate()) { it.plusDays(1) }
        .takeWhile { !it.isAfter(to.toLocalDate()) }
        .filter { val at = ZonedDateTime.of(it, time, to.zone); !at.isBefore(start) && !at.isAfter(to) }
        .toList()
}

/** Android tells PendingIntents apart by action and request code, so each kind and task gets its own. */
private fun broadcast(context: Context, action: String, code: Int = 0, extras: Intent.() -> Unit = {}): PendingIntent =
    PendingIntent.getBroadcast(
        context, code,
        Intent(context, ReminderReceiver::class.java).setAction(action).apply(extras),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

private fun setAlarm(context: Context, at: Long, intent: PendingIntent) {
    val alarms = context.getSystemService(AlarmManager::class.java)
    if (canRemindOnTime(context)) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
    else alarms.setWindow(AlarmManager.RTC_WAKEUP, at, 10 * 60_000L, intent) // 10 minutes is the shortest window Android allows
}

/** Shows [task] again after [minutes], for [day], unless it gets ticked first. Replaces any earlier one. */
private fun remindAgain(context: Context, taskId: Long, day: LocalDate, minutes: Long) = setAlarm(
    context,
    System.currentTimeMillis() + minutes * 60_000L,
    broadcast(context, ACTION_AGAIN, taskId.toInt()) { putExtra(EXTRA_TASK, taskId); putExtra(EXTRA_DAY, day.toString()) },
)

/** Drops repeats and snoozes still to come for [tasks], before their ids can mean something else. */
fun forgetRepeats(context: Context, tasks: List<RoutineTask>) {
    val alarms = context.getSystemService(AlarmManager::class.java)
    tasks.forEach { alarms.cancel(broadcast(context, ACTION_AGAIN, it.id.toInt())) }
}

private val scheduling = Mutex()

/**
 * Keeps one alarm set, for the next routine item with a time. Callers can race (an edit and a firing
 * alarm), so the routine is read inside the lock: whoever sets the alarm last has read the latest routine.
 */
suspend fun reschedule(context: Context) = scheduling.withLock {
    val now = ZonedDateTime.now()
    schedule(context, ACTION_ROUTINE, nextReminder(context.tend.db.dao().allTasks().mapNotNull { it.minute }, now))
    schedule(context, ACTION_CHECK_IN, nextReminder(listOf(CHECK_IN_MINUTE), now).takeIf { context.tend.profile.profile.value.eveningCheckIn })
}

private fun schedule(context: Context, action: String, next: ZonedDateTime?) {
    if (next == null) {
        context.getSystemService(AlarmManager::class.java).cancel(broadcast(context, action))
        return
    }
    val at = next.toInstant().toEpochMilli()
    setAlarm(context, at, broadcast(context, action) { putExtra(EXTRA_AT, at) })
}

fun canRemindOnTime(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

/** Android's page for letting Tend remind on the minute. */
@RequiresApi(Build.VERSION_CODES.S)
fun onTimeSettings(context: Context): Intent =
    Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())

/** Android's notification page for Tend. */
fun notificationSettings(context: Context): Intent =
    Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)

/** Runs [block] off the main thread while keeping the receiver alive. */
private fun BroadcastReceiver.async(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try { block() } finally { pending.finish() }
    }
}

/** Every alarm and notification button lands here. Not exported, so only Tend's own PendingIntents reach it. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val dao = context.tend.db.dao()
        val taskId = intent.getLongExtra(EXTRA_TASK, -1L)
        val day = intent.getStringExtra(EXTRA_DAY)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        async {
            when (intent.action) {
                ACTION_CHECK_IN -> {
                    val today = LocalDate.now()
                    val zone = ZoneId.systemDefault()
                    val done = dao.doneIds(today.toString()).toSet()
                    val left = dao.allTasks().count { it.id !in done }
                    val logged = dao.countObservations(
                        today.atStartOfDay(zone).toInstant().toEpochMilli(),
                        today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
                    ) > 0
                    checkInText(left, logged)?.let { notifyCheckIn(context, it) }
                    reschedule(context)
                }
                ACTION_DONE -> if (taskId > 0 && day != null) {
                    dao.markDone(RoutineDone(taskId, day.toString()))
                    NotificationManagerCompat.from(context).cancel(taskId.toInt())
                }
                ACTION_SNOOZE -> if (taskId > 0 && day != null) {
                    NotificationManagerCompat.from(context).cancel(taskId.toInt())
                    remindAgain(context, taskId, day, SNOOZE_MINUTES)
                }
                ACTION_AGAIN -> if (day != null) {
                    val task = dao.allTasks().firstOrNull { it.id == taskId }
                    if (task != null && task.id !in dao.doneIds(day.toString())) notify(context, task, day)
                }
                else -> { // ACTION_ROUTINE, or an alarm set by an older build
                    val at = intent.getLongExtra(EXTRA_AT, -1L)
                    if (at < 0) return@async
                    val from = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
                    for (task in dao.allTasks()) {
                        val minute = task.minute ?: continue
                        val missed = datesDue(minute, from, ZonedDateTime.now()).lastOrNull { task.id !in dao.doneIds(it.toString()) }
                        if (missed != null) {
                            notify(context, task, missed)
                            remindAgain(context, task.id, missed, REPEAT_MINUTES) // once; the repeat itself does not repeat
                        }
                    }
                    reschedule(context)
                }
            }
        }
    }
}

/** Alarms are lost on restart and drift when the clock or time zone changes, so set the next one again. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Exported for the system; these actions are protected, so other apps can't send them.
        if (intent.action in SYSTEM_ACTIONS) async { reschedule(context) }
    }

    private companion object {
        // Only compared as text: on Android 11 and older that broadcast simply never arrives.
        @SuppressLint("InlinedApi")
        val SYSTEM_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED, AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
    }
}

/** A notification builder that opens Tend, or null when Tend may not post notifications. */
private fun builder(context: Context): NotificationCompat.Builder? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return null
    context.getSystemService(NotificationManager::class.java)
        .createNotificationChannel(NotificationChannel(CHANNEL, "Routine reminders", NotificationManager.IMPORTANCE_HIGH))
    val open = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE,
    )
    // Shown instead when the phone hides sensitive notification content on the lock screen.
    val hidden = NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle("Tend reminder")
        .build()
    return NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setVisibility(
            if (context.tend.profile.profile.value.hideOnLockScreen) NotificationCompat.VISIBILITY_SECRET
            else NotificationCompat.VISIBILITY_PRIVATE,
        )
        .setPublicVersion(hidden)
        .setContentIntent(open)
        .setAutoCancel(true)
}

@SuppressLint("MissingPermission") // builder() returns null without the permission
private fun notify(context: Context, task: RoutineTask, day: LocalDate) {
    val code = task.id.toInt()
    val extras: Intent.() -> Unit = { putExtra(EXTRA_TASK, task.id); putExtra(EXTRA_DAY, day.toString()) }
    val notification = builder(context)?.apply {
        setContentTitle(task.title)
        setContentText(task.minute?.let(::formatMinute))
        addAction(0, "Done", broadcast(context, ACTION_DONE, code, extras))
        addAction(0, "Snooze $SNOOZE_MINUTES min", broadcast(context, ACTION_SNOOZE, code, extras))
    }?.build() ?: return
    NotificationManagerCompat.from(context).notify(code, notification)
}

@SuppressLint("MissingPermission") // builder() returns null without the permission
private fun notifyCheckIn(context: Context, text: String) {
    val notification = builder(context)?.setContentTitle("Evening check-in")?.setContentText(text)?.build() ?: return
    NotificationManagerCompat.from(context).notify(CHECK_IN_ID, notification)
}

/** Clears an item's reminder once it is ticked in the app. */
fun clearReminder(context: Context, taskId: Long) = NotificationManagerCompat.from(context).cancel(taskId.toInt())
