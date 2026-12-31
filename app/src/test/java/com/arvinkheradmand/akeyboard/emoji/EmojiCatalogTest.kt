package com.arvinkheradmand.akeyboard.emoji

import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiCatalogTest {
    @Test fun searchesPersianTerms() {
        assertTrue(EmojiCatalog.search("گربه", "fa").contains("🐱"))
    }

    @Test fun searchesArabicAndEnglishTerms() {
        assertTrue(EmojiCatalog.search("قلب", "ar").contains("❤️"))
        assertTrue(EmojiCatalog.search("coffee", "en").contains("☕"))
    }
}
