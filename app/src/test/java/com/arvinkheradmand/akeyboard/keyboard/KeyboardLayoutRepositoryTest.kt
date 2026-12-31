package com.arvinkheradmand.akeyboard.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutRepositoryTest {
    @Test
    fun parsesRtlAndLtrLayouts() {
        val json = """{
          "schema":1,"layoutCount":2,"layouts":[
            {"id":"persian","label":"Persian","direction":"rtl","authors":["test"],
             "rows":[[{"code":1662,"label":"پ"}]]},
            {"id":"english","label":"English","direction":"ltr","authors":[],
             "rows":[[{"$":"auto_text_key","code":113,"label":"q"}]]}
          ]
        }"""
        val layouts = KeyboardLayoutRepository.parse(json)
        assertEquals(2, layouts.size)
        assertTrue(layouts.first { it.id == "persian" }.isRtl)
        assertEquals("پ", layouts.first { it.id == "persian" }.rows[0][0].label)
        assertEquals(113, layouts.first { it.id == "english" }.rows[0][0].code)
    }

    @Test
    fun preservesCaseSelectorsAndMultiCodepointKeys() {
        val json = """{
          "schema":1,"layoutCount":1,"layouts":[
            {"id":"hindi","label":"Hindi","direction":"ltr","authors":[],
             "rows":[[
               {"$":"case_selector",
                "lower":{"code":2335,"label":"ट"},
                "upper":{"code":2336,"label":"ठ"}},
               {"$":"multi_text_key","codePoints":[2332,2381,2334],"label":"ज्ञ"}
             ]]}
          ]
        }"""
        val keys = KeyboardLayoutRepository.parse(json).single().rows.single()
        assertEquals("ट", keys[0].label)
        assertEquals("ठ", keys[0].alternateLabel)
        assertEquals("ज्ञ", keys[1].label)
        assertEquals(listOf(2332, 2381, 2334), keys[1].codePoints)
        assertEquals("case_selector", keys[0].kind)
    }

    @Test
    fun parsesNestedKanaAndWidthSelectorsAndNegativeSentinel() {
        val json = """{
          "schema":1,"layoutCount":1,"layouts":[
            {"id":"jis","label":"Japanese JIS","direction":"ltr","authors":[],
             "rows":[[
               {"$":"kana_selector","hira":{"code":12396,"label":"ぬ"},
                "kata":{"$":"char_width_selector","full":{"code":12492,"label":"ヌ"},"half":{"code":65415,"label":"ﾇ"}}},
               {"code":-255,"label":"وو"}
             ]]}
          ]
        }"""
        val keys = KeyboardLayoutRepository.parse(json).single().rows.single()
        assertEquals("ぬ", keys[0].label)
        assertEquals("ヌ", keys[0].alternateLabel)
        assertEquals("وو", keys[1].label)
        assertEquals(-255, keys[1].code)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateLayoutIds() {
        val json = """{"schema":1,"layouts":[
          {"id":"x","rows":[[{"label":"x"}]]},
          {"id":"x","rows":[[{"label":"y"}]]}
        ]}"""
        KeyboardLayoutRepository.parse(json)
    }
}
