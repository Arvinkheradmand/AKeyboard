package com.arvinkheradmand.akeyboard.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class UnicodeTextTest {
    @Test fun emptyInputDeletesNothing() {
        assertEquals(0, UnicodeText.previousGraphemeLength(""))
        assertEquals(0, UnicodeText.previousGraphemeLength(null))
    }

    @Test fun basicBmpCharacterDeletesOneCodeUnit() {
        assertEquals(1, UnicodeText.previousGraphemeLength("hello"))
    }

    @Test fun supplementaryEmojiDeletesSurrogatePair() {
        assertEquals(2, UnicodeText.previousGraphemeLength("hi😀"))
    }

    @Test fun emojiWithSkinToneDeletesAsOneCluster() {
        assertEquals(4, UnicodeText.previousGraphemeLength("👍🏽"))
    }

    @Test fun flagDeletesAsOnePair() {
        assertEquals(4, UnicodeText.previousGraphemeLength("🇮🇷"))
    }

    @Test fun keycapSequenceDeletesTogether() {
        assertEquals(3, UnicodeText.previousGraphemeLength("1️⃣"))
    }

    @Test fun joinedFamilyEmojiDeletesAsOneCluster() {
        assertEquals(11, UnicodeText.previousGraphemeLength("👨‍👩‍👧‍👦"))
    }

    @Test fun combiningAccentDeletesWithBaseCharacter() {
        assertEquals(2, UnicodeText.previousGraphemeLength("e\u0301"))
    }
}
