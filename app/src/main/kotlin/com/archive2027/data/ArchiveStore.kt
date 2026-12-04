package com.archive2027.data

import android.content.Context
import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.core.content.contentValuesOf
import com.archive2027.domain.*
import com.archive2027.nexus.*
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class ArchiveStore(context: Context, name: String = "archive.db") {
    private val helper = ArchiveDatabase(context.applicationContext, name)
    private val mutex = Mutex()
    private val current = MutableStateFlow<Archive?>(null)
    val state = current.asStateFlow()

    suspend fun load() = withContext(Dispatchers.IO) {
        mutex.withLock { current.value = snapshot(helper.readableDatabase) }
    }

    private suspend fun <T> write(action: SQLiteDatabase.() -> T): T = withContext(Dispatchers.IO) {
        mutex.withLock {
            val database = helper.writableDatabase
            database.beginTransaction()
            val (result, next) = try {
                val result = database.action()
                val next = snapshot(database)
                database.setTransactionSuccessful()
                result to next
            } finally {
                database.endTransaction()
            }
            current.value = next
            result
        }
    }

    suspend fun saveStamp(date: LocalDate, photo: String?, caption: String, favorite: Boolean): String? = write {
        val previous = rows("SELECT photo FROM days WHERE day=?", arrayOf(date.toString())) { optional("photo") }.firstOrNull()
        day(date, contentValuesOf("photo" to photo, "caption" to caption.trim().take(280), "favorite" to favorite))
        previous
    }

    suspend fun setMood(date: LocalDate, mood: Mood?) = write {
        day(date, contentValuesOf("mood" to mood?.name))
    }

    suspend fun reflect(date: LocalDate, reflection: String) = write {
        day(date, contentValuesOf("reflection" to reflection.trim().take(8000)))
    }

    suspend fun reflect(month: YearMonth, reflection: String) = write {
        replace("reflections", contentValuesOf("month" to month.toString(), "body" to reflection.trim().take(12000)))
    }

    suspend fun saveGoal(goal: Goal, old: List<Checkpoint>, titles: List<Pair<String?, String>>, now: LocalDate) = write {
        require(goal.title.isNotBlank() && goal.category.isNotBlank())
        require(goal.ends >= goal.starts)
        val existing = rows("SELECT id FROM goals WHERE id=?", arrayOf(goal.id)) { string("id") }.isNotEmpty()
        val fields = contentValuesOf(
            "title" to goal.title.trim().take(100), "category" to goal.category.trim().take(60),
            "horizon" to goal.horizon.name, "starts" to goal.starts.toString(), "ends" to goal.ends.toString(),
            "outcome" to goal.outcome.trim().take(4000)
        )
        if (existing) update("goals", fields, "id=?", arrayOf(goal.id))
        else insertOrThrow("goals", null, fields.apply { put("id", goal.id) })
        val retained = titles.mapNotNull { it.first }.toSet()
        old.filter { it.retired == null && it.id !in retained }.forEach {
            update("checkpoints", contentValuesOf("retired" to now.plusDays(1).toString()), "id=?", arrayOf(it.id))
        }
        titles.filter { it.second.isNotBlank() }.forEach { (id, title) ->
            if (id == null) insertOrThrow("checkpoints", null, contentValuesOf(
                "id" to uuid(), "goal" to goal.id, "title" to title.trim().take(100),
                "since" to (if (existing) maxOf(now, goal.starts) else goal.starts).toString()
            ))
            else update("checkpoints", contentValuesOf("title" to title.trim().take(100)), "id=? AND goal=?", arrayOf(id, goal.id))
        }
    }

    suspend fun retireGoal(id: String, date: LocalDate) = write {
        update("goals", contentValuesOf("retired" to date.plusDays(1).toString()), "id=? AND retired IS NULL", arrayOf(id))
    }

    suspend fun achieve(goal: Goal, date: LocalDate) = write {
        val changed = update("goals", contentValuesOf("achieved" to date.toString()), "id=? AND achieved IS NULL", arrayOf(goal.id))
        if (changed == 1) {
            credit("goal:${goal.id}", date, 15, goal.title)
            if (preferencesFrom(this).milestoneGrants) enqueue("goal:${goal.id}", GrantReason.MILESTONE)
        }
    }

    suspend fun toggle(checkpoint: String, date: LocalDate) = write {
        val isDue = rows(
            """SELECT c.id FROM checkpoints c JOIN goals g ON c.goal=g.id
                WHERE c.id=? AND c.since<=? AND (c.retired IS NULL OR c.retired>?)
                AND g.starts<=? AND g.ends>=? AND (g.retired IS NULL OR g.retired>?)""",
            arrayOf(checkpoint, date.toString(), date.toString(), date.toString(), date.toString(), date.toString())
        ) { string("id") }.isNotEmpty()
        check(isDue) { "This checkpoint is no longer scheduled." }
        if (delete("completions", "checkpoint=? AND day=?", arrayOf(checkpoint, date.toString())) == 0) {
            insertOrThrow("completions", null, contentValuesOf("checkpoint" to checkpoint, "day" to date.toString()))
            credit("check:$checkpoint:$date", date, 2, "Checkpoint")
            val archive = snapshot(this)
            val rules = archive.preferences
            if (rules.dailyPercent > 0 && archive.attendance(date).atLeast(rules.dailyPercent)) {
                enqueue("day:$date", GrantReason.DAILY)
            }
            val week = Horizon.WEEK.starts(date)
            val completedDays = (0L..6L).count { archive.attendance(week.plusDays(it)).complete }
            if (rules.weeklyDays > 0 && completedDays >= rules.weeklyDays) {
                enqueue("week:$week", GrantReason.WEEKLY)
            }
        }
    }

    suspend fun saveReward(item: ShopItem) = write {
        require(item.title.isNotBlank() && item.price in 1..1_000_000)
        replace("rewards", contentValuesOf(
            "id" to item.id, "title" to item.title.trim().take(80), "detail" to item.detail.trim().take(240),
            "price" to item.price, "archived" to item.archived
        ))
    }

    suspend fun redeem(itemId: String, date: LocalDate, requestId: String): Voucher = write {
        voucher(requestId)?.let { return@write it }
        val item = rows("SELECT * FROM rewards WHERE id=? AND archived=0", arrayOf(itemId)) { shopItem() }.firstOrNull()
            ?: error("This reward is no longer available.")
        check(balance() >= item.price) { "You need more credits for this reward." }
        credit("voucher:$requestId", date, -item.price, item.title)
        insertOrThrow("vouchers", null, contentValuesOf("id" to requestId, "title" to item.title,
            "cost" to item.price, "redeemed" to date.toString()))
        Voucher(requestId, item.title, item.price, date, null)
    }

    suspend fun consume(id: String, date: LocalDate) = write {
        update("vouchers", contentValuesOf("used" to date.toString()), "id=? AND used IS NULL", arrayOf(id))
    }

    suspend fun buyPack(date: LocalDate, requestId: String) = write {
        val key = "pack:$requestId"
        if (rows("SELECT id FROM outbox WHERE source_key=?", arrayOf(key)) { string("id") }.isEmpty()) {
            val price = preferencesFrom(this).packPrice
            check(price > 0 && balance() >= price) { "You need more credits for this pack." }
            credit(key, date, -price, "Sealed collectible")
            enqueue(key, GrantReason.SHOP)
        }
    }

    suspend fun preferences(value: Preferences) = write {
        mapOf(
            "creditName" to value.creditName.trim().ifBlank { "Credits" }.take(20),
            "reducedMotion" to value.reducedMotion.toString(), "reminder" to value.reminder.toString(),
            "reminderMinute" to value.reminderMinute.coerceIn(0, 1439).toString(),
            "dailyPercent" to value.dailyPercent.coerceIn(0, 100).toString(),
            "weeklyDays" to value.weeklyDays.coerceIn(0, 7).toString(),
            "milestoneGrants" to value.milestoneGrants.toString(),
            "packPrice" to value.packPrice.coerceIn(0, 1_000_000).toString(),
            "relisPackage" to value.relisPackage.trim(), "relisCertificate" to value.relisCertificate.trim()
        ).forEach { (key, entry) ->
            replace("preferences", contentValuesOf("key" to key, "value" to entry))
        }
    }

    suspend fun recordDelivery(event: CollectibleGrant, result: Delivery) = write {
        execSQL("UPDATE outbox SET attempts=attempts+1, confirmed=?, status=? WHERE id=? AND confirmed=0",
            arrayOf<Any>(if (result.confirms(event)) 1 else 0, (result as? Delivery.Pending)?.reason ?: "",
                event.id.toString()))
    }

    suspend fun simulate(event: CollectibleGrant): Delivery = write {
        val insertion = insertWithOnConflict("simulation_receipts", null,
            contentValuesOf("id" to event.id.toString(), "received" to Instant.now().toString()),
            SQLiteDatabase.CONFLICT_IGNORE)
        Delivery.Acknowledged(event.id, if (insertion == -1L) Acknowledgement.ALREADY_STORED else Acknowledgement.STORED)
    }

    internal suspend fun backupSnapshot(): JSONObject = withContext(Dispatchers.IO) {
        mutex.withLock {
            val database = helper.readableDatabase
            val tables = JSONObject()
            backupTables.forEach { (table, columns) ->
                val entries = JSONArray()
                database.rawQuery("SELECT ${columns.joinToString(",")} FROM $table ORDER BY rowid", null).use { cursor ->
                    while (cursor.moveToNext()) {
                        val row = JSONObject()
                        columns.forEachIndexed { index, name ->
                            row.put(name, when (cursor.getType(index)) {
                                Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                                Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index)
                                else -> cursor.getString(index)
                            })
                        }
                        entries.put(row)
                    }
                }
                tables.put(table, entries)
            }
            JSONObject().put("format", "2027.archive").put("version", 1).put("tables", tables)
        }
    }

    internal suspend fun restoreSnapshot(backup: JSONObject) = write {
        val tables = backup.getJSONObject("tables")
        require(tables.keys().asSequence().toSet() == backupTables.keys)
        backupTables.keys.reversed().forEach { delete(it, null, null) }
        backupTables.forEach { (table, columns) ->
            val entries = tables.getJSONArray(table)
            repeat(entries.length()) { index ->
                val row = entries.getJSONObject(index)
                require(row.keys().asSequence().toSet() == columns.toSet())
                val values = ContentValues()
                columns.forEach { name ->
                    when (val entry = row.get(name)) {
                        JSONObject.NULL -> values.putNull(name)
                        is Number -> values.put(name, entry.toLong())
                        is String -> values.put(name, entry)
                        else -> error("The backup contains an invalid record.")
                    }
                }
                insertOrThrow(table, null, values)
            }
        }
        check(balance() >= 0) { "The backup contains an invalid credit balance." }
    }

    private fun SQLiteDatabase.day(date: LocalDate, values: ContentValues) {
        insertWithOnConflict("days", null, contentValuesOf("day" to date.toString()), SQLiteDatabase.CONFLICT_IGNORE)
        update("days", values, "day=?", arrayOf(date.toString()))
    }
    private fun SQLiteDatabase.replace(table: String, values: ContentValues) =
        insertWithOnConflict(table, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    private fun SQLiteDatabase.voucher(id: String) =
        rows("SELECT * FROM vouchers WHERE id=?", arrayOf(id)) { voucher() }.firstOrNull()
    private fun SQLiteDatabase.balance() =
        rows("SELECT COALESCE(SUM(amount),0) AS total FROM credits") { number("total") }.single()
    private fun SQLiteDatabase.credit(key: String, date: LocalDate, amount: Int, label: String) {
        insertWithOnConflict("credits", null, contentValuesOf(
            "key" to key, "day" to date.toString(), "amount" to amount, "label" to label
        ), SQLiteDatabase.CONFLICT_IGNORE)
    }
    private fun SQLiteDatabase.enqueue(key: String, reason: GrantReason) {
        val archiveId = rows("SELECT value FROM preferences WHERE key='archiveId'") { string("value") }.firstOrNull()
            ?: uuid().also { replace("preferences", contentValuesOf("key" to "archiveId", "value" to it)) }
        val id = UUID.nameUUIDFromBytes("$archiveId:$key".toByteArray(Charsets.UTF_8))
        val event = CollectibleGrant(id, Instant.now(), reason)
        insertWithOnConflict("outbox", null, contentValuesOf(
            "id" to event.id.toString(), "source_key" to key, "created" to event.occurredAt.toString(),
            "reason" to event.reason.name, "collectible" to event.collectible
        ), SQLiteDatabase.CONFLICT_IGNORE)
    }

    private fun snapshot(db: SQLiteDatabase): Archive = with(db) {
        Archive(
            days = rows("SELECT * FROM days ORDER BY day") {
                Day(date("day"), optional("photo"), string("caption"), flag("favorite"),
                    optional("mood")?.let(Mood::valueOf), string("reflection"))
            }.associateBy(Day::date),
            goals = rows("SELECT * FROM goals ORDER BY starts DESC, rowid DESC") {
                Goal(string("id"), string("title"), string("category"), Horizon.valueOf(string("horizon")),
                    date("starts"), date("ends"), string("outcome"), optionalDate("achieved"), optionalDate("retired"))
            },
            checkpoints = rows("SELECT * FROM checkpoints ORDER BY rowid") {
                Checkpoint(string("id"), string("goal"), string("title"), date("since"), optionalDate("retired"))
            },
            completions = rows("SELECT * FROM completions") { Completion(string("checkpoint"), date("day")) }.toSet(),
            rewards = rows("SELECT * FROM rewards ORDER BY rowid DESC") { shopItem() },
            vouchers = rows("SELECT * FROM vouchers ORDER BY rowid DESC") { voucher() },
            credits = rows("SELECT * FROM credits ORDER BY day DESC, rowid DESC") {
                Credit(string("key"), date("day"), number("amount"), string("label"))
            },
            reflections = rows("SELECT * FROM reflections") { YearMonth.parse(string("month")) to string("body") }.toMap(),
            transfers = rows("""SELECT o.*, s.id AS simulation FROM outbox o
                LEFT JOIN simulation_receipts s ON s.id=o.id ORDER BY o.created DESC""") {
                Transfer(CollectibleGrant(UUID.fromString(string("id")), Instant.parse(string("created")),
                    GrantReason.valueOf(string("reason")), string("collectible")), number("attempts"),
                    flag("confirmed"), optional("simulation") != null, string("status"))
            },
            preferences = preferencesFrom(this)
        )
    }

    private fun preferencesFrom(db: SQLiteDatabase): Preferences {
        val data = db.rows("SELECT * FROM preferences") { string("key") to string("value") }.toMap()
        return Preferences(
            creditName = data["creditName"] ?: "Credits", reducedMotion = data["reducedMotion"] == "true",
            reminder = data["reminder"] == "true", reminderMinute = data["reminderMinute"]?.toIntOrNull() ?: 1200,
            dailyPercent = data["dailyPercent"]?.toIntOrNull() ?: 100, weeklyDays = data["weeklyDays"]?.toIntOrNull() ?: 5,
            milestoneGrants = data["milestoneGrants"] != "false", packPrice = data["packPrice"]?.toIntOrNull() ?: 40,
            relisPackage = data["relisPackage"].orEmpty(), relisCertificate = data["relisCertificate"].orEmpty()
        )
    }

    private fun Cursor.shopItem() = ShopItem(string("id"), string("title"), string("detail"), number("price"), flag("archived"))
    private fun Cursor.voucher() = Voucher(string("id"), string("title"), number("cost"), date("redeemed"), optionalDate("used"))
}

private val backupTables = linkedMapOf(
    "days" to listOf("day", "photo", "caption", "favorite", "mood", "reflection"),
    "goals" to listOf("id", "title", "category", "horizon", "starts", "ends", "outcome", "achieved", "retired"),
    "checkpoints" to listOf("id", "goal", "title", "since", "retired"),
    "completions" to listOf("checkpoint", "day"),
    "rewards" to listOf("id", "title", "detail", "price", "archived"),
    "vouchers" to listOf("id", "title", "cost", "redeemed", "used"),
    "credits" to listOf("key", "day", "amount", "label"),
    "reflections" to listOf("month", "body"),
    "preferences" to listOf("key", "value"),
    "outbox" to listOf("id", "source_key", "created", "reason", "collectible", "attempts", "confirmed", "status"),
    "simulation_receipts" to listOf("id", "received")
)

fun uuid(): String = UUID.randomUUID().toString()
private inline fun <T> SQLiteDatabase.rows(sql: String, args: Array<String>? = null, value: Cursor.() -> T): List<T> =
    rawQuery(sql, args).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.value()) } }
private fun Cursor.string(key: String): String = getString(getColumnIndexOrThrow(key))
private fun Cursor.optional(key: String): String? = getString(getColumnIndexOrThrow(key))
private fun Cursor.number(key: String): Int = getInt(getColumnIndexOrThrow(key))
private fun Cursor.flag(key: String): Boolean = number(key) == 1
private fun Cursor.date(key: String): LocalDate = LocalDate.parse(string(key))
private fun Cursor.optionalDate(key: String): LocalDate? = optional(key)?.let(LocalDate::parse)
