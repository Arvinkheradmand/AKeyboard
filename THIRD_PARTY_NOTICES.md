# Third-party notices

This file records intended dependencies. Only assets actually included in a release should be listed as bundled assets.

## Telegram TinyASR

- Upstream: https://github.com/dkaraush/tinyasr
- Runtime: Rust library and C API.
- Upstream revision: pin an immutable commit before integrating or redistributing.
- License observed in upstream `LICENSE`, `Cargo.toml`, and README during research on 2026-12-31: Apache License 2.0.
- Preserve the upstream license and notices. Re-verify Hugging Face model repository metadata and each model artifact before shipping model bytes.

## Noto Emoji

- Upstream: https://github.com/googlefonts/noto-emoji
- Font license: SIL Open Font License 1.1.
- Tooling and most image resources: Apache License 2.0.
- Include the exact font license and upstream copyright notices if the font is bundled.

## Twemoji (evaluated, not selected as the primary font)

- Upstream: https://github.com/twitter/twemoji
- Code: MIT.
- Graphics: CC BY 4.0, requiring attribution.
- Do not bundle assets without preserving required attribution.

## Apple

No Apple Color Emoji font, Apple keyboard artwork, proprietary glyph assets, screenshots, or extracted system resources may be redistributed. AKeyboard uses independently drawn interface elements and its own layouts.
