import importlib.util
import pathlib
import unittest

MODULE_PATH = pathlib.Path(__file__).with_name("import_keyboard_layouts.py")
SPEC = importlib.util.spec_from_file_location("layout_importer", MODULE_PATH)
IMPORTER = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(IMPORTER)


class LayoutImporterValidationTest(unittest.TestCase):
    def test_accepts_simple_text_key(self):
        IMPORTER.validate_key({"code": 97, "label": "a"}, "test")

    def test_accepts_case_selector_with_multicodepoint_alternate(self):
        IMPORTER.validate_key({
            "$": "case_selector",
            "lower": {"code": 2335, "label": "ट"},
            "upper": {
                "$": "multi_text_key",
                "codePoints": [2332, 2381, 2334],
                "label": "ज्ञ",
            },
        }, "test")

    def test_rejects_case_selector_without_upper_key(self):
        with self.assertRaises(ValueError):
            IMPORTER.validate_key(
                {"$": "case_selector", "lower": {"code": 97, "label": "a"}},
                "test",
            )

    def test_rejects_invalid_unicode_codepoint(self):
        with self.assertRaises(ValueError):
            IMPORTER.validate_key(
                {"$": "multi_text_key", "codePoints": [0x110000], "label": "invalid"},
                "test",
            )

    def test_accepts_nested_selector_and_negative_sentinel(self):
        IMPORTER.validate_key({
            "$": "kana_selector",
            "hira": {"code": 12396, "label": "ぬ"},
            "kata": {
                "$": "char_width_selector",
                "full": {"code": 12492, "label": "ヌ"},
                "half": {"code": 65415, "label": "ﾇ"},
            },
        }, "test")
        IMPORTER.validate_key({"code": -255, "label": "وو"}, "test")

    def test_rejects_empty_layout_rows(self):
        with self.assertRaises(ValueError):
            IMPORTER.validate_layout({"direction": "ltr"}, [[]])


if __name__ == "__main__":
    unittest.main()
