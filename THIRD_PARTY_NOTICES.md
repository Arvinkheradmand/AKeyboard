# Third-party notices

No TinyASR model weights are bundled in the APK. Optional model files are downloaded directly from the upstream host after an explicit user action.

## TinyASR Rust runtime

- Upstream: https://github.com/dkaraush/tinyasr
- Pinned source revision: `c2e03f26442ab2e4b9e14c3919a85eede2f86d84`
- License at that revision: Apache-2.0.
- The JNI integration links the upstream crate directly; it is not a replacement recognizer.

## TinyASR model files

- Upstream: https://huggingface.co/TelegramMessenger/TinyASR
- Pinned model revision: `444b8ff30da9237f4b0e9532bf483d158dde40cb`
- The model card and model README state Apache-2.0, while the Hugging Face `models/` subtree shows a GPL-3.0 tag. This metadata conflict is unresolved.
- AKeyboard does not bundle or redistribute model weights. Users initiate downloads directly from the upstream host. Do not redistribute model files until the upstream owner resolves the conflict.
- ASR and TinyLID hashes in the registry are runtime hashes from the upstream manifest and are verified against the decompressed model file.
- The VAD pack has no runtime hash in the upstream manifest. Its download is accepted only when the HTTPS response provides a 64-hex SHA-256 ETag for the compressed file; otherwise installation fails closed.

## Noto Color Emoji

- Upstream: https://github.com/googlefonts/noto-emoji
- File: `2D/fonts/NotoColorEmoji.ttf`
- Pinned commit: `e20cbc2bbec1926686be9f9bee7d1d2cfa1fea0e`
- SHA-256: `15671215ab769fdc7162a045d56fd7d7e477c51b04e6b3c761d914d8fdd6cc44`
- File size: 10,730,124 bytes.
- License: SIL Open Font License 1.1. The workflow downloads the exact license beside the font and verifies the font checksum before packaging.

## Apple assets

No Apple Color Emoji font, proprietary keyboard artwork, screenshots, extracted system resources, or Apple-owned glyph assets are redistributed. Keyboard visuals are drawn independently.


## FlorisBoard keyboard layout data

- Upstream: https://github.com/florisboard/florisboard
- Pinned source revision: `9093de6d931686152ad0570b82fe5cbde10bd8cb`
- Imported data: default character layout definitions from the upstream layouts extension.
- License: Apache License 2.0 (the upstream extension manifest declares `apache-2.0`).
- Layout definitions are imported as data only; AKeyboard's renderer and interaction code are independently implemented.
- Upstream copyright and license terms are preserved in the source repository and must accompany redistributed source/binaries.


## Vazirmatn font

- Upstream: https://github.com/rastikerdar/vazirmatn
- Pinned source revision: `082fd58575a641950b7e466a45cca5922e9e1e6a`
- Files: Regular, Medium, and Bold TTF variants.
- License: SIL Open Font License 1.1; the exact upstream `OFL.txt` is packaged beside the font files.
- Used for Persian keyboard labels and app UI. Other Arabic-script languages use their dedicated Noto family where listed above.


## Noto script fonts

- Upstream: https://github.com/google/fonts
- Pinned source revision: `d50d12f162efc7bde4ce60f64b03949c56c9f317`
- Bundled families: Noto Sans Arabic, Noto Nastaliq Urdu, Noto Sans Devanagari, Bengali, Thai, Tamil, Korean, Japanese, Simplified and Traditional Chinese, Hebrew, Armenian, and Georgian.
- License: SIL Open Font License 1.1. The upstream OFL text is downloaded from the same pinned revision and packaged as `Noto-Fonts-OFL.txt`.
- Fonts are provisioned as local build assets; no network access occurs while the keyboard is running.
- The Korean, Japanese, and Chinese fonts are separate regional families; the current Chinese profile uses Noto Sans SC. Traditional Chinese region-specific typography remains on Android's system fallback until a dedicated TC font is added.


## Unicode CLDR emoji annotations

- Upstream: https://github.com/unicode-org/cldr-json
- Pinned release: `48.2.0`
- Pinned source commit: `bb334e8d6250c9363e957e131bf7e6d08ec72f91`
- Data: full emoji annotations for English, Persian, and Arabic, including localized names and search keywords.
- License: Unicode License V3. The exact upstream `LICENSE` file is provisioned beside the annotation data as `CLDR-LICENSE.txt`.
- Annotation data is packaged locally; no network access occurs during keyboard use.


## BlurKeyboardSample visual reference

- Upstream: https://github.com/lucf15/BlurKeyboardSample
- License: Apache License 2.0.
- The keyboard's visual geometry was reviewed as a reference: 27dp top panel corners, 51dp prediction band, 43dp-class keycaps, 6dp horizontal gaps, 11dp row gaps, 9dp key corners, and unified light/dark key surfaces.
- AKeyboard retains its existing Android View/Canvas renderer and independently implements the visual treatment; no Compose source, blur adapter, fonts, or runtime components were copied.


## BlurKeyboardSample

Selected keyboard surface, key-shape and blur-appearance design elements are adapted from [lucf15/BlurKeyboardSample](https://github.com/lucf15/BlurKeyboardSample), Copyright 2026 lucf15, licensed under Apache License 2.0. The AKeyboard implementation retains its existing Android View renderer and key-action engine; upstream sample code is not copied wholesale. The corresponding license text is included at `licenses/BlurKeyboardSample-APACHE-2.0.txt`.
