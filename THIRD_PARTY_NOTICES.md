# Third-party notices

This file distinguishes bundled app assets from optional user-initiated downloads. No TinyASR model weights are bundled in the APK.

## Telegram TinyASR runtime library

- Upstream: https://github.com/dkaraush/tinyasr
- Runtime: Rust library and C API.
- Source revision used by the native integration: `c2e03f26442ab2e4b9e14c3919a85eede2f86d84`.
- Upstream source license at that revision: Apache License 2.0.
- Preserve the upstream license and notices.

## Telegram TinyASR model weights (downloaded separately)

- Upstream: https://huggingface.co/TelegramMessenger/TinyASR
- Model revision used by the downloadable pack registry: `444b8ff`.
- The model card and model README state Apache-2.0, but the Hugging Face `models/` subtree currently shows a GPL-3.0 license tag. This is an upstream metadata conflict.
- AKeyboard does not bundle or redistribute these model bytes. Downloads are initiated by the device owner directly from Hugging Face and stored in app-private storage.
- Keep per-file runtime SHA-256 checksums and source revision pinned. Do not silently fall back to an unverified model.

## Silero VAD

- Upstream asset: `silero_vad.onnx.gz` in the TinyASR model repository.
- Upstream TinyASR README identifies Silero VAD as MIT licensed.
- Its runtime SHA-256 is not listed in the TinyASR manifest. AKeyboard verifies the file only if the HTTPS endpoint exposes a SHA-256 ETag; otherwise installation fails safely.

## Noto Color Emoji

- Upstream: https://github.com/googlefonts/noto-emoji
- File: `2D/fonts/NotoColorEmoji.ttf`
- Pinned upstream commit: `e20cbc2bbec1926686be9f9bee7d1d2cfa1fea0e`
- SHA-256: `15671215ab769fdc7162a045d56fd7d7e477c51b04e6b3c761d914d8fdd6cc44`
- File size: 10,730,124 bytes.
- License: SIL Open Font License 1.1; exact upstream license is packaged beside the font in app assets.
- CI downloads this immutable revision and verifies the SHA-256 before packaging. Actual rendering requires device tests, especially API 21-23.

## Twemoji (evaluated, not selected as primary font)

- Upstream: https://github.com/twitter/twemoji
- Code: MIT.
- Graphics: CC BY 4.0, requiring attribution.
- Do not bundle graphics without required attribution.

## Apple

No Apple Color Emoji font, keyboard artwork, proprietary glyph assets, screenshots, or extracted system resources may be redistributed. AKeyboard uses independently drawn interface elements and licensed open assets.
