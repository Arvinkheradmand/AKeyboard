package com.arvinkheradmand.akeyboard.speech

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * In-memory microphone pipeline for the local TinyASR engine.
 * All native model/session calls are serialized on one worker thread.
 * No audio is written to disk or sent over the network.
 */
class OfflineSpeechController(
    private val context: Context,
    private val listener: Listener
) {
    interface Listener {
        fun onState(message: String)
        fun onPartial(text: String)
        fun onFinal(text: String)
        fun onLanguagesAvailable(languageCodes: List<String>)
        fun onError(message: String)
    }

    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val stopRequested = AtomicBoolean(false)
    private val captureActive = AtomicBoolean(false)
    @Volatile private var recorder: AudioRecord? = null
    @Volatile private var nativeHandle: Long = 0L
    @Volatile private var languageIdentifierLoaded = false
    @Volatile private var closed = false

    fun loadModels(asrFile: File, vadFile: File, lidFile: File?, onLoaded: (Boolean) -> Unit) {
        worker.execute {
            if (closed) {
                post { onLoaded(false) }
                return@execute
            }
            try {
                if (!asrFile.isFile || !vadFile.isFile) {
                    throw IllegalStateException("Required verified model files are missing")
                }
                if (nativeHandle != 0L) {
                    TinyAsrNative.nativeDestroyModels(nativeHandle)
                    nativeHandle = 0L
                }
                nativeHandle = TinyAsrNative.nativeCreateModels(asrFile.absolutePath, vadFile.absolutePath)
                if (nativeHandle == 0L) throw IllegalStateException("TinyASR could not load the installed model")
                languageIdentifierLoaded = false
                val languageCodes = TinyAsrNative.nativeListLanguages(nativeHandle)
                    .orEmpty()
                    .split(',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                if (languageCodes.isEmpty()) throw IllegalStateException("The installed ASR pack exposes no language codes")
                if (lidFile != null) {
                    languageIdentifierLoaded = lidFile.isFile &&
                        TinyAsrNative.nativeLoadLanguageIdentifier(nativeHandle, lidFile.absolutePath, vadFile.absolutePath) != 0L
                }
                post { listener.onLanguagesAvailable(languageCodes) }
                post { onLoaded(true) }
            } catch (error: Exception) {
                if (nativeHandle != 0L) {
                    TinyAsrNative.nativeDestroyModels(nativeHandle)
                    nativeHandle = 0L
                }
                languageIdentifierLoaded = false
                post { listener.onError(error.message ?: "Unable to load offline speech models") }
                post { onLoaded(false) }
            } catch (error: LinkageError) {
                nativeHandle = 0L
                languageIdentifierLoaded = false
                post { listener.onError(error.message ?: "Native TinyASR library is unavailable") }
                post { onLoaded(false) }
            }
        }
    }

    /**
     * languageCode: one exact TinyASR language code, or null for TinyLID selection.
     * candidates: installed codes in the selected model pack; never pass a language list to TinyASR itself.
     */
    fun hasLanguageIdentifier(): Boolean = languageIdentifierLoaded
    fun isCapturing(): Boolean = captureActive.get()

    fun start(languageCode: String?, candidates: List<String>) {
        if (closed) return
        if (!hasMicrophonePermission()) {
            post { listener.onError("Microphone permission is required for offline dictation") }
            return
        }
        if (nativeHandle == 0L) {
            post { listener.onError("Download and install a verified speech model first") }
            return
        }
        if (languageCode == null && (!languageIdentifierLoaded || candidates.isEmpty())) {
            post { listener.onError("Automatic language selection is unavailable for the installed models") }
            return
        }
        if (languageCode != null && languageCode.isBlank()) return

        if (!captureActive.compareAndSet(false, true)) {
            post { listener.onError("A dictation session is already running") }
            return
        }
        stopRequested.set(false)
        try {
            worker.execute {
                if (closed || stopRequested.get()) {
                    captureActive.set(false)
                    return@execute
                }
                runCapture(languageCode, candidates)
            }
        } catch (error: RuntimeException) {
            captureActive.set(false)
            post { listener.onError(error.message ?: "Unable to start dictation") }
        }
    }

    fun stop() {
        stopRequested.set(true)
        try {
            recorder?.stop()
        } catch (_: IllegalStateException) {
        }
    }

    fun close() {
        if (closed) return
        closed = true
        stop()
        worker.execute {
            if (nativeHandle != 0L) {
                TinyAsrNative.nativeDestroyModels(nativeHandle)
                nativeHandle = 0L
            }
            worker.shutdown()
        }
    }

    private fun runCapture(languageCode: String?, candidates: List<String>) {
        var record: AudioRecord? = null
        var sessionStarted = false
        try {
            val sampleRate = 16_000
            val minimum = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minimum <= 0) throw IllegalStateException("This device cannot initialize 16 kHz microphone capture")
            val bufferSize = maxOf(minimum, sampleRate / 5 * 2)
            // Permission may be revoked after start() queues work on the capture thread.
            // Re-check immediately before touching the microphone device.
            if (android.os.Build.VERSION.SDK_INT >= 23 &&
                context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                throw SecurityException("Microphone permission was revoked before capture started")
            }
            val audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
            record = audioRecord
            if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                throw IllegalStateException("Microphone initialization failed")
            }
            recorder = audioRecord
            audioRecord.startRecording()
            post { listener.onState("Listening offline") }

            val shorts = ShortArray(3_200) // 200 ms at 16 kHz
            val preRoll = FloatArray(5 * sampleRate)
            var preRollSize = 0
            var selectedLanguage = languageCode

            while (!stopRequested.get()) {
                val count = audioRecord.read(shorts, 0, shorts.size)
                if (count < 0) {
                    if (stopRequested.get()) break
                    throw IllegalStateException("Microphone read failed: $count")
                }
                if (count == 0) continue
                val chunk = FloatArray(count) { index -> shorts[index] / 32768.0f }

                if (selectedLanguage == null) {
                    val copyCount = minOf(count, preRoll.size - preRollSize)
                    System.arraycopy(chunk, 0, preRoll, preRollSize, copyCount)
                    preRollSize += copyCount
                    if (preRollSize < preRoll.size) continue

                    val detectedLanguage = TinyAsrNative.nativeDetectLanguage(
                        nativeHandle,
                        preRoll,
                        candidates.joinToString(",")
                    )?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException("TinyLID could not identify a supported language")
                    selectedLanguage = detectedLanguage
                    post { listener.onState("Detected language: $detectedLanguage") }
                    if (TinyAsrNative.nativeStartSession(nativeHandle, detectedLanguage) == 0L) {
                        throw IllegalStateException("TinyASR could not start the selected language session")
                    }
                    sessionStarted = true
                    val preview = TinyAsrNative.nativePushAudio(nativeHandle, preRoll)
                    if (!preview.isNullOrBlank()) post { listener.onPartial(preview) }
                } else {
                    if (!sessionStarted) {
                        val fixedLanguage = selectedLanguage
                            ?: throw IllegalStateException("No recognition language was selected")
                        if (TinyAsrNative.nativeStartSession(nativeHandle, fixedLanguage) == 0L) {
                            throw IllegalStateException("TinyASR could not start the selected language session")
                        }
                        sessionStarted = true
                    }
                    val preview = TinyAsrNative.nativePushAudio(nativeHandle, chunk)
                    if (!preview.isNullOrBlank()) post { listener.onPartial(preview) }
                }
            }

            if (sessionStarted) {
                val finalText = TinyAsrNative.nativeFinishSession(nativeHandle).orEmpty()
                post { listener.onFinal(finalText) }
            } else if (languageCode == null && stopRequested.get() && preRollSize < preRoll.size) {
                post { listener.onError("Automatic language detection needs a little more speech") }
            }
        } catch (error: Exception) {
            post { listener.onError(error.message ?: "Offline speech recognition failed") }
        } finally {
            try {
                record?.stop()
            } catch (_: IllegalStateException) {
            }
            record?.release()
            recorder = null
            captureActive.set(false)
            post { listener.onState("Dictation stopped") }
        }
    }

    private fun hasMicrophonePermission(): Boolean =
        android.os.Build.VERSION.SDK_INT < 23 ||
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun post(action: () -> Unit) {
        main.post(action)
    }
}
