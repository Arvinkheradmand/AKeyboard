package com.arvinkheradmand.akeyboard.speech

/**
 * Thin JNI boundary to the pinned upstream TinyASR Rust engine.
 * Call every method from one serialized engine thread. Audio must be mono 16 kHz float PCM.
 * Model files passed here must already be verified and decompressed from the upstream .tzf.gz package.
 */
class TinyAsrNative {
    companion object {
        init {
            System.loadLibrary("akeyboard_speech")
        }

        @JvmStatic external fun nativeCreateModels(asrPath: String, vadPath: String): Long
        @JvmStatic external fun nativeLoadLanguageIdentifier(handle: Long, lidPath: String, vadPath: String): Long
        @JvmStatic external fun nativeDetectLanguage(handle: Long, audio: FloatArray, candidates: String): String?
        @JvmStatic external fun nativeUnloadLanguageIdentifier(handle: Long)
        @JvmStatic external fun nativeListLanguages(handle: Long): String?
        @JvmStatic external fun nativeStartSession(handle: Long, language: String): Long
        @JvmStatic external fun nativePushAudio(handle: Long, audio: FloatArray): String?
        @JvmStatic external fun nativeFinishSession(handle: Long): String?
        @JvmStatic external fun nativeDestroyModels(handle: Long)
    }
}
