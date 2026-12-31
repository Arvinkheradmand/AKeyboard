package com.arvinkheradmand.akeyboard.models

import android.system.Os
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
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
    val percent: Int
        get() = ((downloadedBytes.coerceAtMost(totalBytes) * 100L) / totalBytes).toInt()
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

/**
 * Resumable HTTPS downloader with exact-size and SHA-256 verification.
 * The compressed archive is verified before decompression; the final file is atomically renamed
 * within the destination directory. Run this method on a worker thread.
 */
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

        try {
            download(model, partial, control, onProgress)
            if (partial.length() != model.expectedSizeBytes) {
                throw IllegalStateException("Downloaded size does not match the manifest")
            }
            val actualHash = sha256(partial)
            if (!actualHash.equals(model.sha256, ignoreCase = true)) {
                partial.delete()
                throw SecurityException("Model SHA-256 verification failed")
            }

            GZIPInputStream(BufferedInputStream(FileInputStream(partial))).use { input ->
                FileOutputStream(temporary).use { fileOutput ->
                    BufferedOutputStream(fileOutput).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            if (control.cancelled.get()) throw DownloadCancelledException()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                        }
                        output.flush()
                        fileOutput.fd.sync()
                    }
                }
            }
            if (!temporary.isFile || temporary.length() == 0L) {
                throw IllegalStateException("Decompressed model is empty")
            }
            Os.rename(temporary.absolutePath, installed.absolutePath)
            partial.delete()
            return installed
        } catch (error: Exception) {
            temporary.delete()
            if (control.cancelled.get()) partial.delete()
            throw error
        }
    }

    private fun download(
        model: ModelPackage,
        partial: File,
        control: DownloadControl,
        onProgress: (ModelDownloadProgress) -> Unit
    ) {
        var offset = if (partial.exists()) partial.length() else 0L
        if (offset > model.expectedSizeBytes) {
            partial.delete()
            offset = 0L
        }
        if (offset == model.expectedSizeBytes) {
            onProgress(ModelDownloadProgress(offset, model.expectedSizeBytes))
            return
        }

        val connection = (URL(model.downloadUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            requestMethod = "GET"
            setRequestProperty("Accept-Encoding", "identity")
            if (offset > 0L) setRequestProperty("Range", "bytes=$offset-")
        }
        try {
            val response = connection.responseCode
            val append = offset > 0L && response == HttpURLConnection.HTTP_PARTIAL
            if (response != HttpURLConnection.HTTP_OK && !append) {
                throw IllegalStateException("Model server returned HTTP $response")
            }
            if (!append) offset = 0L

            connection.inputStream.use { input ->
                FileOutputStream(partial, append).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var downloaded = offset
                    while (true) {
                        if (control.cancelled.get()) throw DownloadCancelledException()
                        if (control.paused.get()) throw DownloadPausedException()
                        val count = input.read(buffer)
                        if (count < 0) break
                        downloaded += count
                        if (downloaded > model.expectedSizeBytes) {
                            throw IllegalStateException("Server sent more bytes than declared")
                        }
                        output.write(buffer, 0, count)
                        onProgress(ModelDownloadProgress(downloaded, model.expectedSizeBytes))
                    }
                    output.flush()
                    output.fd.sync()
                }
            }
        } finally {
            connection.disconnect()
        }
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
}
