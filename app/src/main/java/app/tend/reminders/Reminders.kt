package app.tend.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.tend.MainActivity
import app.tend.R
import app.tend.data.RoutineTask
import app.tend.model.MINUTES_PER_DAY
import app.tend.model.formatMinute
import app.tend.tend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

private const val CHANNEL = "reminders"
private const val EXTRA_AT = "at"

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

private fun alarmIntent(context: Context, at: Long?): PendingIntent =
    PendingIntent.getBroadcast(
        context, 0,
        Intent(context, ReminderReceiver::class.java).apply { at?.let { putExtra(EXTRA_AT, it) } },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

private val scheduling = Mutex()

/**
 * Keeps one alarm set, for the next routine item with a time. Callers can race (an edit and a firing
 * alarm), so the routine is read inside the lock: whoever sets the alarm last has read the latest routine.
 */
suspend fun reschedule(context: Context) = scheduling.withLock {
    scheduleNext(context, context.tend.db.dao().allTasks())
}

private fun scheduleNext(context: Context, tasks: List<RoutineTask>) {
    val alarms = context.getSystemService(AlarmManager::class.java)
    val next = nextReminder(tasks.mapNotNull { it.minute }, ZonedDateTime.now())
    if (next == null) {
        alarms.cancel(alarmIntent(context, null))
        return
    }
    val at = next.toInstant().toEpochMilli()
    val intent = alarmIntent(context, at)
    if (canRemindOnTime(context)) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
    else alarms.setWindow(AlarmManager.RTC_WAKEUP, at, 10 * 60_000L, intent) // 10 minutes is the shortest window Android allows
}

fun canRemindOnTime(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

/** Android's page for letting Tend remind on the minute (Android 12+ only). */
fun onTimeSettings(context: Context): Intent =
    Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:${context.packageName}"))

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

/** Fires at a reminder time: notifies each item due since then that is not ticked yet, then sets the next alarm. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val at = intent.getLongExtra(EXTRA_AT, -1L)
        if (at < 0) return
        async {
            val dao = context.tend.db.dao()
            val from = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
            val now = ZonedDateTime.now()
            for (task in dao.allTasks()) {
                val minute = task.minute ?: continue
                if (datesDue(minute, from, now).any { task.id !in dao.doneIds(it.toString()) }) notify(context, task)
            }
            reschedule(context)
        }
    }
}

/** Alarms are lost on restart and drift when the clock or time zone changes, so set the next one again. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        async { reschedule(context) }
    }
}

private fun notify(context: Context, task: RoutineTask) {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    ) return
    context.getSystemService(NotificationManager::class.java)
        .createNotificationChannel(NotificationChannel(CHANNEL, "Routine reminders", NotificationManager.IMPORTANCE_HIGH))
    val open = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(task.title)
        .setContentText(task.minute?.let(::formatMinute))
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setContentIntent(open)
        .setAutoCancel(true)
        .build()
    NotificationManagerCompat.from(context).notify(task.id.toInt(), notification)
}
