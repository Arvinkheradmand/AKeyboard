package com.arvinkheradmand.akeyboard.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Reads the pinned, build-time imported layout pack.
 * Structured keys are preserved so later phases can implement alternate/case-selector
 * behavior without losing upstream Unicode code points.
 */
internal object KeyboardLayoutRepository {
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
        val rows: List<List<Key>>
    )

    @Volatile
    private var cached: List<Layout>? = null

    fun all(context: Context): List<Layout> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val json = context.assets.open("keyboard_layouts.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            return parse(json).also { cached = it }
        }
    }

    fun find(context: Context, id: String): Layout? =
        all(context).firstOrNull { it.id == id }

    internal fun parse(json: String): List<Layout> {
        val root = JSONObject(json)
        require(root.optInt("schema") == 1) { "Unsupported keyboard layout schema" }
        val source = root.getJSONArray("layouts")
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
            result.add(
                Layout(
                    id = id,
                    label = item.optString("label", id),
                    isRtl = direction == "rtl",
                    authors = item.optJSONArray("authors").toStringList(),
                    modifier = item.optString("modifier").takeIf { it.isNotBlank() && it != "null" },
                    rows = rows
                )
            )
        }
        require(result.isNotEmpty()) { "Keyboard layout pack is empty" }
        root.optInt("layoutCount", result.size).let {
            require(it == result.size) { "Layout count does not match manifest" }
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
            "kana_selector" -> "kata"
            "char_width_selector" -> "half"
            else -> null
        }
        val primary = primaryField?.let { obj.optJSONObject(it)?.let(::parseKey) }
        val alternate = alternateField?.let { obj.optJSONObject(it)?.let(::parseKey) }
        val points = obj.optJSONArray("codePoints").toIntList()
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

    private fun JSONArray?.toIntList(): List<Int> {
        if (this == null) return emptyList()
        return (0 until length()).map { getInt(it) }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).map { getString(it) }
    }
}
