package org.miquella.open

import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

object PackRules {
    const val MAX_BYTES = 1_500_000_000L
    fun safeName(name: String): Boolean = name.isNotEmpty() && name.length <= 240 &&
        !name.startsWith('/') && '\\' !in name && ':' !in name &&
        name.split('/').all { it.isNotEmpty() && it != "." && it != ".." && it.all { c -> c.isLetterOrDigit() || c in "-_.+" } }
    fun sha(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(65536)
            while (true) { val n = input.read(buffer); if (n < 0) break; digest.update(buffer, 0, n) }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
    // Only regular files are materialized, never ZIP symlinks. No caller-supplied destination.
    fun extract(input: InputStream, directory: File) {
        val seen = hashSetOf<String>(); var total = 0L
        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                require(!entry.isDirectory && safeName(entry.name)) { "Invalid archive path" }
                require(seen.add(entry.name) && seen.size <= 20000) { "Duplicate or excessive files" }
                val file = File(directory, entry.name)
                require(file.canonicalPath.startsWith(directory.canonicalPath + File.separator)) { "Invalid archive path" }
                file.parentFile!!.mkdirs()
                var size = 0L
                file.outputStream().use { output ->
                    val buffer = ByteArray(65536)
                    while (true) {
                        val n = zip.read(buffer); if (n < 0) break
                        size += n; total += n
                        require(total <= MAX_BYTES && size <= 600_000_000) { "Archive too large" }
                        if (entry.name == "manifest.json") require(size <= 8_000_000) { "Manifest too large" }
                        output.write(buffer, 0, n)
                    }
                }
            }
        }
        require(seen.isNotEmpty()) { "Empty archive" }
    }
}
