#!/usr/bin/env python3
"""Import the complete, pinned FlorisBoard default character-layout data set."""
from __future__ import annotations

import json
import pathlib
import time
import urllib.error
import urllib.request

REVISION = "9093de6d931686152ad0570b82fe5cbde10bd8cb"
BASE = (
    "https://raw.githubusercontent.com/florisboard/florisboard/"
    + REVISION
    + "/app/src/main/assets/ime/keyboard/org.florisboard.layouts/"
)
ROOT = pathlib.Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "app/src/main/assets/keyboard_layouts.json"


def fetch_json(url: str):
    last_error = None
    for attempt in range(4):
        try:
            request = urllib.request.Request(
                url, headers={"User-Agent": "AKeyboard-layout-import/1.0"}
            )
            with urllib.request.urlopen(request, timeout=30) as response:
                return json.loads(response.read().decode("utf-8"))
        except (OSError, urllib.error.URLError, json.JSONDecodeError) as error:
            last_error = error
            if attempt < 3:
                time.sleep(1.5 * (attempt + 1))
    raise RuntimeError(f"Unable to fetch pinned layout data: {url}") from last_error


def validate_key(key, location: str) -> None:
    if not isinstance(key, dict):
        raise ValueError(f"{location}: key must be an object")
    kind = key.get("$", "text")
    if kind == "case_selector":
        validate_key(key.get("lower"), location + ".lower")
        validate_key(key.get("upper"), location + ".upper")
        return
    if kind == "multi_text_key":
        points = key.get("codePoints")
        if not isinstance(points, list) or not points:
            raise ValueError(f"{location}: multi_text_key has no codePoints")
        if not all(isinstance(cp, int) and 0 <= cp <= 0x10FFFF for cp in points):
            raise ValueError(f"{location}: invalid Unicode code point")
        if not isinstance(key.get("label"), str) or not key["label"]:
            raise ValueError(f"{location}: multi_text_key has no label")
        return
    label = key.get("label")
    if not isinstance(label, str) or not label:
        raise ValueError(f"{location}: key has no usable label")
    code = key.get("code")
    if code is not None and (not isinstance(code, int) or not 0 <= code <= 0x10FFFF):
        raise ValueError(f"{location}: invalid key code")


def validate_layout(item, rows) -> None:
    if not isinstance(rows, list) or not rows:
        raise ValueError("layout has no rows")
    for row_index, row in enumerate(rows):
        if not isinstance(row, list) or not row:
            raise ValueError(f"row {row_index} is empty or invalid")
        for key_index, key in enumerate(row):
            validate_key(key, f"row {row_index}, key {key_index}")
    direction = item.get("direction", "ltr")
    if direction not in ("ltr", "rtl"):
        raise ValueError(f"invalid layout direction: {direction}")


def main() -> None:
    manifest = fetch_json(BASE + "extension.json")
    declared = manifest.get("layouts", {}).get("characters", [])
    if not declared:
        raise RuntimeError("Pinned upstream manifest contains no character layouts")

    layouts = []
    failures = []
    ids = set()
    for item in declared:
        layout_id = item.get("id", "")
        if not layout_id or "/" in layout_id or ".." in layout_id or layout_id in ids:
            failures.append(f"Invalid or duplicate layout id: {layout_id!r}")
            continue
        ids.add(layout_id)
        try:
            rows = fetch_json(BASE + f"layouts/characters/{layout_id}.json")
            validate_layout(item, rows)
            layouts.append({
                "id": layout_id,
                "label": item.get("label", layout_id),
                "direction": item.get("direction", "ltr"),
                "authors": item.get("authors", []),
                "modifier": item.get("modifier"),
                # Preserve structured keys (case selectors, multi-codepoint keys,
                # auto-text keys) instead of flattening them to display strings.
                "rows": rows,
            })
        except Exception as error:
            failures.append(f"{layout_id}: {error}")

    if failures or len(layouts) != len(declared):
        raise RuntimeError(
            "Layout import is incomplete; refusing to generate partial asset: "
            + "; ".join(failures)
        )

    bundle = {
        "schema": 1,
        "source": "FlorisBoard default character layout data",
        "sourceRepository": "https://github.com/florisboard/florisboard",
        "sourceRevision": REVISION,
        "sourceLicense": "Apache-2.0",
        "layoutCount": len(layouts),
        "layouts": layouts,
    }
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    temporary = OUTPUT.with_suffix(".json.tmp")
    temporary.write_text(
        json.dumps(bundle, ensure_ascii=False, separators=(",", ":")) + "\n",
        encoding="utf-8",
    )
    temporary.replace(OUTPUT)
    print(f"Imported and validated {len(layouts)} layouts from pinned revision {REVISION}")


if __name__ == "__main__":
    main()
