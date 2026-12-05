package com.archive2027

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.archive2027.data.uuid
import com.archive2027.domain.*
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun captureReferenceScreensOnTestDevice() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("capture") == "true")
        val instrument = InstrumentationRegistry.getInstrumentation()
        val context = instrument.targetContext
        val app = context.applicationContext as ArchiveApp
        val today = LocalDate.now()
        val month = YearMonth.from(today)
        val shots = File(context.filesDir, "qa-screens")
        check(shots.isDirectory || shots.mkdirs())

        fun capture(name: String) {
            compose.waitForIdle()
            instrument.waitForIdleSync()
            android.os.SystemClock.sleep(360)
            val bitmap = requireNotNull(instrument.uiAutomation.takeScreenshot())
            File(shots, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }

        fun tab(name: String) = compose.onAllNodesWithText(name)[0].performClick()

        compose.waitUntil(60_000) { compose.onAllNodesWithText("DAILY STAMP").fetchSemanticsNodes().isNotEmpty() }
        capture("today-empty")

        runBlocking {
            val sources = listOf(R.drawable.cover_aurora, R.drawable.cover_ocean, R.drawable.reward_cafe)
            val photos = sources.map { source ->
                val file = File(context.cacheDir, "${uuid()}.jpg")
                val bitmap = BitmapFactory.decodeResource(context.resources, source)
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
                bitmap.recycle()
                app.photos.save(Uri.fromFile(file)).also { file.delete() }
            }
            val dated = (0L..15L).map(today::minusDays).filter { YearMonth.from(it) == month }
            dated.forEachIndexed { index, date ->
                app.store.setMood(date, Mood.entries[index % Mood.entries.size])
                if (index % 2 == 0) app.store.saveStamp(date, photos[(index / 2) % photos.size],
                    if (index == 0) "The light stayed a little longer." else "", index == 0)
            }
            val goal = Goal(uuid(), "Make time for drawing", "Creative", Horizon.MONTH, month.atDay(1), month.atEndOfMonth())
            app.store.saveGoal(goal, emptyList(), listOf(null to "Draw for twenty minutes"), today)
            val checkpoint = requireNotNull(app.store.state.value).checkpoints.last()
            dated.take(6).forEach { date -> app.store.toggle(checkpoint.id, date) }
            val reward = ShopItem(uuid(), "Coffee and a book", "An hour away from the screen.", 6)
            app.store.saveReward(reward)
            app.store.redeem(reward.id, today, uuid())
            app.store.saveReward(ShopItem(uuid(), "Slow afternoon", "A café visit with no other plans.", 12))
            app.store.reflect(month, "I made more time for things I wanted to remember.")
        }

        compose.onNodeWithText("The light stayed a little longer.").assertExists()
        capture("today")
        compose.onNodeWithText("View or update your mood").performScrollTo().performClick()
        compose.onNodeWithText("Mood calendar").assertExists()
        capture("mood")
        compose.onNodeWithText("Stressed").performScrollTo().performClick()
        compose.waitUntil(30_000) { app.store.state.value?.day(today)?.mood == Mood.STRESSED }
        compose.onNodeWithContentDescription("Back").performClick()
        tab("Archive")
        capture("archive")
        compose.onNodeWithContentDescription("${today.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, uuuu"))}, saved stamp")
            .performScrollTo().performClick()
        compose.onNodeWithText("Replace photo").assertExists()
        capture("stamp")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Monthly report").performScrollTo().performClick()
        compose.onNodeWithText("Save monthly reflection").assertExists()
        capture("monthly-report")
        compose.onNodeWithContentDescription("Back").performClick()
        tab("Growth")
        capture("growth")
        tab("Rewards")
        capture("rewards")
        compose.onNodeWithText("Vouchers").performClick()
        capture("voucher")
        tab("Yearbook")
        capture("yearbook")
        if (today.year < 2027) compose.onNodeWithContentDescription("Previous year").performClick()
        compose.onNodeWithText("Collection").performClick()
        capture("year-collection")
        compose.onNodeWithText("Review").performClick()
        capture("year-review")
    }
}
