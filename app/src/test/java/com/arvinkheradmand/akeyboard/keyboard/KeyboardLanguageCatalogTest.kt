package com.arvinkheradmand.akeyboard.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLanguageCatalogTest {
    @Test fun exposesExactly75UniqueProfilesAndLayouts() {
        assertEquals(75, KeyboardLanguageCatalog.all.size)
        assertEquals(75, KeyboardLanguageCatalog.all.map { it.id }.toSet().size)
        assertEquals(75, KeyboardLanguageCatalog.all.map { it.layoutId }.toSet().size)
        assertTrue(KeyboardLanguageCatalog.all.all { it.nativeName.isNotBlank() && it.languageTag.isNotBlank() })
    }

    @Test fun resolvesPersianArabicAndJapaneseProfiles() {
        assertEquals("persian", KeyboardLanguageCatalog.find("fa")?.layoutId)
        assertEquals("arabic", KeyboardLanguageCatalog.find("ar")?.layoutId)
        assertEquals("jis", KeyboardLanguageCatalog.find("ja")?.layoutId)
    }

    @Test fun searchMatchesNativeNameTagAndLayout() {
        assertEquals("fa", KeyboardLanguageCatalog.search("فارسی").single().id)
        assertNotNull(KeyboardLanguageCatalog.search("ja").firstOrNull { it.id == "ja" })
        assertNotNull(KeyboardLanguageCatalog.search("qwerty").firstOrNull { it.id == "en" })
    }
}
