package app.tend.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.Upsert
import androidx.sqlite.db.SupportSQLiteDatabase
import app.tend.model.DEFAULT_ROUTINE
import androidx.room.migration.Migration
import kotlinx.coroutines.flow.Flow

/** 1 to 2: routine tasks get an optional time. Existing tasks keep no time. */
val ADD_TASK_TIME = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE RoutineTask ADD COLUMN minute INTEGER")
    }
}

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

@Dao
interface TendDao {
    @Query("SELECT * FROM RoutineTask ORDER BY slot, minute IS NULL, minute, id")
    fun tasks(): Flow<List<RoutineTask>>

    @Query("SELECT taskId FROM RoutineDone WHERE day = :day")
    fun doneOn(day: String): Flow<List<Long>>

    @Query("SELECT * FROM RoutineTask")
    suspend fun allTasks(): List<RoutineTask>

    @Query("SELECT taskId FROM RoutineDone WHERE day = :day")
    suspend fun doneIds(day: String): List<Long>

    @Insert
    suspend fun insert(task: RoutineTask)

    @Update
    suspend fun update(task: RoutineTask)

    @Query("DELETE FROM RoutineTask WHERE id = :id")
    suspend fun deleteTask(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markDone(done: RoutineDone)

    @Delete
    suspend fun unmark(done: RoutineDone)

    @Query("SELECT * FROM Observation ORDER BY at DESC")
    fun observations(): Flow<List<Observation>>

    @Query("SELECT COUNT(*) FROM Observation WHERE at >= :from AND at < :until")
    suspend fun countObservations(from: Long, until: Long): Int

    @Insert
    suspend fun insert(observation: Observation)

    @Update
    suspend fun update(observation: Observation)

    @Query("DELETE FROM Observation WHERE id = :id")
    suspend fun deleteObservation(id: Long)

    @Query("SELECT * FROM Person ORDER BY name COLLATE NOCASE")
    fun people(): Flow<List<Person>>

    @Upsert
    suspend fun upsert(person: Person)

    @Delete
    suspend fun delete(person: Person)

    // For saving and restoring a copy (data/Backup.kt): every row as stored, and a way to empty each table.
    @Query("SELECT * FROM RoutineDone") suspend fun allDone(): List<RoutineDone>
    @Query("SELECT * FROM Observation ORDER BY at") suspend fun allObservations(): List<Observation>
    @Query("SELECT * FROM Person") suspend fun allPeople(): List<Person>
    @Query("DELETE FROM RoutineDone") suspend fun clearDone()
    @Query("DELETE FROM RoutineTask") suspend fun clearTasks()
    @Query("DELETE FROM Observation") suspend fun clearObservations()
    @Query("DELETE FROM Person") suspend fun clearPeople()
}

@Database(entities = [RoutineTask::class, RoutineDone::class, Observation::class, Person::class], version = 2, exportSchema = true)
abstract class TendDb : RoomDatabase() {
    abstract fun dao(): TendDao

    companion object {
        fun create(context: Context): TendDb =
            Room.databaseBuilder(context, TendDb::class.java, "tend.db")
                .addMigrations(ADD_TASK_TIME)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        DEFAULT_ROUTINE.forEach { (slot, icon, title) ->
                            db.execSQL("INSERT INTO RoutineTask (title, icon, slot) VALUES (?, ?, ?)", arrayOf<Any>(title, icon, slot))
                        }
                    }
                })
                .build()
    }
}
