from __future__ import annotations

import json
import os
from pathlib import Path

APP_NAME = "Desktop Speech Studio"
CONFIG_DIR = Path(os.environ.get("APPDATA", Path.home())) / "DesktopSpeechStudio"
CONFIG_FILE = CONFIG_DIR / "settings.json"
DEFAULT_TRANSLATION_MODEL = "facebook/nllb-200-distilled-1.3B"
DEFAULT_WHISPER_MODEL = "small"
LANGUAGES = {
    "فارسی": "pes_Arab",
    "انگلیسی": "eng_Latn",
    "عربی": "arb_Arab",
    "فرانسوی": "fra_Latn",
    "آلمانی": "deu_Latn",
    "اسپانیایی": "spa_Latn",
    "روسی": "rus_Cyrl",
    "ترکی": "tur_Latn",
    "چینی": "zho_Hans",
    "ژاپنی": "jpn_Jpan",
    "هندی": "hin_Deva",
    "اردو": "urd_Arab",
}


def load_settings() -> dict:
    try:
        data = json.loads(CONFIG_FILE.read_text(encoding="utf-8"))
        return data if isinstance(data, dict) else {}
    except (OSError, ValueError, TypeError):
        return {}


def save_settings(data: dict) -> None:
    CONFIG_DIR.mkdir(parents=True, exist_ok=True)
    temp = CONFIG_FILE.with_suffix(".tmp")
    temp.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
    temp.replace(CONFIG_FILE)
