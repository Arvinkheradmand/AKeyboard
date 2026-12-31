package com.arvinkheradmand.akeyboard.keyboard

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.database.Cursor
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Disk-backed clipboard history.
 *
 * Text payloads are gzip-compressed in the app-private files directory. SQLite stores
 * only metadata and a short preview, so large clips are never kept in a long-lived
 * in-memory collection. Expiration is per entry, not per keyboard session.
 */
internal class ClipboardHistoryStore(context: Context) {
    data class Entry(
        val id: Long,
        val preview: String,
        val characterCount: Int,
        val rawBytes: Long,
        val compressedBytes: Long,
        val createdAt: Long,
        val expiresAt: Long
    )

    private val appContext = context.applicationContext
    private val directory = File(appContext.filesDir, "clipboard_history").apply { mkdirs() }
    private val helper = Database(appContext)

    @Synchronized
    fun save(text: String): Boolean {
        if (text.isEmpty()) return false
        val raw = text.toByteArray(Charsets.UTF_8)
        if (raw.size > MAX_ITEM_BYTES) return false
        cleanup()
        val digest = sha256(raw)
        val db = helper.writableDatabase
        val existing = db.query(TABLE, arrayOf("file_name"), "hash=?", arrayOf(digest), null, null, null)
        val existingFile = existing.use { if (it.moveToFirst()) it.getString(0) else null }

        val fileName = "clip_${UUID.randomUUID()}.gz"
        val target = File(directory, fileName)
        val temporary = File(directory, "tmp_${UUID.randomUUID()}")
        try {
            GZIPOutputStream(FileOutputStream(temporary)).use { it.write(raw) }
            val compressedBytes = temporary.length()
            if (compressedBytes > MAX_TOTAL_BYTES) { temporary.delete(); return false }
            if (!temporary.renameTo(target)) {
                temporary.copyTo(target, overwrite = true)
                temporary.delete()
            }
            val now = System.currentTimeMillis()
            val preview = text.take(PREVIEW_LENGTH).replace(Regex("\\s+"), " ")
            val values = ContentValues().apply {
                put("hash", digest)
                put("file_name", fileName)
                put("preview", preview)
                put("char_count", text.length)
                put("raw_bytes", raw.size.toLong())
                put("compressed_bytes", compressedBytes)
                put("created_at", now)
                put("expires_at", now + RETENTION_MS)
            }
            if (existingFile != null) {
                val updated = db.update(TABLE, values, "hash=?", arrayOf(digest))
                if (updated > 0) {
                    File(directory, existingFile).delete()
                    prune(db)
                    return true
                }
            }
            val id = db.insertOrThrow(TABLE, null, values)
            prune(db)
            return id > 0L
        } catch (_: Exception) {
            target.delete()
            temporary.delete()
            return false
        }
    }

    @Synchronized
    fun entries(query: String = ""): List<Entry> {
        cleanup()
        val db = helper.readableDatabase
        val candidates = ArrayList<Entry>()
        db.query(TABLE, COLUMNS, null, null, null, null, "created_at DESC, _id DESC", MAX_ENTRIES.toString()).use { cursor ->
            while (cursor.moveToNext()) candidates.add(cursor.toEntry())
        }
        if (query.isBlank()) return candidates
        return candidates.filter { entry ->
            entry.preview.contains(query, ignoreCase = true) || containsText(entry.id, query)
        }
    }

    @Synchronized
    fun read(id: Long): String? {
        val db = helper.readableDatabase
        val cursor = db.query(TABLE, arrayOf("file_name", "expires_at"), "_id=?",
            arrayOf(id.toString()), null, null, null, "1")
        val row = cursor.use {
            if (!it.moveToFirst()) null else it.getString(0) to it.getLong(1)
        } ?: return null
        if (row.second <= System.currentTimeMillis()) {
            delete(id)
            return null
        }
        val fileName = row.first
        return try {
            GZIPInputStream(FileInputStream(File(directory, fileName))).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            delete(id)
            null
        }
    }

    @Synchronized
    private fun containsText(id: Long, query: String): Boolean {
        if (query.isEmpty()) return true
        val db = helper.readableDatabase
        val cursor = db.query(TABLE, arrayOf("file_name", "expires_at"), "_id=?",
            arrayOf(id.toString()), null, null, null, "1")
        val row = cursor.use { if (it.moveToFirst()) it.getString(0) to it.getLong(1) else null } ?: return false
        if (row.second <= System.currentTimeMillis()) return false
        return try {
            GZIPInputStream(FileInputStream(File(directory, row.first))).bufferedReader(Charsets.UTF_8).use { reader ->
                val overlap = (query.length - 1).coerceAtLeast(0)
                val buffer = CharArray(8192)
                var carry = ""
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    val chunk = carry + String(buffer, 0, count)
                    if (chunk.contains(query, ignoreCase = true)) return@use true
                    carry = if (overlap == 0) "" else chunk.takeLast(overlap)
                }
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun delete(id: Long) {
        val db = helper.writableDatabase
        val cursor = db.query(TABLE, arrayOf("file_name"), "_id=?", arrayOf(id.toString()), null, null, null)
        cursor.use { if (it.moveToFirst()) File(directory, it.getString(0)).delete() }
        db.delete(TABLE, "_id=?", arrayOf(id.toString()))
    }

    @Synchronized
    fun clear() {
        helper.writableDatabase.delete(TABLE, null, null)
        directory.listFiles()?.forEach { it.delete() }
    }

    fun close() = helper.close()

    @Synchronized
    fun cleanup() {
        val db = helper.writableDatabase
        val now = System.currentTimeMillis()
        val expired = db.query(TABLE, arrayOf("_id", "file_name"), "expires_at<=?",
            arrayOf(now.toString()), null, null, null)
        val expiredFiles = ArrayList<String>()
        val expiredIds = ArrayList<String>()
        expired.use {
            while (it.moveToNext()) {
                expiredIds.add(it.getLong(0).toString())
                expiredFiles.add(it.getString(1))
            }
        }
        expiredFiles.forEach { File(directory, it).delete() }
        expiredIds.forEach { db.delete(TABLE, "_id=?", arrayOf(it)) }
        prune(db)
        directory.listFiles()?.filter { it.name.startsWith("tmp_") }?.forEach { it.delete() }
    }

    private fun prune(db: SQLiteDatabase) {
        var count = 0
        var bytes = 0L
        val cursor = db.query(TABLE, arrayOf("_id", "file_name", "compressed_bytes"),
            null, null, null, null, "created_at DESC, _id DESC")
        val removeIds = ArrayList<String>()
        val removeFiles = ArrayList<String>()
        cursor.use {
            while (it.moveToNext()) {
                val size = it.getLong(2)
                count++
                bytes += size
                if (count > MAX_ENTRIES || bytes > MAX_TOTAL_BYTES) {
                    removeIds.add(it.getLong(0).toString())
                    removeFiles.add(it.getString(1))
                    count--
                    bytes -= size
                }
            }
        }
        removeFiles.forEach { File(directory, it).delete() }
        removeIds.forEach { db.delete(TABLE, "_id=?", arrayOf(it)) }
    }

        private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun Cursor.toEntry() = Entry(
        getLong(0), getString(1), getInt(2), getLong(3), getLong(4), getLong(5), getLong(6)
    )

    private class Database(context: Context) : SQLiteOpenHelper(context, "clipboard_history.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """CREATE TABLE $TABLE (
                    _id INTEGER PRIMARY KEY AUTOINCREMENT,
                    hash TEXT NOT NULL UNIQUE,
                    file_name TEXT NOT NULL,
                    preview TEXT NOT NULL,
                    char_count INTEGER NOT NULL,
                    raw_bytes INTEGER NOT NULL,
                    compressed_bytes INTEGER NOT NULL,
                    created_at INTEGER NOT NULL,
                    expires_at INTEGER NOT NULL
                )""".trimIndent()
            )
            db.execSQL("CREATE INDEX clipboard_expiry_idx ON $TABLE(expires_at)")
            db.execSQL("CREATE INDEX clipboard_created_idx ON $TABLE(created_at DESC)")
        }
        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }

    companion object {
        private const val TABLE = "clips"
        private val COLUMNS = arrayOf("_id", "preview", "char_count", "raw_bytes", "compressed_bytes", "created_at", "expires_at")
        const val MAX_ENTRIES = 500
        const val MAX_ITEM_BYTES = 10L * 1024L * 1024L
        const val MAX_TOTAL_BYTES = 50L * 1024L * 1024L
        const val RETENTION_MS = 5L * 60L * 60L * 1000L
        private const val PREVIEW_LENGTH = 240
    }
}
