package com.arvinkheradmand.akeyboard.keyboard

/**
 * Small, dependency-free extended-grapheme deletion helper for common emoji/text clusters.
 * The input is the text immediately before the cursor; the return value is UTF-16 code units.
 */
internal object UnicodeText {
    private const val ZWJ = 0x200D

    fun previousGraphemeLength(before: CharSequence?): Int {
        if (before.isNullOrEmpty()) return 0
        // Avoid String.codePoints(): it is not available on Android API 21-23.
        val source = before.toString()
        val collected = ArrayList<Int>(source.length)
        var offset = 0
        while (offset < source.length) {
            val codePoint = Character.codePointAt(source, offset)
            collected.add(codePoint)
            offset += Character.charCount(codePoint)
        }
        val codePoints = collected.toIntArray()
        if (codePoints.isEmpty()) return 0

        var start = codePoints.lastIndex
        while (start >= 0 && isExtend(codePoints[start])) start--

        // Walk backwards through joined emoji sequences: base + ZWJ + base (+ extenders).
        while (start > 0 && codePoints[start - 1] == ZWJ) {
            start -= 2
            while (start >= 0 && isExtend(codePoints[start])) start--
        }

        // Regional-indicator flags are pairs. Delete the complete final pair.
        if (start > 0 && isRegionalIndicator(codePoints[start]) &&
            isRegionalIndicator(codePoints[start - 1])) {
            start--
        }

        if (start < 0) return before.length
        var utf16Units = 0
        for (index in start..codePoints.lastIndex) {
            utf16Units += Character.charCount(codePoints[index])
        }
        return utf16Units
    }

    private fun isRegionalIndicator(codePoint: Int): Boolean =
        codePoint in 0x1F1E6..0x1F1FF

    private fun isExtend(codePoint: Int): Boolean {
        if (codePoint in 0x1F3FB..0x1F3FF) return true // Emoji skin-tone modifiers
        if (codePoint in 0xE0020..0xE007F) return true // Emoji tag sequences
        return when (Character.getType(codePoint)) {
            Character.NON_SPACING_MARK.toInt(),
            Character.COMBINING_SPACING_MARK.toInt(),
            Character.ENCLOSING_MARK.toInt(),
            Character.FORMAT.toInt() -> true
            else -> false
        }
    }
}
