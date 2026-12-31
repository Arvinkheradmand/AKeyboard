#!/usr/bin/env python3
"""Import the pinned FlorisBoard default character layouts as a local AKeyboard asset.

The upstream JSON is data, not executable code. The exact upstream commit is pinned
so builds remain reproducible and no network access is needed while typing.
"""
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
                url,
                headers={"User-Agent": "AKeyboard-layout-import/1.0"},
            )
            with urllib.request.urlopen(request, timeout=30) as response:
                return json.loads(response.read().decode("utf-8"))
        except (OSError, urllib.error.URLError, json.JSONDecodeError) as error:
            last_error = error
            if attempt < 3:
                time.sleep(1.5 * (attempt + 1))
    raise RuntimeError(f"Unable to fetch pinned layout data: {url}") from last_error


def main() -> None:
    manifest = fetch_json(BASE + "extension.json")
    declared = manifest.get("layouts", {}).get("characters", [])
    if not declared:
        raise RuntimeError("Pinned upstream manifest contains no character layouts")

    layouts = []
    failures = []
    for item in declared:
        layout_id = item.get("id", "")
        if not layout_id or "/" in layout_id or ".." in layout_id:
            failures.append(f"Invalid layout id: {layout_id!r}")
            continue
        try:
            rows = fetch_json(BASE + f"layouts/characters/{layout_id}.json")
            if not isinstance(rows, list) or not rows:
                raise ValueError("layout has no rows")
            normalized_rows = []
            for row in rows:
                if not isinstance(row, list) or not row:
                    raise ValueError("layout contains an empty or invalid row")
                normalized_row = []
                for key in row:
                    label = key.get("label") if isinstance(key, dict) else None
                    if not isinstance(label, str) or not label:
                        raise ValueError("key is missing a non-empty label")
                    normalized_row.append(label)
                normalized_rows.append(normalized_row)
            layouts.append(
                {
                    "id": layout_id,
                    "label": item.get("label", layout_id),
                    "direction": item.get("direction", "ltr"),
                    "authors": item.get("authors", []),
                    "rows": normalized_rows,
                }
            )
        except Exception as error:  # fail closed: do not ship a partial layout pack
            failures.append(f"{layout_id}: {error}")

    if failures or len(layouts) != len(declared):
        raise RuntimeError(
            "Layout import is incomplete; refusing to generate partial asset: "
            + "; ".join(failures)
        )

    bundle = {
        "schema": 1,
        "source": "FlorisBoard default character layouts",
        "sourceRepository": "https://github.com/florisboard/florisboard",
        "sourceRevision": REVISION,
        "sourceLicense": "Apache-2.0",
        "layouts": layouts,
    }
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    temporary = OUTPUT.with_suffix(".json.tmp")
    temporary.write_text(
        json.dumps(bundle, ensure_ascii=False, separators=(",", ":")) + "\n",
        encoding="utf-8",
    )
    temporary.replace(OUTPUT)
    print(f"Imported {len(layouts)} keyboard layouts from pinned revision {REVISION}")


if __name__ == "__main__":
    main()
