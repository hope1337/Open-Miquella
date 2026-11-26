package org.miquella.open

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.AtomicFile
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.util.UUID

/** Immutable content directories; only a small AtomicFile pointer changes after full validation. */
class Packs(context: Context) {
    private val root = File(context.noBackupFilesDir, "packs").apply { mkdirs() }
    fun current(kind: String): File? = runCatching {
        val key = AtomicFile(File(root, "$kind.active")).openRead().bufferedReader().use { it.readText() }
        require(key.matches(Regex("[a-f0-9]{64}")))
        File(root, key).takeIf { File(it, "manifest.json").isFile }
    }.getOrNull()
    fun manifest(kind: String): JSONObject? = current(kind)?.let { JSONObject(File(it, "manifest.json").readText()) }

    @Synchronized fun install(input: InputStream): String {
        val stage = File(root, "stage-${UUID.randomUUID()}").apply { mkdirs() }
        try {
            PackRules.extract(input, stage)
            return activate(stage)
        } finally { stage.deleteRecursively() }
    }
    private fun activate(stage: File): String {
        val file = File(stage, "manifest.json"); require(file.length() in 1..8_000_000) { "Missing manifest" }
        val m = JSONObject(file.readText())
        require(m.getString("format") == "miquella-pack" && m.getInt("version") == 1) { "Unsupported pack format" }
        val kind = m.getString("kind"); require(kind == "dictionary") { "Unsupported pack kind" }
        require(m.getString("id").matches(Regex("[a-z0-9][a-z0-9.-]{0,79}"))) { "Invalid pack ID" }
        require(m.getString("title").isNotBlank())
        val files = m.getJSONObject("files")
        require(files.length() in 1..19999)
        val expected = files.keys().asSequence().toSet()
        require(expected.all { it != "manifest.json" && PackRules.safeName(it) }) { "Invalid manifest path" }
        require(stage.walkTopDown().filter { it.isFile }.map { it.relativeTo(stage).invariantSeparatorsPath }.toSet() == expected + "manifest.json") { "Unlisted or missing files" }
        for (name in expected) {
            val spec = files.getJSONObject(name); val content = File(stage, name)
            require(content.length() == spec.getLong("bytes") && PackRules.sha(content) == spec.getString("sha256")) { "Checksum mismatch: $name" }
        }
        val sources = m.getJSONArray("sources"); require(sources.length() > 0) { "Source attribution is required" }
        for (i in 0 until sources.length()) {
            val s = sources.getJSONObject(i)
            for (key in listOf("name", "url", "license", "attribution")) require(s.getString(key).isNotBlank()) { "Missing provenance" }
        }
        if (kind == "dictionary") {
            require("lexicon.db" in expected) { "Missing dictionary database" }
            SQLiteDatabase.openDatabase(File(stage, "lexicon.db").path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                require(db.version == 1) { "Unsupported database schema" }
                db.rawQuery("PRAGMA quick_check", null).use { require(it.moveToFirst() && it.getString(0) == "ok") { "Corrupt database" } }
                db.rawQuery("SELECT id,hanzi,pinyin,zhuyin,meaning_moe,raw_json,meaning_en,pinyin_key,tone_key FROM entries LIMIT 1", null).use { require(it.moveToFirst()) { "Empty dictionary" } }
                db.rawQuery("SELECT count(*),count(DISTINCT id) FROM entries", null).use {
                    it.moveToFirst();require(it.getInt(0) in 1..600000 && it.getInt(0)==it.getInt(1) && it.getInt(0)==m.getInt("entries")) { "Entry count or unique-ID mismatch" }
                }
            }
        }
        val hash = PackRules.sha(file); val dest = File(root, hash)
        if (!dest.exists()) require(stage.renameTo(dest)) { "Cannot install pack" }
        val pointer = AtomicFile(File(root, "$kind.active")); val out = pointer.startWrite()
        try { out.write(hash.toByteArray()); pointer.finishWrite(out) } catch (e: Exception) { pointer.failWrite(out); throw e }
        return "Installed ${m.getString("title")}."
    }

}
