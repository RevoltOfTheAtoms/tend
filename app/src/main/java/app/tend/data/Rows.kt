package app.tend.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/*
 * The database's tables, one class each. No Android here, so the fuzzers can read copies (data/Backup.kt) without it.
 */

@Entity
data class RoutineTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val icon: String,
    val slot: Int,
    /** Optional time of day in minutes after midnight, for reminders later. */
    val minute: Int? = null,
)

@Entity(primaryKeys = ["taskId", "day"])
data class RoutineDone(val taskId: Long, val day: String)

@Entity
data class Observation(@PrimaryKey(autoGenerate = true) val id: Long = 0, val category: String, val note: String, val at: Long)

@Entity
data class Person(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val relation: String,
    val story: String,
    val photoPath: String?,
)
