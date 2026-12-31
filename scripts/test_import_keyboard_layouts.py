import importlib.util\nimport pathlib\nimport unittest\n\nMODULE_PATH = pathlib.Path(__file__).with_name("import_keyboard_layouts.py")\nSPEC = importlib.util.spec_from_file_location("layout_importer", MODULE_PATH)\nIMPORTER = importlib.util.module_from_spec(SPEC)\nSPEC.loader.exec_module(IMPORTER)\n\nclass LayoutImporterValidationTest(unittest.TestCase):\n    def test_accepts_simple_text_key(self):\n        IMPORTER.validate_key({"code": 97, "label": "a"}, "test")\n\n    def test_accepts_case_selector_with_multicodepoint_alternate(self):\n        IMPORTER.validate_key({\n            "$": "case_selector",\n            "lower": {"code": 2335, "label": "ट"},\n            "upper": {"$": "multi_text_key", "codePoints": [2332, 2381, 2334], "label": "ज्ञ"},\n        }, "test")\n\n    def test_rejects_case_selector_without_upper_key(self):\n        with self.assertRaises(ValueError):\n            IMPORTER.validate_key({"$": "case_selector", "lower": {"code": 97, "label": "a"}}, "test")\n\n    def test_rejects_invalid_unicode_codepoint(self):\n        with self.assertRaises(ValueError):\n            IMPORTER.validate_key({"$": "multi_text_key", "codePoints": [0x110000], "label": "invalid"}, "test")\n\n    def test_accepts_nested_selector_and_negative_sentinel(self):
        IMPORTER.validate_key({
            "$": "kana_selector",
            "hira": {"code": 12396, "label": "ぬ"},
            "kata": {"$": "char_width_selector",
                     "full": {"code": 12492, "label": "ヌ"},
                     "half": {"code": 65415, "label": "ﾇ"}},
        }, "test")
        IMPORTER.validate_key({"code": -255, "label": "وو"}, "test")

    def test_rejects_empty_layout_rows(self):\n        with self.assertRaises(ValueError):\n            IMPORTER.validate_layout({"direction": "ltr"}, [[]])\n\nif __name__ == "__main__":\n    unittest.main()