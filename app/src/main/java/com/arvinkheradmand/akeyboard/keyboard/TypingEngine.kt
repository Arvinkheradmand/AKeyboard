package com.arvinkheradmand.akeyboard.keyboard

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * Offline candidate ranker inspired by the public AOSP LatinIME/OpenBoard design:
 * dictionary frequency, edit distance, keyboard proximity and short n-gram context.
 * No typed text or personal dictionary is persisted by this engine.
 */
internal object TypingEngine {
    private val wordLists = mapOf(
        "en" to ("""
            the be to of and a in that have I it for not on with he as you do at this
            but his by from they we say her she or an will my one all would there their
            what so up out if about who get which go me when make can like time no just
            him know take people into year your good some could them see other than then
            now look only come its over think also back after use two how our work first
            well way even new want because any these give day most us is are was were
            hello help here home school book build code coding file text word words
            write read copy paste clipboard keyboard language program programming
            function class object return value variable string number boolean list map
            const let var import package public private protected override fun suspend
            async await try catch throw null true false this self super android context
            view activity service input editor cursor selection suggestion correction
            please thank thanks morning night today tomorrow again always never maybe
            right wrong better best small large long short different example question
            answer learn study system device phone computer application project
        """.trimIndent().lowercase().split(Regex("\\s+"))).distinct(),
        "fa" to ("""
            از با برای به تا در را که و این آن یک من تو او ما شما اگر اما چون زیرا هست
            است بود باشد شود می کنم کنید کرد کرده کردن گفت رفت آمد خانه کتاب مدرسه
            دانشگاه امروز فردا دیروز سلام ممنون لطفا دوست خانواده زندگی زمان کار خوب
            بهتر بیشتر کمتر خیلی همه مردم ایران فارسی انگلیسی زبان صفحه کلید نوشتن
            نوشته تایپ متن پیام کلمه جمله درست برنامه گوشی رایانه فایل کد برنامه نویسی
            پروژه تابع کلاس مقدار متغیر رشته عدد لیست نقشه بازگشت ورودی خروجی متن
            چگونه چرا چطور کجا چه کسی هر همه هیچ شاید باید میتوان توانستم میخواهم
            می‌خواهم می‌شود نمی‌شود انجام استفاده ساخت تغییر بررسی کامل دقیق سریع ساده
            عالی مهم جدید قدیمی مناسب درست اشتباه نیاز دارم داریم دارند بودم هستم هستیم
        """.trimIndent().split(Regex("\\s+"))).distinct(),
        "ar" to ("""
            من في على إلى عن أن إن كان كانت يكون هذا هذه ذلك التي الذي هو هي نحن هم أنا
            أنت أنتم مع ما لا لم لن قد كل بعض عند بعد قبل بين هنا هناك كيف لماذا متى أين
            نعم مرحبا شكرا رجاء كتاب بيت مدرسة جامعة اليوم غدا أمس جيد أفضل أكثر أقل جميل
            كبير صغير لغة عربية إنجليزية لوحة مفاتيح كتابة نص رسالة كلمة جملة صديق عائلة
            برنامج ملف رمز برمجة مشروع دالة فئة قيمة متغير سلسلة عدد قائمة خريطة
            كيف يمكن هذا صحيح خطأ جديد قديم سريع بسيط كامل مهم أريد نحتاج استخدام
        """.trimIndent().split(Regex("\\s+"))).distinct()
    )

    private val corrections = mapOf(
        "en" to mapOf(
            "teh" to "the", "adn" to "and", "taht" to "that", "thier" to "their",
            "recieve" to "receive", "becuase" to "because", "dont" to "don't",
            "doesnt" to "doesn't", "woudl" to "would", "wierd" to "weird",
            "definately" to "definitely", "seperate" to "separate", "occured" to "occurred"
        ),
        "fa" to mapOf(
            "ميخوام" to "می‌خواهم", "ميخواهم" to "می‌خواهم", "میخام" to "می‌خواهم",
            "میخوام" to "می‌خواهم", "نمیتونم" to "نمی‌توانم", "نمیشه" to "نمی‌شود",
            "مسعله" to "مسئله", "مسئله‌ای" to "مسئله‌ای"
        ),
        "ar" to mapOf("هاذا" to "هذا", "اللغه" to "اللغة", "الذى" to "الذي")
    )

    private val next = mapOf(
        "en" to mapOf(
            "how" to listOf("are", "is", "do"), "thank" to listOf("you"),
            "good" to listOf("morning", "time"), "i" to listOf("am", "will", "can"),
            "what" to listOf("is", "are", "do"), "see" to listOf("you"),
            "in" to listOf("the", "a", "my"), "have" to listOf("a", "to", "been")
        ),
        "fa" to mapOf(
            "سلام" to listOf("به", "دوست"), "من" to listOf("هم", "یک", "می‌خواهم"),
            "خیلی" to listOf("خوب", "زیاد"), "به" to listOf("من", "شما", "این"),
            "برای" to listOf("این", "من", "شما"), "می" to listOf("خواهم", "توانم")
        ),
        "ar" to mapOf(
            "مرحبا" to listOf("بك", "كيف"), "شكرا" to listOf("لك"),
            "أنا" to listOf("أريد", "بخير", "من"), "في" to listOf("هذا", "البيت", "المدرسة")
        )
    )

    private val codeWords = """
        const let var val fun class object return if else when for while do try catch
        throw import package public private protected internal override suspend async
        await null true false this self super new init constructor interface enum data
        sealed abstract static final void int long float double boolean string list map
        array set mutablelist hashmap json xml kotlin java android context activity view
        service intent editorinfo inputconnection manifest gradle dependency function
        callback listener state value result response request model repository database
        select insert update delete create read write open close start stop build run
    """.trimIndent().lowercase().split(Regex("\\s+")).distinct()

    private fun language(tag: String) = when {
        tag.startsWith("fa") -> "fa"
        tag.startsWith("ar") -> "ar"
        tag.startsWith("en") -> "en"
        else -> ""
    }

    private fun normalize(value: String) = Normalizer.normalize(value, Normalizer.Form.NFC)
        .lowercase(Locale.ROOT).filterNot { it.isWhitespace() || it == '\u200c' || it == 'ـ' }

    fun codeSuggestions(prefix: String): List<String> {
        if (prefix.isBlank()) return emptyList()
        return codeWords.asSequence()
            .filter { it.startsWith(prefix.lowercase(Locale.ROOT)) && !it.equals(prefix, true) }
            .take(3).toList()
    }

    fun suggestions(prefix: String, previous: String, languageTag: String): List<String> {
        val lang = language(languageTag)
        if (lang.isEmpty()) return emptyList()
        val dictionary = wordLists[lang].orEmpty()
        if (prefix.isBlank()) return next[lang]?.get(previous.trim().lowercase(Locale.ROOT)).orEmpty().take(3)

        val token = normalize(prefix)
        val correction = corrections[lang]?.get(prefix.lowercase(Locale.ROOT))
        val maxDistance = when {
            token.length < 4 -> 0
            token.length < 7 -> 1
            else -> 2
        }
        val candidates = dictionary.asSequence()
            .filter { it != prefix && normalize(it) != token }
            .map { word ->
                val candidate = normalize(word)
                val distance = optimalStringAlignmentDistance(token, candidate)
                val startsWith = candidate.startsWith(token)
                val prefixLength = commonPrefixLength(token, candidate)
                val proximity = keyboardProximityPenalty(token, candidate, lang)
                val frequencyRank = dictionary.indexOf(word).coerceAtLeast(0)
                val score = when {
                    startsWith -> -30 + abs(candidate.length - token.length) * 2 + frequencyRank / 18
                    else -> distance * 18 + abs(candidate.length - token.length) * 3 +
                        proximity * 2 - prefixLength * 2 + frequencyRank / 24
                }
                Candidate(word, score, distance, startsWith)
            }
            .filter { it.startsWith || it.distance in 1..maxDistance }
            .sortedBy { it.score }
            .take(6)
            .map { it.word }
            .toList()

        return (listOfNotNull(correction) + candidates).distinct().take(3)
    }

    fun autocorrect(token: String, languageTag: String): String? {
        if (token.length < 2) return null
        val lang = language(languageTag)
        val exact = corrections[lang]?.get(token.lowercase(Locale.ROOT))
        if (exact != null) return exact

        // Conservative fuzzy correction is limited to lowercase English words. Avoid
        // changing proper names, Persian/Arabic morphology, or already-known words.
        if (lang != "en" || token.length < 5 || token != token.lowercase(Locale.ROOT)) return null
        val normalized = normalize(token)
        val dictionary = wordLists[lang].orEmpty()
        if (dictionary.any { normalize(it) == normalized }) return null

        val ranked = dictionary.mapIndexedNotNull { index, word ->
            val candidate = normalize(word)
            val distance = optimalStringAlignmentDistance(normalized, candidate)
            if (distance != 1) null
            else {
                val proximity = keyboardProximityPenalty(normalized, candidate, lang)
                word to (proximity * 4 + index)
            }
        }.sortedBy { it.second }
        val best = ranked.firstOrNull() ?: return null
        val second = ranked.getOrNull(1)
        if (second != null && second.second - best.second < 6) return null
        return best.first
    }

    fun swipeCandidate(trace: String, languageTag: String): String? {
        val lang = language(languageTag)
        if (lang.isEmpty() || trace.length < 3) return null
        val target = normalize(trace)
        return wordLists[lang].orEmpty().asSequence()
            .filter { it.length in (trace.length - 3).coerceAtLeast(2)..(trace.length + 3) }
            .map { word ->
                val candidate = normalize(word)
                val distance = optimalStringAlignmentDistance(candidate, target)
                val preservesGestureOrder = isSubsequence(target, candidate)
                val score = distance * 10 +
                    if (preservesGestureOrder) candidate.length - target.length else 100 + abs(candidate.length - target.length)
                Triple(word, distance, score)
            }
            .filter { (_, distance, _) -> distance <= maxOf(2, trace.length / 3) }
            .minByOrNull { it.third }
            ?.first
    }

    /** Prefer words that preserve the order of every sampled swipe key. */
    private fun isSubsequence(trace: String, candidate: String): Boolean {
        var index = 0
        for (char in candidate) {
            if (index < trace.length && trace[index] == char) index++
        }
        return index == trace.length
    }

    private data class Candidate(val word: String, val score: Int, val distance: Int, val startsWith: Boolean)

    private fun commonPrefixLength(a: String, b: String): Int {
        var i = 0
        while (i < minOf(a.length, b.length) && a[i] == b[i]) i++
        return i
    }

    /** Optimal-string-alignment distance also recognises adjacent transposed letters. */
    private fun optimalStringAlignmentDistance(a: String, b: String): Int {
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + cost)
                }
            }
        }
        return d[a.length][b.length]
    }

    private fun keyboardProximityPenalty(a: String, b: String, lang: String): Int {
        if (lang != "en" || a.length != b.length) return 0
        val rows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
        var penalty = 0
        for (i in a.indices) {
            if (a[i] == b[i]) continue
            val pa = keyPosition(a[i], rows) ?: continue
            val pb = keyPosition(b[i], rows) ?: continue
            val distance = abs(pa.first - pb.first) + abs(pa.second - pb.second)
            penalty += distance.coerceAtMost(3)
        }
        return penalty
    }

    private fun keyPosition(char: Char, rows: List<String>): Pair<Int, Int>? {
        rows.forEachIndexed { row, value ->
            val column = value.indexOf(char)
            if (column >= 0) return row to column
        }
        return null
    }
}
