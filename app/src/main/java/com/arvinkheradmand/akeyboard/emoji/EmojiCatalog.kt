package com.arvinkheradmand.akeyboard.emoji

import android.content.Context
import org.json.JSONObject
import java.util.Locale

data class EmojiCategory(
    val label: String,
    val icon: String,
    val emojis: List<String>
)

/**
 * Unicode emoji sequences and localized names are loaded from the pinned CLDR
 * annotation dataset. Every entry is kept as a complete Unicode string, so
 * flags, keycaps, variation selectors, modifiers and ZWJ sequences stay intact.
 */
object EmojiCatalog {
    private val lock = Any()
    @Volatile private var initialized = false
    private val localizedAnnotations = HashMap<String, Map<String, String>>()

    private val curated = listOf(
        EmojiCategory("Recent", "🕘", listOf("😀", "😂", "🥰", "❤️", "👍", "🙏", "🔥", "🎉")),
        EmojiCategory("Smileys", "😀", listOf(
            "😀","😃","😄","😁","😆","😅","😂","🤣","🥲","☺️","😊","😇","🙂","🙃","😉","😌",
            "😍","🥰","😘","😗","😙","😚","😋","😛","😝","😜","🤪","🤨","🧐","🤓","😎","🥸",
            "🤩","🥳","🙂‍↔️","🙂‍↕️","😏","😒","😞","😔","😟","😕","🙁","☹️","😣","😖","😫",
            "😩","🥺","😢","😭","😤","😠","😡","🤬","🤯","😳","🥵","🥶","😱","😨","😰","😥",
            "😓","🫣","🤗","🫡","🤔","🫢","🤭","🤫","🤥","😶","😶‍🌫️","😐","😑","😬","🫠","🙄",
            "😯","😦","😧","😮","😲","🥱","😴","🤤","😪","😵","😵‍💫","🫥","🤐","🥴","🤢","🤮",
            "🤧","😷","🤒","🤕","🤑","🤠","😈","👿","👹","👺","💀","☠️","👻","👽","👾","🤖","💩"
        )),
        EmojiCategory("People", "👋", listOf(
            "👋","🤚","🖐️","✋","🖖","🫱","🫲","🫳","🫴","👌","🤌","🤏","✌️","🤞","🫰","🤟",
            "🤘","🤙","👈","👉","👆","🖕","👇","☝️","👍","👎","✊","👊","🤛","🤜","👏","🙌",
            "👐","🤲","🙏","💅","🤳","💪","🦾","🦿","🦵","🦶","👂","🦻","👃","🧠","🫀","🫁",
            "🦷","🦴","👀","👁️","👅","👄","💋","👶","🧒","👦","👧","🧑","👨","👩","🧓","👴","👵",
            "🙍","🙎","🙅","🙆","💁","🙋","🧏","🙇","🤦","🤷","🧑‍⚕️","👩‍⚕️","👨‍⚕️",
            "🧑‍🎓","👩‍🎓","👨‍🎓","🧑‍🏫","👩‍🏫","👨‍🏫","🧑‍⚖️","👩‍⚖️","👨‍⚖️",
            "🧑‍🌾","👩‍🌾","👨‍🌾","🧑‍🍳","👩‍🍳","👨‍🍳","🧑‍🔧","👩‍🔧","👨‍🔧",
            "🧑‍💻","👩‍💻","👨‍💻","🧑‍🚀","👩‍🚀","👨‍🚀","🧑‍🚒","👩‍🚒","👨‍🚒",
            "👨‍👩‍👧‍👦","👨‍👩‍👦","👩‍👩‍👧‍👦","👨‍👨‍👧‍👦","👩‍👧","👨‍👦","🧑‍🤝‍🧑",
            "👫","👬","👭","💏","💑","👰","🤵","🤱","🫄","🫃","🫅"
        )),
        EmojiCategory("Animals", "🐻", listOf(
            "🐵","🐒","🦍","🦧","🐶","🐕","🦮","🐕‍🦺","🐩","🐺","🦊","🦝","🐱","🐈","🐈‍⬛","🦁",
            "🐯","🐅","🐆","🐴","🫎","🫏","🐎","🦄","🦓","🦌","🦬","🐮","🐂","🐃","🐄","🐷",
            "🐖","🐗","🐽","🐏","🐑","🐐","🐪","🐫","🦙","🦒","🐘","🦣","🦏","🦛","🐭","🐁",
            "🐀","🐹","🐰","🐇","🐿️","🦫","🦔","🦇","🐻","🐻‍❄️","🐨","🐼","🦥","🦦","🦨","🦘",
            "🦡","🐾","🦃","🐔","🐓","🐣","🐤","🐥","🐦","🐧","🕊️","🦅","🦆","🦢","🦉","🦤",
            "🪶","🦩","🦚","🦜","🪽","🐸","🐊","🐢","🦎","🐍","🐲","🐉","🦕","🦖","🐳","🐋",
            "🐬","🦭","🐟","🐠","🐡","🦈","🐙","🪼","🦀","🦞","🦐","🦑","🦪","🐌","🦋","🐛",
            "🐜","🐝","🪲","🐞","🦗","🪳","🕷️","🕸️","🦂","🦟","🪰","🪱","🦠","🌵","🌲","🌳",
            "🌴","🌱","🌿","☘️","🍀","🎍","🪴","🎋","🍃","🍂","🍁","🍄","🌾","💐","🌷","🌹",
            "🥀","🪻","🪷","🌺","🌸","🌼","🌻"
        )),
        EmojiCategory("Food", "🍎", listOf(
            "🍇","🍈","🍉","🍊","🍋","🍋‍🟩","🍌","🍍","🥭","🍎","🍏","🍐","🍑","🍒","🍓","🫐",
            "🥝","🍅","🫒","🥥","🥑","🍆","🥔","🥕","🌽","🌶️","🫑","🥒","🥬","🥦","🧄","🧅",
            "🥜","🫘","🌰","🫚","🫛","🥐","🥯","🍞","🥖","🥨","🧀","🥚","🍳","🧈","🥞","🧇",
            "🥓","🥩","🍗","🍖","🌭","🍔","🍟","🍕","🫓","🥪","🥙","🧆","🌮","🌯","🫔","🥗",
            "🥘","🫕","🥫","🍝","🍜","🍲","🍛","🍣","🍱","🥟","🍤","🍙","🍚","🍘","🍥","🥠",
            "🥮","🍢","🍡","🍧","🍨","🍦","🥧","🧁","🍰","🎂","🍮","🍭","🍬","🍫","🍿","🍩",
            "🍪","🥛","🍼","☕","🫖","🍵","🧃","🥤","🧋","🍶","🍺","🍻","🥂","🍷","🥃","🍸",
            "🍹","🧉","🍾","🧊","🥄","🍴","🍽️","🥣","🥡","🥢","🧂"
        )),
        EmojiCategory("Travel", "🚗", listOf(
            "🚗","🚕","🚙","🚌","🚎","🏎️","🚓","🚑","🚒","🚐","🛻","🚚","🚛","🚜","🛵","🏍️",
            "🛺","🚲","🛴","🛹","🛼","🚏","🛣️","🛤️","🛢️","⛽","🛞","🚨","🚥","🚦","🛑","🚧",
            "⚓","🛟","⛵","🛶","🚤","🛳️","⛴️","🛥️","🚢","✈️","🛩️","🛫","🛬","🪂","💺","🚁",
            "🚟","🚠","🚡","🛰️","🚀","🛸","🌍","🌎","🌏","🌐","🗺️","🧭","🏔️","⛰️","🌋","🗻",
            "🏕️","🏖️","🏜️","🏝️","🏞️","🏟️","🏛️","🏗️","🧱","🪨","🪵","🛖","🏘️","🏚️","🏠","🏡",
            "🏢","🏣","🏤","🏥","🏦","🏨","🏩","🏪","🏫","🏬","🏭","🏯","🏰","💒","🗼","🗽",
            "⛪","🕌","🛕","🕍","⛩️","🕋","⛲","⛺","🌁","🌃","🏙️","🌄","🌅","🌆","🌇","🌉",
            "♨️","🎠","🛝","🎡","🎢","💈","🎪"
        )),
        EmojiCategory("Activities", "⚽", listOf(
            "⚽","🏀","🏈","⚾","🥎","🎾","🏐","🏉","🥏","🎱","🪀","🏓","🏸","🏒","🏑","🥍",
            "🏏","🪃","🥅","⛳","🪁","🎣","🤿","🥊","🥋","🎽","🛹","🛼","🛷","⛸️","🥌","🎿",
            "⛷️","🏂","🪂","🏋️","🤼","🤸","⛹️","🤺","🤾","🏌️","🏇","🧘","🏄","🏊","🚣",
            "🧗","🚵","🚴","🏆","🥇","🥈","🥉","🏅","🎖️","🏵️","🎗️","🎫","🎟️","🎪","🤹","🎭",
            "🩰","🎨","🎬","🎤","🎧","🎼","🎹","🥁","🪘","🎷","🎺","🪗","🎸","🪕","🎻","🪇",
            "🎲","♟️","🎯","🎳","🎮","🕹️","🧩","🪅","🪩","🎴","🃏","🀄","🎊","🎉","🎈","🎁",
            "🎀","🎄","🎃","🎑","🧧","🎆","🎇","✨","🎍","🎋"
        )),
        EmojiCategory("Objects", "💡", listOf(
            "⌚","📱","📲","💻","⌨️","🖥️","🖨️","🖱️","🖲️","🕹️","🗜️","💽","💾","💿","📀","📼",
            "📷","📸","📹","🎥","📽️","🎞️","📞","☎️","📟","📠","📺","📻","🎙️","🎚️","🎛️","🧭",
            "⏱️","⏲️","⏰","🕰️","⌛","⏳","📡","🔋","🪫","🔌","💡","🔦","🕯️","🪔","🧯",
            "💸","💵","💴","💶","💷","🪙","💰","💳","🧾","💎","⚖️","🪜","🧰","🪛","🔧","🔨",
            "⚒️","🛠️","⛏️","🪚","🔩","⚙️","🪤","🧱","⛓️","🧲","🛡️","🔑","🗝️","🔒","🔓",
            "🔏","🔐","🔍","🔎","🕳️","🪞","🪟","🛏️","🛋️","🪑","🚪","🪠","🚽","🪥","🧴",
            "🧷","🧹","🧺","🧻","🪣","🧼","🫧","🪒","🧽","🛒","⚰️","🪦","⚱️","🧿","🪬",
            "🗿","🪧","🪪","📦","📫","📪","📬","📭","📮","🗳️","✉️","📩","📨","📧","💌",
            "📥","📤","📯","📜","📃","📄","📑","📊","📈","📉","🗒️","🗓️","📆","📅","🗑️",
            "📇","🗃️","🗂️","📁","📂","🗄️","📋","📌","📍","✂️","🖇️","📎","🖊️","🖋️","✒️",
            "🖌️","🖍️","📝","✏️","🔖","📚","📖","📒","📓","📔","📕","📗","📘","📙","🔗",
            "🧮","📐","📏","🧪","🧫","🧬","🔬","🔭","💉","🩹","🩺","🩻","🩼","🩸","💊","🧸",
            "🪆","🪄"
        )),
        EmojiCategory("Symbols", "❤️", listOf(
            "❤️","🩷","🧡","💛","💚","💙","🩵","💜","🤎","🖤","🩶","🤍","💔","❤️‍🔥","❤️‍🩹","❣️",
            "💕","💞","💓","💗","💖","💘","💝","💟","☮️","✝️","☪️","🕉️","☸️","✡️","🔯","🕎",
            "☯️","☦️","🛐","⛎","♈","♉","♊","♋","♌","♍","♎","♏","♐","♑","♒","♓",
            "🆔","⚛️","🉑","☢️","☣️","📴","📳","🈶","🈚","🈸","🈺","🈷️","✴️","🆚","💮","🉐",
            "㊙️","㊗️","🈴","🈵","🈹","🈲","🅰️","🅱️","🆎","🆑","🅾️","🆘","❌","⭕","🛑","⛔",
            "📛","🚫","💯","💢","♨️","🚷","🚯","🚳","🚱","🔞","📵","🚭","❗","❕","❓","❔",
            "‼️","⁉️","🔅","🔆","〽️","⚠️","🚸","🔱","⚜️","🔰","♻️","✅","🈯","💹","❇️","✳️",
            "❎","🌐","💠","Ⓜ️","🌀","💤","🏧","🚾","♿","🅿️","🛗","🈳","🈂️","🛂","🛃","🛄",
            "🛅","🚹","🚺","🚻","🚼","🚮","🎦","📶","🈁","🔣","ℹ️","🔤","🔡","🔠","🆖","🆗",
            "🆙","🆒","🆕","🆓","🔟","🔢","#️⃣","*️⃣","0️⃣","1️⃣","2️⃣","3️⃣","4️⃣","5️⃣","6️⃣","7️⃣",
            "8️⃣","9️⃣","🔴","🟠","🟡","🟢","🔵","🟣","🟤","⚫","⚪","🟥","🟧","🟨","🟩","🟦",
            "🟪","🟫","⬛","⬜","◼️","◻️","◾","◽","▪️","▫️","🔶","🔷","🔸","🔹","🔺","🔻",
            "💬","🗨️","🗯️","💭","🗣️","👁️‍🗨️"
        )),
        EmojiCategory("Flags", "🏳️", listOf(
            "🏳️","🏴","🏁","🚩","🏳️‍🌈","🏳️‍⚧️","🏴‍☠️","🇺🇸","🇬🇧","🇨🇦","🇦🇺","🇳🇿","🇮🇪","🇫🇷","🇩🇪","🇪🇸",
            "🇮🇹","🇵🇹","🇳🇱","🇧🇪","🇨🇭","🇦🇹","🇸🇪","🇳🇴","🇩🇰","🇫🇮","🇮🇸","🇵🇱","🇺🇦","🇷🇺","🇹🇷","🇬🇷",
            "🇯🇵","🇨🇳","🇰🇷","🇮🇳","🇵🇰","🇧🇩","🇱🇰","🇳🇵","🇮🇷","🇦🇫","🇮🇶","🇸🇦","🇦🇪","🇶🇦","🇰🇼","🇴🇲",
            "🇧🇭","🇾🇪","🇮🇱","🇵🇸","🇯🇴","🇱🇧","🇸🇾","🇪🇬","🇲🇦","🇩🇿","🇹🇳","🇱🇾","🇸🇩","🇪🇹","🇰🇪","🇳🇬",
            "🇿🇦","🇬🇭","🇨🇮","🇨🇲","🇸🇳","🇧🇷","🇦🇷","🇨🇱","🇨🇴","🇵🇪","🇻🇪","🇲🇽","🇨🇺","🇯🇲","🇭🇹","🇩🇴",
            "🇹🇭","🇻🇳","🇵🇭","🇮🇩","🇲🇾","🇸🇬","🇹🇼","🇭🇰","🇲🇳","🇰🇿","🇺🇿","🇬🇪","🇦🇲","🇦🇿","🇧🇾","🇱🇹",
            "🇱🇻","🇪🇪","🇷🇴","🇧🇬","🇭🇷","🇷🇸","🇸🇮","🇸🇰","🇨🇿","🇭🇺","🇲🇹","🇨🇾","🇱🇺","🇲🇨","🇦🇩","🇸🇲"
        ))
    )

    @Volatile private var categoriesSnapshot: List<EmojiCategory> = curated
    val categories: List<EmojiCategory> get() = categoriesSnapshot
    private val knownEmoji = HashSet<String>()

    private val fallbackSearchTerms = mapOf(
        "fa" to mapOf("گربه" to listOf("🐱", "🐈", "🐈‍⬛"), "قلب" to listOf("❤️", "🩷", "💙", "💜"), "قهوه" to listOf("☕", "🫘"), "خنده" to listOf("😂", "🤣", "😄"), "پرچم" to listOf("🏳️", "🇮🇷")),
        "ar" to mapOf("قطة" to listOf("🐱", "🐈", "🐈‍⬛"), "قلب" to listOf("❤️", "🩷", "💙", "💜"), "قهوة" to listOf("☕", "🫘"), "ضحك" to listOf("😂", "🤣", "😄"), "علم" to listOf("🏳️", "🇸🇦")),
        "en" to mapOf("cat" to listOf("🐱", "🐈", "🐈‍⬛"), "heart" to listOf("❤️", "🩷", "💙", "💜"), "coffee" to listOf("☕", "🫘"), "laugh" to listOf("😂", "🤣", "😄"), "flag" to listOf("🏳️", "🇺🇸"))
    )

    fun initialize(context: Context) {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            val byLocale = HashMap<String, MutableMap<String, String>>()
            listOf("en", "fa", "ar").forEach { language ->
                try {
                    val raw = context.assets.open("emoji/annotations-$language.json")
                        .bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val entries = JSONObject(raw).getJSONObject("annotations")
                        .getJSONObject("annotations")
                    val terms = HashMap<String, String>(entries.length())
                    val iterator = entries.keys()
                    while (iterator.hasNext()) {
                        val emoji = iterator.next()
                        if (!isEmojiSequence(emoji)) continue
                        val item = entries.optJSONObject(emoji) ?: continue
                        val words = ArrayList<String>()
                        item.optJSONArray("tts")?.let { values ->
                            for (i in 0 until values.length()) words += values.optString(i)
                        }
                        item.optJSONArray("default")?.let { values ->
                            for (i in 0 until values.length()) words += values.optString(i)
                        }
                        if (words.isNotEmpty()) terms[emoji] = words.joinToString(" ").lowercase(Locale.ROOT)
                    }
                    byLocale[language] = terms
                } catch (_: Exception) {
                    // The curated offline catalog remains available if an asset is missing.
                }
            }
            localizedAnnotations.clear()
            localizedAnnotations.putAll(byLocale)
            val all = LinkedHashMap<String, MutableList<String>>()
            curated.drop(1).forEach { category -> all.getOrPut(category.label) { mutableListOf() }.addAll(category.emojis) }
            val annotations = byLocale["en"].orEmpty()
            annotations.keys.forEach { emoji ->
                val category = categoryFor(emoji)
                all.getOrPut(category.first) { mutableListOf() }.add(emoji)
            }
            val rebuilt = mutableListOf(curated.first())
            curated.drop(1).forEach { category ->
                rebuilt += category.copy(emojis = all[category.label].orEmpty().distinct())
            }
            listOf("Smileys", "People", "Animals", "Food", "Travel", "Activities", "Objects", "Symbols", "Flags").forEach { name ->
                if (name !in rebuilt.map { it.label }) {
                    val icon = curated.firstOrNull { it.label == name }?.icon ?: "✨"
                    rebuilt += EmojiCategory(name, icon, all[name].orEmpty().distinct())
                }
            }
            categoriesSnapshot = rebuilt
            knownEmoji.clear()
            rebuilt.forEach { category -> knownEmoji.addAll(category.emojis) }
            initialized = true
        }
    }

    fun search(query: String, language: String): List<String> {
        val normalized = query.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty()) return emptyList()
        val locale = Locale.forLanguageTag(language.replace('_', '-')).language.lowercase(Locale.ROOT)
        val localized = localizedAnnotations[locale].orEmpty()
        val english = localizedAnnotations["en"].orEmpty()
        val all = LinkedHashSet<String>()
        val ranked = ArrayList<Pair<Int, String>>()
        (localized.keys + english.keys).distinct().forEach { emoji ->
            val terms = localized[emoji] ?: english[emoji].orEmpty()
            if (terms.contains(normalized)) {
                val score = if (terms.startsWith(normalized)) 0 else if (terms.split(' ').any { it == normalized }) 1 else 2
                ranked += score to emoji
            }
        }
        ranked.sortedBy { it.first }.forEach { all += it.second }
        val categoryAliases = when (locale) {
            "fa" -> mapOf(
                "Smileys" to "لبخند خنده صورت چهره احساسات",
                "People" to "افراد انسان دست بدن خانواده",
                "Animals" to "حیوانات جانوران طبیعت گیاه",
                "Food" to "غذا خوراک میوه نوشیدنی",
                "Travel" to "سفر حمل و نقل مکان ساختمان",
                "Activities" to "فعالیت ورزش بازی موسیقی جشن",
                "Objects" to "اشیا ابزار وسایل کتاب فناوری",
                "Symbols" to "نماد علامت قلب نشانه",
                "Flags" to "پرچم کشورها پرچم‌ها"
            )
            "ar" -> mapOf(
                "Smileys" to "وجوه ابتسامة ضحك مشاعر",
                "People" to "أشخاص إنسان يد جسم عائلة",
                "Animals" to "حيوانات طبيعة نبات",
                "Food" to "طعام فاكهة مشروبات",
                "Travel" to "سفر مواصلات أماكن مباني",
                "Activities" to "أنشطة رياضة ألعاب موسيقى احتفال",
                "Objects" to "أشياء أدوات كتب تقنية",
                "Symbols" to "رموز علامات قلب إشارة",
                "Flags" to "أعلام دول رايات"
            )
            else -> mapOf(
                "Smileys" to "smile face emotion",
                "People" to "people person hand body family",
                "Animals" to "animal nature plant",
                "Food" to "food fruit drink",
                "Travel" to "travel transport place building",
                "Activities" to "activity sport game music celebration",
                "Objects" to "object tool book technology",
                "Symbols" to "symbol sign heart",
                "Flags" to "flag country"
            )
        }
        categoriesSnapshot.drop(1).forEach { category ->
            val aliases = categoryAliases[category.label].orEmpty().lowercase(Locale.ROOT)
            if (category.label.lowercase(Locale.ROOT).contains(normalized) ||
                aliases.split(' ').any { it == normalized } || aliases.contains(normalized)) {
                all.addAll(category.emojis)
            }
        }
        fallbackSearchTerms[locale]?.forEach { (term, emojis) ->
            if (term.contains(normalized) || normalized.contains(term)) all.addAll(emojis)
        }
        return all.toList()
    }

    private fun isEmojiSequence(value: String): Boolean {
        if (value.isEmpty()) return false
        if (value.contains('\u20E3')) return true
        var index = 0
        while (index < value.length) {
            val cp = Character.codePointAt(value, index)
            if (cp == 0xFE0F || cp in 0x1F000..0x1FAFF ||
                cp in 0x2600..0x27BF || cp in 0x2300..0x23FF ||
                cp in 0x1F1E6..0x1F1FF) return true
            index += Character.charCount(cp)
        }
        return false
    }

    private fun categoryFor(value: String): Pair<String, String> {
        val first = value.codePointAt(0)
        return when {
            first in 0x1F1E6..0x1F1FF || first == 0x1F3F4 -> "Flags" to "🏳️"
            first in 0x1F600..0x1F64F || first in 0x1F910..0x1F92F ||
                first in 0x1F970..0x1F97F || first in 0x1F9D0..0x1F9FF -> "Smileys" to "😀"
            first in 0x1F400..0x1F43F || first in 0x1F980..0x1F9AE ||
                first in 0x1FAB0..0x1FABA || first in 0x1F330..0x1F343 -> "Animals" to "🐻"
            first in 0x1F466..0x1F487 || first in 0x1F574..0x1F57A ||
                first in 0x1F590..0x1F596 || first in 0x1F645..0x1F64F ||
                first in 0x1F90F..0x1F9DD || first in 0x1FAF0..0x1FAF8 -> "People" to "👋"
            first in 0x1F345..0x1F37F || first in 0x1F950..0x1F96F ||
                first in 0x1F32D..0x1F32F || first in 0x1FAD0..0x1FADF -> "Food" to "🍎"
            first in 0x1F680..0x1F6FF || first in 0x1F3D0..0x1F3F0 -> "Travel" to "🚗"
            first in 0x1F3A0..0x1F3CF || first in 0x1F3F8..0x1F3FF -> "Activities" to "⚽"
            first in 0x1F4A0..0x1F53D || first in 0x1F5A4..0x1F5FF -> "Objects" to "💡"
            else -> "Symbols" to "❤️"
        }
    }
}
