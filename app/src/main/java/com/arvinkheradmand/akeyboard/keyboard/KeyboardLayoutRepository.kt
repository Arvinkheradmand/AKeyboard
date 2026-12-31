package com.arvinkheradmand.akeyboard.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Reads the immutable, build-time imported FlorisBoard layout pack.
 * No network access or upstream parsing is performed by the IME at runtime.
 */
internal object KeyboardLayoutRepository {
    const val SOURCE_REVISION = "9093de6d931686152ad0570b82fe5cbde10bd8cb"
    const val EXPECTED_LAYOUT_COUNT = 77

    data class Key(
        val label: String,
        val alternateLabel: String?,
        val code: Int?,
        val codePoints: List<Int>,
        val alternateCodePoints: List<Int>,
        val kind: String,
        val rawJson: String
    )

    data class Layout(
        val id: String,
        val label: String,
        val isRtl: Boolean,
        val authors: List<String>,
        val modifier: String?,
        val sourceLayoutId: String?,
        val rows: List<List<Key>>
    )

    @Volatile private var cached: List<Layout>? = null

    fun all(context: Context): List<Layout> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val json = try {
                context.applicationContext.assets.open("keyboard_layouts.json")
                    .bufferedReader(Charsets.UTF_8).use { it.readText() }
            } catch (error: Exception) {
                throw IllegalStateException(
                    "AKeyboard layout asset is missing or unreadable; run the pinned import before packaging.",
                    error
                )
            }
            return try {
                parseInternal(json, requirePinnedPack = true).also { cached = it }
            } catch (error: Exception) {
                throw IllegalStateException("AKeyboard layout asset failed validation.", error)
            }
        }
    }

    fun find(context: Context, id: String): Layout? = all(context).firstOrNull { it.id == id }

    fun validateLanguageProfiles(context: Context) {
        val available = all(context).map { it.id }.toHashSet()
        val missing = KeyboardLanguageCatalog.all.filter { it.layoutId !in available }
        require(missing.isEmpty()) {
            "Language profiles reference missing layouts: " + missing.joinToString { it.id + " -> " + it.layoutId }
        }
    }


    // Kept independently parseable for focused parser tests and future import tooling.
    internal fun parse(json: String): List<Layout> =
        parseInternal(json, requirePinnedPack = false)

    private fun parseInternal(json: String, requirePinnedPack: Boolean): List<Layout> {
        val root = JSONObject(json)
        require(root.optInt("schema") == 1) { "Unsupported keyboard layout schema" }
        val revision = root.optString("sourceRevision")
        if (requirePinnedPack || revision.isNotBlank()) {
            require(revision == SOURCE_REVISION) { "Unexpected FlorisBoard source revision: $revision" }
        }

        val source = root.getJSONArray("layouts")
        if (requirePinnedPack) {
            require(source.length() == EXPECTED_LAYOUT_COUNT) {
                "Expected $EXPECTED_LAYOUT_COUNT layouts, found " + source.length()
            }
        }

        val result = ArrayList<Layout>(source.length())
        val ids = HashSet<String>()
        for (i in 0 until source.length()) {
            val item = source.getJSONObject(i)
            val id = item.getString("id")
            require(id.isNotBlank() && ids.add(id)) { "Invalid or duplicate keyboard layout: $id" }
            val rowsJson = item.getJSONArray("rows")
            val rows = ArrayList<List<Key>>(rowsJson.length())
            for (rowIndex in 0 until rowsJson.length()) {
                val rowJson = rowsJson.getJSONArray(rowIndex)
                require(rowJson.length() > 0) { "Empty row in keyboard layout: $id" }
                val row = ArrayList<Key>(rowJson.length())
                for (keyIndex in 0 until rowJson.length()) {
                    row.add(parseKey(rowJson.getJSONObject(keyIndex)))
                }
                rows.add(row)
            }
            require(rows.isNotEmpty()) { "No rows in keyboard layout: $id" }
            val direction = item.optString("direction", "ltr")
            require(direction == "ltr" || direction == "rtl") { "Invalid direction in $id" }
            val label = item.optString("label", id)
            require(label.isNotBlank()) { "Empty label in keyboard layout: $id" }

            result.add(Layout(
                id = id,
                label = label,
                isRtl = direction == "rtl",
                authors = item.optJSONArray("authors").toStringList(),
                modifier = item.optString("modifier").takeIf { it.isNotBlank() && it != "null" },
                sourceLayoutId = item.optString("sourceLayoutId").takeIf { it.isNotBlank() && it != "null" },
                rows = rows
            ))
        }

        if (root.has("layoutCount")) {
            require(root.optInt("layoutCount") == result.size) { "Layout count does not match manifest" }
        } else {
            require(!requirePinnedPack) { "Pinned layout asset is missing layoutCount" }
        }
        return result.toList()
    }

    private fun parseKey(obj: JSONObject): Key {
        val kind = obj.optString("$", "text")
        val primaryField = when (kind) {
            "case_selector" -> "lower"
            "shift_state_selector", "variation_selector" -> "default"
            "kana_selector" -> "hira"
            "char_width_selector" -> "full"
            else -> null
        }
        val alternateField = when (kind) {
            "case_selector" -> "upper"
            "shift_state_selector" -> "shiftedManual"
            "variation_selector" -> "email"
            "kana_selector" -> "kata"
            "char_width_selector" -> "half"
            else -> null
        }
        val primary = primaryField?.let { field ->
            obj.optJSONObject(field)?.let(::parseKey)
                ?: throw IllegalArgumentException("$kind key is missing its $field branch")
        }
        val alternate = alternateField?.let { field ->
            val branch = obj.optJSONObject(field)
            if (kind == "case_selector" && branch == null) {
                throw IllegalArgumentException("$kind key is missing its $field branch")
            }
            branch?.let(::parseKey)
        }
        val points = obj.optJSONArray("codePoints").toIntList()
        require(points.all(::isUnicodeScalar)) { "Invalid Unicode scalar in key: $obj" }
        val ownLabel = obj.optString("label").takeIf { it.isNotEmpty() }
        val label = primary?.label ?: ownLabel
            ?: points.takeIf { it.isNotEmpty() }?.joinToString("") { String(Character.toChars(it)) }
            ?: throw IllegalArgumentException("Keyboard key has no label for kind $kind")
        val code = if (obj.has("code") && !obj.isNull("code")) obj.getInt("code") else primary?.code

        return Key(
            label = label,
            alternateLabel = alternate?.label,
            code = code,
            codePoints = if (points.isNotEmpty()) points else primary?.codePoints.orEmpty(),
            alternateCodePoints = alternate?.codePoints.orEmpty(),
            kind = kind,
            rawJson = obj.toString()
        )
    }

    private fun isUnicodeScalar(value: Int): Boolean =
        value in 0..0x10FFFF && value !in 0xD800..0xDFFF

    private fun JSONArray?.toIntList(): List<Int> =
        if (this == null) emptyList() else (0 until length()).map { getInt(it) }

    private fun JSONArray?.toStringList(): List<String> =
        if (this == null) emptyList() else (0 until length()).map { getString(it) }
}
