package com.arvinkheradmand.akeyboard.keyboard

/**
 * Selectable language and layout profiles backed by the pinned FlorisBoard data.
 * The profile id is stable and is what preferences persist; languageTag is used
 * for locale-sensitive casing and optional speech-model lookup.
 */
internal data class KeyboardLanguageProfile(
    val id: String,
    val languageTag: String,
    val nativeName: String,
    val icon: String,
    val layoutId: String,
    val digits: String = "0123456789",
    val comma: String = ",",
    val question: String = "?",
    val spaceLabel: String = "space",
    val rtlOverride: Boolean? = null
)

internal object KeyboardLanguageCatalog {
    private fun p(
        id: String, tag: String, name: String, icon: String, layout: String,
        digits: String = "0123456789", comma: String = ",",
        question: String = "?", space: String = "space", rtl: Boolean? = null
    ) = KeyboardLanguageProfile(id, tag, name, icon, layout, digits, comma, question, space, rtl)

    // Exactly 75 real profiles. Layout variants remain separately selectable.
    val all: List<KeyboardLanguageProfile> = listOf(
        p("ar", "ar", "العربية", "🇸🇦", "arabic", "٠١٢٣٤٥٦٧٨٩", "،", "؟", "مسافة"),
        p("hy-alt", "hy", "Հայերեն · այլընտրանքային հնչյունական", "🇦🇲", "armenian_alt_phonetic"),
        p("hy-west", "hy", "Հայերեն · արևմտահայերեն", "🇦🇲", "western_armenian"),
        p("hy-east", "hy-AM", "Հայերեն · արևելահայերեն", "🇦🇲", "eastern_armenian"),
        p("az", "az", "Azərbaycan dili", "🇦🇿", "azerbaijani"),
        p("fr-azerty", "fr", "Français · AZERTY", "🇫🇷", "azerty"),
        p("bn", "bn", "বাংলা", "🇧🇩", "bengali_unijoy", "০১২৩৪৫৬৭৮৯", "،", "?", "স্পেস"),
        p("hi", "hi", "हिन्दी", "🇮🇳", "hindi_in", "०१२३४५६७८९", "،", "?", "स्पेस"),
        p("fr-bepo", "fr", "Français · BÉPO", "🇫🇷", "bepo"),
        p("de-bone", "de", "Deutsch · Bone", "🇩🇪", "bone"),
        p("bg-bds", "bg", "Български · БДС", "🇧🇬", "bulgarian_bds"),
        p("bg-phonetic", "bg", "Български · фонетична", "🇧🇬", "bulgarian_phonetic"),
        p("fr-ca", "fr-CA", "Français canadien", "🇨🇦", "canadian_french"),
        p("ca", "ca", "Català", "🌍", "catalan"),
        p("ca-accents", "ca", "Català · accents", "🏴", "catalan_accents"),
        p("en-colemak", "en", "English · Colemak", "🇬🇧", "colemak"),
        p("en-colemak-dh", "en", "English · Colemak-DH", "🇬🇧", "colemak_dh"),
        p("en-colemak-dhm", "en", "English · Colemak-DHm", "🇬🇧", "colemak_dhm"),
        p("da", "da", "Dansk", "🇩🇰", "danish"),
        p("en-diktor", "en", "English · Diktor", "🇬🇧", "diktor"),
        p("en-dvorak", "en", "English · Dvorak", "🇬🇧", "dvorak"),
        p("de-dvorak", "de", "Deutsch · Dvorak", "🇩🇪", "dvorak_de"),
        p("es-dvorak", "es", "Español · Dvorak", "🇪🇸", "dvorak_es"),
        p("sv-dvorak", "sv", "Svenska · Dvorak", "🇸🇪", "dvorak_se"),
        p("eo", "eo", "Esperanto", "🌍", "esperanto"),
        p("eo-hx", "eo", "Esperanto · ĥ", "🌍", "esperanto_with_hx"),
        p("et", "et", "Eesti", "🇪🇪", "estonian"),
        p("fo", "fo", "Føroyskt", "🇫🇴", "faroese"),
        p("ka", "ka", "ქართული", "🇬🇪", "georgian_standard"),
        p("de", "de", "Deutsch · QWERTZ", "🇩🇪", "german"),
        p("de-gboard", "de", "Deutsch · Gboard-Anordnung", "🇩🇪", "german2", rtl = false),
        p("el", "el", "Ελληνικά", "🇬🇷", "greek"),
        p("en-halmak", "en", "English · Halmak", "🇬🇧", "halmak"),
        p("he", "he", "עברית", "🇮🇱", "hebrew", "0123456789", ",", "?", "רווח"),
        p("hu", "hu", "Magyar", "🇭🇺", "hungarian"),
        p("is", "is", "Íslenska", "🇮🇸", "icelandic"),
        p("ig", "ig", "Asụsụ Igbo", "🇳🇬", "igbo"),
        p("id", "id", "Bahasa Indonesia", "🇮🇩", "indonesian"),
        p("ru", "ru", "Русский", "🇷🇺", "jcuken_russian"),
        p("uk", "uk", "Українська", "🇺🇦", "jcuken_ukrainian"),
        p("ja", "ja", "日本語 · JIS", "🇯🇵", "jis"),
        p("ko", "ko", "한국어 · 표준", "🇰🇷", "korean"),
        p("ko-phonetic", "ko", "한국어 · 음성식", "🇰🇷", "korean_phonetic"),
        p("ku", "ku", "کوردی · سۆرانی", "🟩", "kurdish", "٠١٢٣٤٥٦٧٨٩", "،", "؟", "بۆشایی"),
        p("ku-latn", "ku-Latn", "Kurdî · Kurmancî", "🟩", "kurdish_kurmanci"),
        p("ku-standard", "ku", "کوردی · ستاندارد", "🟩", "kurdish_standard", "٠١٢٣٤٥٦٧٨٩", "،", "؟", "بۆشایی"),
        p("en-nalmy", "en", "English · NALMY", "🇬🇧", "nalmy"),
        p("de-neo2", "de", "Deutsch · Neo2", "🇩🇪", "neo2"),
        p("nb", "nb", "Norsk", "🇳🇴", "norwegian"),
        p("fa", "fa", "فارسی", "🇮🇷", "persian", "۰۱۲۳۴۵۶۷۸۹", "،", "؟", "فاصله"),
        p("fa-2", "fa", "فارسی · چیدمان دوم", "🇮🇷", "persian2", "۰۱۲۳۴۵۶۷۸۹", "،", "؟", "فاصله"),
        p("fa-3", "fa", "فارسی · چیدمان سوم", "🇮🇷", "persian3", "۰۱۲۳۴۵۶۷۸۹", "،", "؟", "فاصله"),
        p("en", "en", "English · QWERTY", "🇬🇧", "qwerty"),
        p("de-qwertz", "de", "Deutsch · QWERTZ", "🇩🇪", "qwertz"),
        p("rue", "rue", "Русиньскый", "🌍", "rusyn"),
        p("rue-phonetic", "rue", "Русиньскый · фонетична", "🌍", "rusyn_us"),
        p("sr-cyrl", "sr-Cyrl", "Српски · ћирилица", "🇷🇸", "serbian_cyrillic"),
        p("sr-latn", "sr-Latn", "Srpski · latinica", "🇷🇸", "serbian_latin"),
        p("sl", "sl", "Slovenščina", "🇸🇮", "slovenian"),
        p("es", "es", "Español", "🇪🇸", "spanish"),
        p("sv-fi", "sv", "Svenska · suomi", "🇸🇪", "swedish_finnish"),
        p("fr-ch", "fr-CH", "Français · Suisse", "🇨🇭", "swiss_french"),
        p("de-ch", "de-CH", "Deutsch · Schweiz", "🇨🇭", "swiss_german"),
        p("it-ch", "it-CH", "Italiano · Svizzera", "🇨🇭", "swiss_italian"),
        p("ta", "ta", "தமிழ்", "🇮🇳", "tamil", "௦௧௨௩௪௫௬௭௮௯", "،", "?", "இடைவெளி"),
        p("th", "th", "ไทย · เกษมณี", "🇹🇭", "thai_kedmanee", "๐๑๒๓๔๕๖๗๘๙", ",", "?", "เว้นวรรค"),
        p("th-manoonchai", "th", "ไทย · มานูญชัย", "🇹🇭", "thai_manoonchai", "๐๑๒๓๔๕๖๗๘๙", ",", "?", "เว้นวรรค"),
        p("tr-f", "tr", "Türkçe · F", "🇹🇷", "turkish_f"),
        p("tr", "tr", "Türkçe · Q", "🇹🇷", "turkish_q"),
        p("udm", "udm", "Удмурт кыл · компакт", "🌍", "udmurt_compact"),
        p("udm-extended", "udm", "Удмурт кыл · расширенная", "🌍", "udmurt_extended"),
        p("ur", "ur", "اردو", "🇵🇰", "urdu_phonetic", "۰۱۲۳۴۵۶۷۸۹", "،", "؟", "خلا"),
        p("hoc", "hoc", "𑢹𑣗𑣁𑣜𑣁𑣊", "🌍", "warang_citi"),
        p("en-workman", "en", "English · Workman", "🇬🇧", "workman"),
        p("isv", "isv", "Меджусловјански", "🌍", "jcuken_interslavic")
    )

    init {
        require(all.size == 75) { "The language catalog must contain exactly 75 profiles." }
        require(all.map { it.id }.toSet().size == all.size) { "Duplicate language profile id." }
        require(all.map { it.layoutId }.toSet().size == all.size) { "Each profile must reference its own real layout." }
    }

    private val byId = all.associateBy { it.id }

    fun find(id: String): KeyboardLanguageProfile? = byId[id]

    fun search(query: String): List<KeyboardLanguageProfile> {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return all
        return all.filter { profile ->
            profile.nativeName.lowercase().contains(normalized) ||
                profile.id.lowercase().contains(normalized) ||
                profile.languageTag.lowercase().contains(normalized) ||
                profile.layoutId.lowercase().contains(normalized)
        }
    }
}
