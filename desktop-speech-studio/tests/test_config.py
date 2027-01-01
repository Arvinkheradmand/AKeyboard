from speechstudio.config import DEFAULT_TRANSLATION_MODEL, LANGUAGES


def test_translation_model_default_is_configured():
    assert DEFAULT_TRANSLATION_MODEL == "facebook/nllb-200-distilled-1.3B"


def test_language_codes_are_unique():
    codes = list(LANGUAGES.values())
    assert len(codes) == len(set(codes))
    assert "pes_Arab" in codes
    assert "eng_Latn" in codes
