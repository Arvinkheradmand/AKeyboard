package com.arvinkheradmand.akeyboard.keyboard

import android.content.Context
import org.json.JSONObject

/**
 * Reads the bundled, build-time imported keyboard layout pack.
 * No network requests are made from the IME while the user is typing.
 */
internal object KeyboardLayoutRepository {
    data class Layout(
        val id: String,
        val label: String,
        val isRtl: Boolean,
        val rows: List<List<String>>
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
            val root = JSONObject(json)
            require(root.optInt("schema") == 1) { "Unsupported keyboard layout schema" }
            val source = root.getJSONArray("layouts")
            val result = ArrayList<Layout>(source.length())
            val ids = HashSet<String>()
            for (i in 0 until source.length()) {
                val item = source.getJSONObject(i)
                val id = item.getString("id")
                require(ids.add(id)) { "Duplicate keyboard layout: $id" }
                val rowsJson = item.getJSONArray("rows")
                val rows = ArrayList<List<String>>(rowsJson.length())
                for (rowIndex in 0 until rowsJson.length()) {
                    val rowJson = rowsJson.getJSONArray(rowIndex)
                    val row = ArrayList<String>(rowJson.length())
                    for (keyIndex in 0 until rowJson.length()) {
                        row.add(rowJson.getString(keyIndex))
                    }
                    require(row.isNotEmpty()) { "Empty row in keyboard layout: $id" }
                    rows.add(row)
                }
                require(rows.isNotEmpty()) { "No rows in keyboard layout: $id" }
                result.add(
                    Layout(
                        id = id,
                        label = item.optString("label", id),
                        isRtl = item.optString("direction", "ltr") == "rtl",
                        rows = rows
                    )
                )
            }
            require(result.isNotEmpty()) { "Keyboard layout pack is empty" }
            return result.toList().also { cached = it }
        }
    }

    fun find(context: Context, id: String): Layout? =
        all(context).firstOrNull { it.id == id }
}
