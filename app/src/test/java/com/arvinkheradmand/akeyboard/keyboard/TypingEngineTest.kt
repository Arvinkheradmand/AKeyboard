package com.arvinkheradmand.akeyboard.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TypingEngineTest {
    @Test fun providesExplicitCorrectionsForSupportedLanguages() {
        assertEquals("the", TypingEngine.autocorrect("teh", "en"))
        assertEquals("می‌خواهم", TypingEngine.autocorrect("میخوام", "fa"))
        assertEquals("هذا", TypingEngine.autocorrect("هاذا", "ar"))
    }

    @Test fun avoidsAggressiveCorrectionOfUnknownLanguagesAndNames() {
        assertNull(TypingEngine.autocorrect("Arvin", "en"))
        assertNull(TypingEngine.autocorrect("bonjour", "fr"))
    }

    @Test fun returnsPrefixAndNextWordSuggestions() {
        assertTrue(TypingEngine.suggestions("hel", "", "en").contains("hello"))
        assertTrue(TypingEngine.suggestions("", "thank", "en").contains("you"))
    }

    @Test fun producesSwipeCandidateForSupportedDictionary() {
        assertEquals("hello", TypingEngine.swipeCandidate("helo", "en"))
    }
}
