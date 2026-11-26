package org.miquella.open

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PackRulesTest {
    @Test fun rejectTraversalAndWindowsPaths() {
        listOf("../x","/x","C:/x","x\\y","a/../x","a//x","./x","a/").forEach { assertFalse(it,PackRules.safeName(it)) }
        assertTrue(PackRules.safeName("strokes/U+4E00.xml"))
    }
    @Test fun extractionDoesNotEscapeDestination() {
        val dir=Files.createTempDirectory("pack-test").toFile()
        try {
            val bytes=ByteArrayOutputStream().also { stream -> ZipOutputStream(stream).use { z -> z.putNextEntry(ZipEntry("../outside"));z.write(byteArrayOf(1));z.closeEntry() } }.toByteArray()
            try {PackRules.extract(ByteArrayInputStream(bytes),dir);fail("Traversal accepted")} catch(expected:IllegalArgumentException) {assertEquals(0,dir.listFiles()!!.size)}
        } finally {dir.deleteRecursively()}
    }
    @Test fun verifiesStreamingSha256() {
        val file=Files.createTempFile("sha-test","txt").toFile()
        try {file.writeText("abc");assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",PackRules.sha(file))} finally {file.delete()}
    }
    @Test fun retryAndLongerIntervals() {
        assertEquals(0,ReviewSchedule.interval(10,0))
        assertEquals(10,ReviewSchedule.interval(10,1))
        assertEquals(25,ReviewSchedule.interval(10,2))
        assertEquals(30,ReviewSchedule.interval(10,3))
        assertEquals(601000,ReviewSchedule.due(1000,0))
        assertTrue(ReviewSchedule.due(1000,4)>ReviewSchedule.due(1000,1))
    }
    @Test fun pinyinReadingsRemainDistinct() {
        assertEquals(Pinyin.keys("xué xí").tones,Pinyin.keys("xue2 xi2").tones)
        assertNotEquals(Pinyin.keys("hǎo chī").tones,Pinyin.keys("hào chī").tones)
        assertEquals("lv",Pinyin.keys("lü").plain)
    }
}
