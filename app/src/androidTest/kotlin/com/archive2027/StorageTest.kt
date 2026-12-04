package com.archive2027

import android.graphics.Bitmap
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.archive2027.data.ArchiveStore
import com.archive2027.data.ArchiveBackup
import com.archive2027.data.PhotoLibrary
import com.archive2027.data.uuid
import com.archive2027.domain.*
import com.archive2027.nexus.*
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StorageTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun photoBackfillCaptionAndReflectionsSurviveReopening() = runBlocking {
        val name = "test-${uuid()}.db"
        val store = ArchiveStore(context, name)
        val library = PhotoLibrary(context)
        val input = File(context.cacheDir, "${uuid()}.png")
        val bitmap = Bitmap.createBitmap(80, 120, Bitmap.Config.ARGB_8888)
        input.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        val id = library.save(Uri.fromFile(input))
        try {
            val date = LocalDate.of(2027, 2, 14)
            store.saveStamp(date, id, "A quiet afternoon", false)
            assertEquals(id, store.saveStamp(date, id, "Revised caption", true))
            store.setMood(date, Mood.CALM)
            store.reflect(date, "Daily note")
            store.reflect(YearMonth.from(date), "Monthly note")

            val reopened = ArchiveStore(context, name)
            reopened.load()
            val data = requireNotNull(reopened.state.value)
            assertEquals(Day(date, id, "Revised caption", true, Mood.CALM, "Daily note"), data.day(date))
            assertEquals("Monthly note", data.reflections[YearMonth.from(date)])
            assertEquals(120, library.get(id, small = false)?.height)
            assertEquals(256, library.get(id, small = true)?.height)
        } finally {
            library.delete(id)
            input.delete()
            context.deleteDatabase(name)
        }
    }

    @Test fun backupRestoresDataAndRejectsAnInvalidZip() = runBlocking {
        val name = "test-${uuid()}.db"
        val store = ArchiveStore(context, name)
        val file = File(context.cacheDir, "${uuid()}.zip")
        val invalid = File(context.cacheDir, "${uuid()}.zip")
        val date = LocalDate.of(2028, 2, 29)
        val backup = ArchiveBackup(context, store, File(context.cacheDir, "photos-${uuid()}"))
        try {
            store.setMood(date, Mood.MIXED)
            store.reflect(date, "A leap day")
            backup.exportTo(Uri.fromFile(file))
            store.reflect(date, "Replacement")
            invalid.writeText("Invalid data")
            assertTrue(runCatching { backup.restoreFrom(Uri.fromFile(invalid)) }.isFailure)
            assertEquals("Replacement", requireNotNull(store.state.value).day(date).reflection)
            backup.restoreFrom(Uri.fromFile(file))
            assertEquals("A leap day", requireNotNull(store.state.value).day(date).reflection)
            assertEquals(Mood.MIXED, requireNotNull(store.state.value).day(date).mood)
        } finally {
            file.delete()
            invalid.delete()
            context.deleteDatabase(name)
        }
    }

    @Test fun creditsVouchersAndTransferReceiptsAreIdempotent() = runBlocking {
        val name = "test-${uuid()}.db"
        val store = ArchiveStore(context, name)
        try {
            val date = LocalDate.of(2027, 3, 1)
            val goal = Goal(uuid(), "Practise", "Creative", Horizon.MONTH, date, date.plusDays(30))
            store.preferences(Preferences(weeklyDays = 2, packPrice = 2))
            store.saveGoal(goal, emptyList(), listOf(null to "Practise for 20 minutes"), date)
            val item = requireNotNull(store.state.value).checkpoints.single()
            store.toggle(item.id, date)
            store.toggle(item.id, date)
            store.toggle(item.id, date)
            store.toggle(item.id, date.plusDays(1))
            assertEquals(4, requireNotNull(store.state.value).balance)
            assertEquals(3, requireNotNull(store.state.value).transfers.size)

            val reward = ShopItem(uuid(), "Coffee", "", 2)
            store.saveReward(reward)
            val receipt = uuid()
            assertEquals(store.redeem(reward.id, date, receipt), store.redeem(reward.id, date, receipt))
            store.consume(receipt, date)
            store.consume(receipt, date.plusDays(1))
            store.buyPack(date, "repeat")
            store.buyPack(date, "repeat")
            assertEquals(0, requireNotNull(store.state.value).balance)
            assertEquals(date, requireNotNull(store.state.value).vouchers.single().used)
            val event = requireNotNull(store.state.value).transfers.first().grant
            assertEquals(Delivery.Acknowledged(event.id, Acknowledgement.STORED), store.simulate(event))
            assertEquals(Delivery.Acknowledged(event.id, Acknowledgement.ALREADY_STORED), store.simulate(event))
            assertFalse(requireNotNull(store.state.value).transfers.first().confirmed)
            store.recordDelivery(event, Delivery.Acknowledged(UUID.randomUUID(), Acknowledgement.STORED))
            assertFalse(requireNotNull(store.state.value).transfers.first().confirmed)
            store.recordDelivery(event, Delivery.Acknowledged(event.id, Acknowledgement.ALREADY_STORED))
            assertTrue(requireNotNull(store.state.value).transfers.first().confirmed)

            val reopened = ArchiveStore(context, name)
            reopened.load()
            val archive = requireNotNull(reopened.state.value)
            assertEquals(4, archive.transfers.size)
            assertEquals(3, archive.transfers.count { !it.confirmed })
            assertEquals(0, archive.balance)
            assertEquals(2, archive.attendance(date, date.plusDays(1)).completed)
            assertTrue(archive.transfers.first().simulated)
        } finally {
            context.deleteDatabase(name)
        }
    }
}
