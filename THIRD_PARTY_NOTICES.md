# Third-party notices

This file records intended dependencies. Only assets actually included in a release should be listed as bundled assets.

## Telegram TinyASR

- Upstream: https://github.com/dkaraush/tinyasr
- Runtime: Rust library and C API.
- Upstream revision: pin an immutable commit before integrating or redistributing.
- License observed in upstream `LICENSE`, `Cargo.toml`, and README during research on 2026-12-31: Apache License 2.0.
- Preserve the upstream license and notices. Re-verify Hugging Face model repository metadata and each model artifact before shipping model bytes.

## Noto Color Emoji

- Upstream: https://github.com/googlefonts/noto-emoji
- File: `2D/fonts/NotoColorEmoji.ttf`
- Pinned upstream commit: `e20cbc2bbec1926686be9f9bee7d1d2cfa1fea0e`
- SHA-256: `15671215ab769fdc7162a045d56fd7d7e477c51b04e6b3c761d914d8fdd6cc44`
- File size: 10,730,124 bytes.
- License: SIL Open Font License 1.1; the exact upstream `LICENSE` file is packaged beside the font in app assets.
- CI downloads this immutable revision and verifies the SHA-256 before packaging.
- The CBDT/CBLC color font format is documented by upstream as supported on Android. Actual rendering still requires device tests, especially API 21-23.

## Twemoji (evaluated, not selected as the primary font)

- Upstream: https://github.com/twitter/twemoji
- Code: MIT.
- Graphics: CC BY 4.0, requiring attribution.
- Do not bundle assets without preserving required attribution.

## Apple

No Apple Color Emoji font, Apple keyboard artwork, proprietary glyph assets, screenshots, or extracted system resources may be redistributed. AKeyboard uses independently drawn interface elements and its own layouts.
