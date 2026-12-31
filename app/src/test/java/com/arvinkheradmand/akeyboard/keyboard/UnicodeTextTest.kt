package com.arvinkheradmand.akeyboard.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class UnicodeTextTest {
    @Test fun deletesOneAsciiCharacter() = assertEquals(1, UnicodeText.previousGraphemeLength("hello"))
    @Test fun deletesOnePersianCharacter() = assertEquals(1, UnicodeText.previousGraphemeLength("سلام"))
    @Test fun deletesCombiningMarkWithItsBase() = assertEquals(2, UnicodeText.previousGraphemeLength("e\u0301"))
    @Test fun deletesSupplementaryEmojiAsOneGrapheme() = assertEquals(2, UnicodeText.previousGraphemeLength("A😀"))
    @Test fun deletesSkinToneModifierWithEmoji() = assertEquals(4, UnicodeText.previousGraphemeLength("👍🏽"))
    @Test fun deletesRegionalIndicatorFlagPair() = assertEquals(4, UnicodeText.previousGraphemeLength("🇮🇷"))
    @Test fun deletesJoinedFamilySequence() = assertEquals(11, UnicodeText.previousGraphemeLength("👨‍👩‍👧‍👦"))
    @Test fun deletesKeycapSequence() = assertEquals(3, UnicodeText.previousGraphemeLength("1️⃣"))
    @Test fun handlesEmptyInput() {
        assertEquals(0, UnicodeText.previousGraphemeLength(""))
        assertEquals(0, UnicodeText.previousGraphemeLength(null))
    }
}
