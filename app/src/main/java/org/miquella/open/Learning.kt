package org.miquella.open

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class Entry(val id: String, val hanzi: String, val pinyin: String, val zhuyin: String, val original: String, val english: String)
class Dictionary(private val packs: Packs) {
    fun search(query: String): List<Entry> {
        val dir = packs.current("dictionary") ?: return emptyList()
        val q = query.trim().take(120)
        return SQLiteDatabase.openDatabase(File(dir, "lexicon.db").path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            val fields = "id,hanzi,pinyin,zhuyin,meaning_moe,meaning_en"
            val columns: String; val args: Array<String>
            if (q.isEmpty()) { columns = "1=1"; args = emptyArray() }
            else if (q.codePoints().anyMatch { Character.UnicodeScript.of(it) == Character.UnicodeScript.HAN }) {
                columns = "hanzi>=? AND hanzi<?"; args = arrayOf(q, q + "\uffff")
            } else {
                val key = Pinyin.keys(q); val col = if (key.specified) "tone_key" else "pinyin_key"
                val value = if (key.specified) key.tones else key.plain
                columns = "$col>=? AND $col<?"; args = arrayOf(value, value + "\uffff")
            }
            db.rawQuery("SELECT $fields FROM entries WHERE $columns ORDER BY length(hanzi),hanzi,pinyin LIMIT 60", args).use { c ->
                buildList { while(c.moveToNext()) add(Entry(c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getString(5))) }
            }
        }
    }
}
object ReviewSchedule {
    fun interval(previous: Int, grade: Int): Int = when(grade) {
        0 -> 0
        1 -> maxOf(1, previous)
        2 -> maxOf(1, (previous * 2.5).toInt())
        3 -> maxOf(4, previous * 3)
        else -> error("Unknown grade")
    }
    fun due(now: Long, interval: Int): Long = now + if(interval == 0) 600_000 else interval * 86_400_000L
}
data class Card(val id: String, val hanzi: String, val pinyin: String, val english: String, val notes: String, val original: String, val due: Long, val interval: Int)
class Cards(context: Context): SQLiteOpenHelper(context, "open-study.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE cards(id TEXT PRIMARY KEY,hanzi TEXT NOT NULL,pinyin TEXT NOT NULL,english TEXT NOT NULL,notes TEXT NOT NULL,original TEXT NOT NULL,due INTEGER NOT NULL,interval INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX due_cards ON cards(due)")
    }
    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) = error("Unsupported study database upgrade")
    fun all(): List<Card> = readableDatabase.rawQuery("SELECT * FROM cards ORDER BY due,id", null).use { c ->
        buildList { while(c.moveToNext()) add(Card(c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getString(5),c.getLong(6),c.getInt(7))) }
    }
    fun save(card: Card) {
        require(card.hanzi.isNotBlank() && card.hanzi.length <= 500 && card.english.length <= 20000 && card.notes.length <= 20000)
        val values = ContentValues().apply {
            put("id",card.id); put("hanzi",card.hanzi); put("pinyin",card.pinyin); put("english",card.english)
            put("notes",card.notes); put("original",card.original); put("due",card.due); put("interval",card.interval)
        }
        writableDatabase.insertWithOnConflict("cards",null,values,SQLiteDatabase.CONFLICT_REPLACE).also { check(it != -1L) }
    }
    fun create(entry: Entry, english: String, notes: String) = save(Card(UUID.randomUUID().toString(),entry.hanzi,entry.pinyin,english,notes,entry.original,System.currentTimeMillis(),0))
    fun rate(card: Card, grade: Int) {
        val next = ReviewSchedule.interval(card.interval,grade)
        save(card.copy(due=ReviewSchedule.due(System.currentTimeMillis(),next),interval=next))
    }
    fun delete(id: String) { writableDatabase.delete("cards","id=?",arrayOf(id)) }
    fun export(): String = JSONObject().put("format","miquella-cards").put("version",1).put("cards",JSONArray().apply {
        all().forEach { c -> put(JSONObject().put("id",c.id).put("hanzi",c.hanzi).put("pinyin",c.pinyin).put("english",c.english).put("notes",c.notes).put("original",c.original).put("due",c.due).put("interval",c.interval)) }
    }).toString(2)
    fun import(text: String): Int {
        require(text.length <= 20_000_000) { "Backup too large" }
        val root = JSONObject(text); require(root.getString("format")=="miquella-cards" && root.getInt("version")==1) { "Unsupported backup" }
        val array = root.getJSONArray("cards"); require(array.length()<=10000) { "Too many cards" }
        val seen = hashSetOf<String>()
        val list = (0 until array.length()).map { i ->
            val c=array.getJSONObject(i);val id=c.getString("id");require(id.length in 1..100 && seen.add(id)) { "Invalid card ID" }
            val interval=c.getInt("interval");require(interval in 0..36500)
            Card(id,c.getString("hanzi"),c.getString("pinyin"),c.getString("english"),c.getString("notes"),c.getString("original"),c.getLong("due"),interval)
        }
        val db=writableDatabase;db.beginTransaction()
        try { list.forEach { save(it) };db.setTransactionSuccessful() } finally { db.endTransaction() }
        return list.size
    }
}
