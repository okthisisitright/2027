package com.archive2027.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

internal class ArchiveDatabase(context: Context, name: String) : SQLiteOpenHelper(context, name, null, 1) {
    init { setWriteAheadLoggingEnabled(true) }

    override fun onConfigure(db: SQLiteDatabase) = db.setForeignKeyConstraintsEnabled(true)

    override fun onCreate(db: SQLiteDatabase) {
        val schema = listOf(
            """CREATE TABLE days(day TEXT PRIMARY KEY, photo TEXT, caption TEXT NOT NULL DEFAULT '',
                favorite INTEGER NOT NULL DEFAULT 0, mood TEXT, reflection TEXT NOT NULL DEFAULT '')""",
            """CREATE TABLE goals(id TEXT PRIMARY KEY, title TEXT NOT NULL, category TEXT NOT NULL,
                horizon TEXT NOT NULL, starts TEXT NOT NULL, ends TEXT NOT NULL,
                outcome TEXT NOT NULL DEFAULT '', achieved TEXT, retired TEXT)""",
            """CREATE TABLE checkpoints(id TEXT PRIMARY KEY, goal TEXT NOT NULL REFERENCES goals(id),
                title TEXT NOT NULL, since TEXT NOT NULL, retired TEXT)""",
            """CREATE TABLE completions(checkpoint TEXT NOT NULL REFERENCES checkpoints(id),
                day TEXT NOT NULL, PRIMARY KEY(checkpoint, day))""",
            """CREATE TABLE rewards(id TEXT PRIMARY KEY, title TEXT NOT NULL, detail TEXT NOT NULL,
                price INTEGER NOT NULL CHECK(price > 0), archived INTEGER NOT NULL DEFAULT 0)""",
            """CREATE TABLE vouchers(id TEXT PRIMARY KEY, title TEXT NOT NULL, cost INTEGER NOT NULL,
                redeemed TEXT NOT NULL, used TEXT)""",
            """CREATE TABLE credits(key TEXT PRIMARY KEY, day TEXT NOT NULL, amount INTEGER NOT NULL,
                label TEXT NOT NULL)""",
            "CREATE TABLE reflections(month TEXT PRIMARY KEY, body TEXT NOT NULL)",
            "CREATE TABLE preferences(key TEXT PRIMARY KEY, value TEXT NOT NULL)",
            """CREATE TABLE outbox(id TEXT PRIMARY KEY, source_key TEXT NOT NULL UNIQUE, created TEXT NOT NULL,
                reason TEXT NOT NULL, collectible TEXT NOT NULL, attempts INTEGER NOT NULL DEFAULT 0,
                confirmed INTEGER NOT NULL DEFAULT 0, status TEXT NOT NULL DEFAULT '')""",
            "CREATE TABLE simulation_receipts(id TEXT PRIMARY KEY, received TEXT NOT NULL)",
            "CREATE INDEX completions_by_day ON completions(day)",
            "CREATE INDEX checkpoints_by_goal ON checkpoints(goal)",
            "CREATE INDEX credits_by_day ON credits(day)",
            "CREATE INDEX outbox_by_status ON outbox(confirmed, created)"
        )
        schema.forEach(db::execSQL)
        db.execSQL("INSERT INTO preferences(key,value) VALUES ('archiveId', ?)", arrayOf(uuid()))
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        error("Missing archive migration from $oldVersion to $newVersion")
    }
}
