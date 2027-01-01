package com.arvinkheradmand.akeyboard.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TinyAsrCatalogTest {
    @Test fun exposesAllGroupedRuntimePacks() {
        assertEquals(38, TinyAsrCatalog.speechPacks.size)
        assertTrue(TinyAsrCatalog.speechPacks.all {
            it.fileName.endsWith(".tzf.gz") &&
                it.runtimeSha256?.matches(Regex("[a-f0-9]{64}")) == true &&
                it.languageCodes.isNotEmpty()
        })
    }

    @Test fun choosesInitialKeyboardLanguagePacks() {
        assertEquals("fa", TinyAsrCatalog.packForLanguage("fa")?.id)
        assertEquals("ar", TinyAsrCatalog.packForLanguage("ar")?.id)
        assertEquals("en-es-it-pt", TinyAsrCatalog.packForLanguage("en")?.id)
    }

    @Test fun exposesSharedAssets() {
        assertNotNull(TinyAsrCatalog.sharedAssets.firstOrNull { it.id == "vad" })
        assertNotNull(TinyAsrCatalog.sharedAssets.firstOrNull { it.id == "tinylid" })
    }
}
