package app.tend

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import app.tend.data.Observation
import app.tend.data.Person
import app.tend.data.RoutineDone
import app.tend.model.DementiaType
import kotlinx.coroutines.runBlocking
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Debug builds only: replaces everything in Tend with the fixed demo profile the README screenshots use,
 * so they never show whatever was typed in while testing. Run through `scripts/screenshots.sh`, which
 * backs up the real data first and restores it afterwards.
 */
class DemoDataActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Theme.NoDisplay must finish before onResume, so this blocks; it is a handful of rows.
        runBlocking { loadDemoProfile(tend) }
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
}

private suspend fun loadDemoProfile(app: TendApp) {
    app.deleteEverything()
    val dao = app.db.dao()
    val today = LocalDate.now()
    val times = mapOf("Morning medication" to 8 * 60, "Breakfast" to 8 * 60 + 30, "Lunch" to 12 * 60 + 30)
    dao.allTasks().forEach { task ->
        times[task.title]?.let { dao.update(task.copy(minute = it)) }
        if (task.title == "Morning medication" || task.title == "Breakfast") dao.markDone(RoutineDone(task.id, today.toString()))
    }

    // Photos come from app/src/debug/assets/demo/<name>.jpg when present: fictional faces, never real people.
    val photoDir = File(app.filesDir, "people").apply { mkdirs() }
    fun photo(name: String) = runCatching {
        val out = File(photoDir, "$name.img")
        app.assets.open("demo/$name.jpg").use { input -> out.outputStream().use { input.copyTo(it) } }
        out.absolutePath
    }.getOrNull()
    listOf(
        Triple("June", "Sister", "Grew up together in Whitby. Ask about the dance halls and their dad's boat."),
        Triple("Priya", "Neighbour", "Lives next door and pops in most mornings. Her roses, and her two cats."),
        Triple("Sam", "Grandson", "At university in Leeds. Football, and the dog he grew up with, Biscuit."),
    ).forEach { (name, relation, story) -> dao.upsert(Person(name = name, relation = relation, story = story, photoPath = photo(name))) }

    fun at(daysAgo: Long, hour: Int, minute: Int) =
        today.minusDays(daysAgo).atTime(LocalTime.of(hour, minute)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    dao.insert(Observation(category = "repeat", note = "Asked twice what day it is", at = at(0, 9, 15)))
    dao.insert(Observation(category = "confused", note = "Unsure where the bathroom was after a nap", at = at(1, 16, 40)))
    dao.insert(Observation(category = "sleep", note = "Up twice in the night", at = at(3, 7, 30)))

    app.profile.save("Grandma", DementiaType.NOT_SURE)
    app.profile.setTutorialSeen(true)
    app.profile.setRegion("GB-ENG")
}
