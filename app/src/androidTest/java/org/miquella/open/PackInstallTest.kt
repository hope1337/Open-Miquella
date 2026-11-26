package org.miquella.open

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONObject
import org.json.JSONArray
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.ByteArrayOutputStream
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry
import org.junit.Assume.assumeTrue

@RunWith(AndroidJUnit4::class)
class PackInstallTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private fun testPack(corrupt:Boolean=false):ByteArray {
        val file=File(context.cacheDir,"fixture.db");file.delete()
        SQLiteDatabase.openOrCreateDatabase(file,null).use { db ->
            db.version=1
            db.execSQL("CREATE TABLE entries(id TEXT PRIMARY KEY,hanzi TEXT,pinyin TEXT,zhuyin TEXT,meaning_moe TEXT,raw_json TEXT,meaning_en TEXT,pinyin_key TEXT,tone_key TEXT)")
            db.execSQL("INSERT INTO entries VALUES('test-id','測試','cè shì','','Test source kept verbatim.','{}','','ceshi','ce4shi4')")
        }
        val spec=JSONObject().put("bytes",file.length()).put("sha256",if(corrupt) "0".repeat(64) else PackRules.sha(file))
        val source=JSONObject().put("name","Test fixture").put("url","https://example.org").put("license","CC0-1.0").put("attribution","Test authors")
        val m=JSONObject().put("format","miquella-pack").put("version",1).put("kind","dictionary").put("id","fixture").put("title","Test fixture").put("entries",1).put("files",JSONObject().put("lexicon.db",spec)).put("sources",JSONArray().put(source))
        val bytes=ByteArrayOutputStream()
        ZipOutputStream(bytes).use { z ->
            z.putNextEntry(ZipEntry("manifest.json"));z.write(m.toString().toByteArray());z.closeEntry()
            z.putNextEntry(ZipEntry("lexicon.db"));file.inputStream().use {it.copyTo(z)};z.closeEntry()
        }
        file.delete();return bytes.toByteArray()
    }
    @Test fun validImportSearchAndCorruptionRollback() {
        val packs=Packs(context)
        packs.install(testPack().inputStream())
        val active=packs.current("dictionary")!!.name
        assertEquals("測試",Dictionary(packs).search("ce4 shi4").single().hanzi)
        val cards=Cards(context)
        try {
            val count=cards.all().size
            cards.create(Entry("fixture","測試","cè shì","","Source",""),"Test","My notes")
            try {packs.install(testPack(true).inputStream());fail("Corruption accepted")} catch(expected:IllegalArgumentException) { }
            assertEquals(active,packs.current("dictionary")!!.name)
            assertEquals(count+1,cards.all().size)
            assertTrue(File(packs.current("dictionary"),"lexicon.db").isFile)
        } finally {cards.close()}
    }
    @Test fun failedBackupMergeRollsBackAllCards() {
        val cards=Cards(context)
        try {
            val before=cards.all().size
            val array=JSONArray()
            for((id,word) in listOf("new-import-1" to "測試","new-import-2" to "")) array.put(JSONObject().put("id",id).put("hanzi",word).put("pinyin","").put("english","").put("notes","").put("original","").put("due",0).put("interval",0))
            val backup=JSONObject().put("format","miquella-cards").put("version",1).put("cards",array)
            try {cards.import(backup.toString());fail("Invalid card accepted")} catch(expected:IllegalArgumentException) { }
            assertEquals(before,cards.all().size)
        } finally {cards.close()}
    }
    @Test fun realExternalDictionaryPack() {
        val args=InstrumentationRegistry.getArguments()
        val dictionaryPath=args.getString("dictionaryPack")
        assumeTrue("Supply local pack paths for full integration test",dictionaryPath!=null)
        val packs=Packs(context)
        File(dictionaryPath!!).inputStream().use {packs.install(it)}
        assertEquals(226632,packs.manifest("dictionary")!!.getInt("entries"))
        assertEquals(6063,File(packs.current("dictionary"),"strokes").listFiles()!!.size)
        val word=Dictionary(packs).search("學習").first {it.hanzi=="學習"}
        assertTrue(word.original.isNotBlank());assertEquals("",word.english)
        val strokes=loadStrokes(File(packs.current("dictionary"),"strokes/U+4E00.xml"))
        assertEquals(1,strokes.paths.size)
    }
}
