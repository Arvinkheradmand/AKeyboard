package com.arvinkheradmand.akeyboard.keyboard

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/** Offline suggestions and conservative correction. Typed content is never persisted. */
internal object TypingEngine {
    private val words = mapOf(
        "en" to ("about after again all also always and are because before best better book build " +
            "can change come could day different do each even every example find first for from get " +
            "give good great have hello help here home how I if in into is it just keep know learn " +
            "like little look love make many may me more most much my name near need new next night " +
            "not now of on one only open or other our out people place please right same say school " +
            "see she should show small some take tell than that the their them then there these they " +
            "thing think this time to today tomorrow too try two up use very want was way we well " +
            "what when where which who why will with word work world would write yes you your").split(" ").toSet(),
        "fa" to ("از با برای به تا در را که و این آن یک من تو او ما شما اگر اما چون زیرا هست است " +
            "بود باشد شود می کنم کنید کرد کرده کردن گفت رفت آمد خانه کتاب مدرسه دانشگاه امروز فردا " +
            "دیروز سلام ممنون لطفا دوست خانواده زندگی زمان کار خوب بهتر بیشتر کمتر خیلی همه مردم " +
            "ایران فارسی انگلیسی زبان صفحه کلید نوشتن نوشته تایپ متن پیام کلمه جمله درست برنامه گوشی").split(" ").toSet(),
        "ar" to ("من في على إلى عن أن إن كان كانت يكون هذا هذه ذلك التي الذي هو هي نحن هم أنا أنت " +
            "أنتم مع ما لا لم لن قد كل بعض عند بعد قبل بين هنا هناك كيف لماذا متى أين نعم مرحبا شكرا " +
            "رجاء كتاب بيت مدرسة جامعة اليوم غدا أمس جيد أفضل أكثر أقل جميل كبير صغير لغة عربية " +
            "إنجليزية لوحة مفاتيح كتابة نص رسالة كلمة جملة صديق عائلة").split(" ").toSet()
    )
    private val corrections = mapOf(
        "en" to mapOf("teh" to "the", "adn" to "and", "taht" to "that", "thier" to "their",
            "recieve" to "receive", "becuase" to "because", "dont" to "don't", "doesnt" to "doesn't"),
        "fa" to mapOf("ميخوام" to "می‌خواهم", "ميخواهم" to "می‌خواهم", "میخام" to "می‌خواهم"),
        "ar" to mapOf("هاذا" to "هذا", "اللغه" to "اللغة")
    )
    private val next = mapOf(
        "en" to mapOf("how" to listOf("are", "is", "do"), "thank" to listOf("you"), "good" to listOf("morning", "time")),
        "fa" to mapOf("سلام" to listOf("به", "دوست"), "من" to listOf("هم", "یک"), "خیلی" to listOf("خوب", "زیاد")),
        "ar" to mapOf("مرحبا" to listOf("بك", "كيف"), "شكرا" to listOf("لك"))
    )
    private fun lang(tag: String) = when {
        tag.startsWith("fa") -> "fa"
        tag.startsWith("ar") -> "ar"
        tag.startsWith("en") -> "en"
        else -> ""
    }
    private fun norm(value: String) = Normalizer.normalize(value, Normalizer.Form.NFC)
        .lowercase(Locale.ROOT).filterNot { it.isWhitespace() || it == '‌' || it == 'ـ' }

    fun suggestions(prefix: String, previous: String, languageTag: String): List<String> {
        val l = lang(languageTag)
        if (l.isEmpty()) return emptyList()
        if (prefix.isBlank()) return next[l]?.get(previous.trim()).orEmpty().take(3)
        val token = norm(prefix)
        val matches = words[l].orEmpty().filter { norm(it).startsWith(token) && !it.equals(prefix, true) }
            .sortedWith(compareBy<String> { abs(it.length - prefix.length) }.thenBy { it.length }).take(3)
        return (listOfNotNull(corrections[l]?.get(prefix.lowercase(Locale.ROOT))) + matches).distinct().take(3)
    }

    fun autocorrect(token: String, languageTag: String): String? =
        corrections[lang(languageTag)]?.get(token.lowercase(Locale.ROOT))

    fun swipeCandidate(trace: String, languageTag: String): String? {
        val l = lang(languageTag)
        if (l.isEmpty() || trace.length < 3) return null
        val target = norm(trace)
        return words[l].orEmpty().asSequence()
            .filter { it.length in (trace.length - 3).coerceAtLeast(2)..(trace.length + 3) }
            .map { word -> word to editDistance(norm(word), target) }
            .filter { (_, distance) -> distance <= maxOf(2, trace.length / 3) }
            .minByOrNull { (word, distance) -> distance * 10 + abs(word.length - trace.length) }
            ?.first
    }

    private fun editDistance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        for (i in a.indices) {
            val current = IntArray(b.length + 1)
            current[0] = i + 1
            for (j in b.indices) current[j + 1] = minOf(
                current[j] + 1, previous[j + 1] + 1,
                previous[j] + if (a[i] == b[j]) 0 else 1
            )
            previous = current
        }
        return previous[b.length]
    }
}