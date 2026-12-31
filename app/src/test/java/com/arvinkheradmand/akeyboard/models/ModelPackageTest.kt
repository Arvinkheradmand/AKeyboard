package com.arvinkheradmand.akeyboard.models

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelPackageTest {
    @Test fun stripsOnlyCompressionSuffix() {
        val model = ModelPackage(
            id = "fa",
            fileName = "fa.tzf.gz",
            downloadUrl = "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/fa.tzf.gz",
            sha256 = "a".repeat(64),
            languageCodes = listOf("fa")
        )
        assertEquals("fa.tzf", model.installedFileName)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonOfficialHost() {
        ModelPackage("bad", "model.tzf.gz", "https://example.invalid/model.tzf.gz",
            sha256 = "a".repeat(64), languageCodes = listOf("en"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPathTraversalFileName() {
        ModelPackage("bad", "../model.tzf.gz",
            "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/model.tzf.gz",
            sha256 = "a".repeat(64), languageCodes = listOf("en"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidChecksum() {
        ModelPackage("bad", "model.tzf.gz",
            "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/model.tzf.gz",
            sha256 = "not-a-checksum", languageCodes = listOf("en"))
    }
}
