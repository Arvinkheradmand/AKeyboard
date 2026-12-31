# TinyASR runtime model inventory and download policy

The app exposes all 38 ASR runtime packs published in the official Hugging Face model repository at revision `444b8ff`. Pack files cover grouped language codes; they are not 38 single-language models.

## Runtime packs

| Pack | Language codes |
|---|---|
| am | am |
| ar | ar |
| be | be |
| bg-sr-hr-bs-sl-mk | bg, sr, hr, bs, sl, mk |
| bn | bn |
| el | el |
| en-es-it-pt | en, es, it, pt |
| en-fa | en, fa |
| en-km | en, km |
| en-ru-uk | en, ru, uk |
| fa | fa |
| fr-de | fr, de |
| gu-bn-pa-si-or-as | gu, bn, pa, si, or, as |
| he | he |
| hi-mr-ur | hi, mr, ur |
| hu-fi-et | hu, fi, et |
| id-ms | id, ms |
| ja | ja |
| ka-hy | ka, hy |
| kk-ky | kk, ky |
| ko | ko |
| ku | ku |
| lt-lv | lt, lv |
| mn | mn |
| my | my |
| nl-sv-no-da-is-af | nl, sv, no, da, is, af |
| pl-cs-sk | pl, cs, sk |
| ro-sq | ro, sq |
| ta-te-kn-ml | ta, te, kn, ml |
| tg | tg |
| th-lo | th, lo |
| tk | tk |
| tr-az | tr, az |
| tt-ba | tt, ba |
| uz | uz |
| vi | vi |
| yue | yue |
| zh | zh |

The pack registry contains 73 distinct base language codes. Upstream describes 75 languages/script variants and the Hugging Face model page currently displays 74 languages. These counts differ because script variants and metadata labels are not equivalent to distinct base language codes. The native engine's `Models::langs()` result is authoritative for each downloaded pack. The app does not invent two extra language entries.

## Shared assets

- `silero_vad.onnx.gz`: required VAD weights. The upstream manifest does not include a runtime SHA-256 for this file. The downloader accepts it only if the resolved HTTPS file endpoint exposes a 64-hex SHA-256 ETag; otherwise installation fails closed.
- `tinylid.bin.gz`: optional spoken-language identification weights, runtime SHA-256 `40237963d6012b31ac8a62a3efe887f0a1a1a07ed6dd99bf0b3e48b739029876`.
- `tinypar.tpar.gz`: optional paragraph segmentation weights; not currently required by the keyboard's live dictation path.

## Integrity and storage

- ASR and TinyLID runtime hashes come from `checkpoints/manifest.json`'s `runtime_sha256` field, not the float32 checkpoint `sha256` field.
- Compressed files are downloaded into an app-private partial file, resumed with HTTP Range where supported, checked before decompression, decompressed to a temporary file, flushed, and atomically renamed.
- Exact transfer size is obtained from HTTPS Content-Length when available. UI displays decimal MB and never treats rounded Hugging Face UI sizes as exact bytes.
- Model bytes are not bundled in the APK. Downloads are user-initiated and remain in the app-private models directory.

## Licensing caveat

The Hugging Face model card advertises Apache-2.0, while the `models/` subtree currently exposes a GPL-3.0 license tag. The upstream repository's model README also states Apache-2.0. Because those metadata sources conflict, AKeyboard does not redistribute model files in APKs or releases. The downloader retrieves files directly from the upstream host, and the app must preserve the upstream notices and make this discrepancy visible until the owner resolves it.

## Official references

- https://huggingface.co/TelegramMessenger/TinyASR/tree/444b8ff/models
- https://huggingface.co/TelegramMessenger/TinyASR/blob/444b8ff/checkpoints/manifest.json
- https://huggingface.co/TelegramMessenger/TinyASR
- https://github.com/dkaraush/tinyasr
