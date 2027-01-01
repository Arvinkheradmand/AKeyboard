package com.arvinkheradmand.akeyboard.models

import android.system.Os
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.GZIPInputStream

data class ModelDownloadProgress(val downloadedBytes: Long, val totalBytes: Long) {
    val percent: Int get() = if (totalBytes <= 0L) 0 else
        ((downloadedBytes.coerceAtMost(totalBytes) * 100L) / totalBytes).toInt()
}

class DownloadControl {
    internal val paused = AtomicBoolean(false)
    internal val cancelled = AtomicBoolean(false)
    fun pause() { paused.set(true) }
    fun resume() { paused.set(false) }
    fun cancel() { cancelled.set(true); paused.set(false) }
}
class DownloadPausedException : Exception("Download paused")
class DownloadCancelledException : Exception("Download cancelled")

class ModelInstaller {
    fun downloadAndInstall(
        model: ModelPackage,
        directory: File,
        control: DownloadControl,
        onProgress: (ModelDownloadProgress) -> Unit
    ): File {
        require(directory.exists() || directory.mkdirs()) { "Cannot create model directory" }
        require(directory.isDirectory)
        val partial = File(directory, "${model.fileName}.part")
        val temporary = File(directory, "${model.installedFileName}.installing")
        val installed = File(directory, model.installedFileName)
        var completedDownload = false
        try {
            // Prefer a pinned archive hash. For Xet-backed Hugging Face objects the ETag
            // is not guaranteed to be the SHA-256 of the downloaded gzip bytes. When an
            // extracted-runtime hash is pinned, verify that after decompression instead.
            val expectedArchiveHash = model.sha256 ?: if (model.runtimeSha256 == null)
                remoteSha256(model.downloadUrl)
                    ?: throw SecurityException("The model host did not provide a verifiable SHA-256 checksum")
                else null

            download(model, partial, control, onProgress)
            completedDownload = true
            if (model.expectedSizeBytes != null && partial.length() != model.expectedSizeBytes)
                throw IllegalStateException("Downloaded size does not match the manifest")
            // The upstream SHA-256 describes the downloadable .gz artifact. Verify
            // it before decompression; hashing the extracted runtime file is wrong.
            // A stale partial from an older app version may be corrupt, so retry once
            // from byte zero before reporting an integrity failure.
            if (expectedArchiveHash != null && !sha256(partial).equals(expectedArchiveHash, ignoreCase = true)) {
                partial.delete()
                if (control.cancelled.get()) throw DownloadCancelledException()
                if (control.paused.get()) throw DownloadPausedException()
                download(model, partial, control, onProgress)
                if (model.expectedSizeBytes != null && partial.length() != model.expectedSizeBytes)
                    throw IllegalStateException("Downloaded size does not match the manifest")
                if (expectedArchiveHash != null && !sha256(partial).equals(expectedArchiveHash, ignoreCase = true)) {
                    partial.delete()
                    throw SecurityException("Downloaded archive SHA-256 verification failed after a clean retry")
                }
            }

            var expandedBytes = 0L
            GZIPInputStream(BufferedInputStream(FileInputStream(partial))).use { input ->
                FileOutputStream(temporary).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        if (control.cancelled.get()) throw DownloadCancelledException()
                        if (control.paused.get()) throw DownloadPausedException()
                        val count = input.read(buffer)
                        if (count < 0) break
                        expandedBytes += count
                        if (expandedBytes > MAX_EXPANDED_BYTES)
                            throw SecurityException("Model archive expands beyond the permitted size")
                        output.write(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            }
            if (!temporary.isFile || temporary.length() == 0L)
                throw IllegalStateException("Decompressed model is empty")
            model.runtimeSha256?.let { expected ->
                if (!sha256(temporary).equals(expected, ignoreCase = true)) {
                    throw SecurityException("Extracted runtime model SHA-256 verification failed")
                }
            }
            if (control.cancelled.get()) throw DownloadCancelledException()
            if (control.paused.get()) throw DownloadPausedException()
            Os.rename(temporary.absolutePath, installed.absolutePath)
            partial.delete()
            return installed
        } catch (error: Exception) {
            temporary.delete()
            // A completed archive that fails extraction or runtime verification is not resumable.
            if (control.cancelled.get() || (completedDownload && error !is DownloadPausedException)) partial.delete()
            throw error
        }
    }

    private fun download(
        model: ModelPackage,
        partial: File,
        control: DownloadControl,
        onProgress: (ModelDownloadProgress) -> Unit
    ) {
        var offset = partial.takeIf { it.isFile }?.length() ?: 0L
        if (model.expectedSizeBytes != null && offset > model.expectedSizeBytes) {
            partial.delete()
            offset = 0L
        }
        var restartUsed = false
        while (true) {
            if (control.cancelled.get()) throw DownloadCancelledException()
            if (control.paused.get()) throw DownloadPausedException()
            val connection = (URL(model.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 30_000
                readTimeout = 60_000
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "AKeyboard-Android/1.0")
                setRequestProperty("Accept", "application/octet-stream")
                setRequestProperty("Accept-Encoding", "identity")
                if (offset > 0L) setRequestProperty("Range", "bytes=$offset-")
            }
            try {
                val response = connection.responseCode
                if (response == 416 && offset > 0L && !restartUsed) {
                    partial.delete()
                    offset = 0L
                    restartUsed = true
                    continue
                }
                val append = offset > 0L && response == HttpURLConnection.HTTP_PARTIAL
                if (response != HttpURLConnection.HTTP_OK && !append) {
                    val detail = try {
                        (connection.errorStream ?: connection.inputStream).bufferedReader().use { it.readText().take(240) }
                    } catch (_: Exception) { connection.responseMessage.orEmpty() }
                    throw IllegalStateException("Model server returned HTTP $response: $detail")
                }
                if (append) {
                    val range = connection.getHeaderField("Content-Range").orEmpty()
                    if (!range.startsWith("bytes $offset-")) {
                        partial.delete()
                        offset = 0L
                        if (restartUsed) throw IllegalStateException("Server returned an invalid resume range")
                        restartUsed = true
                        continue
                    }
                } else {
                    offset = 0L
                }
                val responseLength = connection.getHeaderField("Content-Length")?.toLongOrNull() ?: -1L
                val rangeTotal = connection.getHeaderField("Content-Range")
                    ?.substringAfterLast('/')?.toLongOrNull()
                val total = model.expectedSizeBytes ?: rangeTotal
                    ?: if (responseLength > 0L) offset + responseLength else -1L
                connection.inputStream.use { input ->
                    FileOutputStream(partial, append).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var downloaded = offset
                        onProgress(ModelDownloadProgress(downloaded, total))
                        while (true) {
                            if (control.cancelled.get()) throw DownloadCancelledException()
                            if (control.paused.get()) throw DownloadPausedException()
                            val count = input.read(buffer)
                            if (count < 0) break
                            downloaded += count
                            if (total > 0L && downloaded > total)
                                throw IllegalStateException("Server sent more bytes than declared")
                            output.write(buffer, 0, count)
                            onProgress(ModelDownloadProgress(downloaded, total))
                        }
                        output.flush()
                        output.fd.sync()
                    }
                }
                if (total > 0L && partial.length() != total)
                    throw IllegalStateException("Download ended before all bytes arrived")
                return
            } finally {
                connection.disconnect()
            }
        }
    }

    fun remoteSizeBytes(url: String): Long? {
        val head = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Accept-Encoding", "identity")
        }
        try {
            if (head.responseCode in 200..299) {
                head.getHeaderField("Content-Length")?.toLongOrNull()?.takeIf { it > 0L }?.let { return it }
            }
        } finally { head.disconnect() }

        val probe = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Accept-Encoding", "identity")
            setRequestProperty("Range", "bytes=0-0")
        }
        return try {
            if (probe.responseCode == HttpURLConnection.HTTP_PARTIAL)
                probe.getHeaderField("Content-Range")?.substringAfterLast('/')?.toLongOrNull()?.takeIf { it > 0L }
            else probe.getHeaderField("Content-Length")?.toLongOrNull()?.takeIf { it > 0L }
        } finally {
            try { probe.inputStream.close() } catch (_: Exception) {}
            probe.disconnect()
        }
    }

    private fun remoteSha256(url: String): String? {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Accept-Encoding", "identity")
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            connection.getHeaderField("ETag")?.trim()?.removePrefix("W/")?.trim('"')
                ?.takeIf { it.matches(Regex("[a-fA-F0-9]{64}")) }
        } finally { connection.disconnect() }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(Locale.ROOT, it.toInt() and 0xff) }
    }

    companion object {
        private const val MAX_EXPANDED_BYTES = 2L * 1024L * 1024L * 1024L
    }
}
