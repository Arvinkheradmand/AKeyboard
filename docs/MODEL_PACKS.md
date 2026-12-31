# TinyASR runtime model inventory

The app registers the 38 grouped ASR packs available at the pinned Hugging Face revision:

`444b8ff30da9237f4b0e9532bf483d158dde40cb`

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

The registry names 73 distinct base language codes. Upstream describes 75 language/script variants. These counts are not interchangeable. The loaded model's `Models::langs()` output is authoritative at runtime.

## Shared files

- `silero_vad.onnx.gz`: required by TinyASR. No runtime SHA-256 is listed in the upstream manifest. The app accepts this asset only when the HTTPS response exposes a 64-hex SHA-256 ETag for the compressed file.
- `tinylid.bin.gz`: optional spoken-language identification model. Runtime SHA-256: `40237963d6012b31ac8a62a3efe887f0a1a1a07ed6dd99bf0b3e48b739029876`.
- `tinypar.tpar.gz`: paragraph formatting model, not required by the keyboard's live dictation path.

## Integrity and storage

- ASR and TinyLID hashes are the `runtime_sha256` values from upstream `checkpoints/manifest.json`. They are checked against the decompressed runtime file, not the compressed transfer archive.
- If a package has no runtime hash, the compressed archive must have a 64-hex SHA-256 ETag or the install is rejected.
- Downloads use an app-private partial file, HTTP Range resume, transfer-size validation where available, SHA-256 verification, gzip integrity checks, a bounded expanded size, fsync, and atomic rename.
- Exact download size is displayed when the HTTPS server exposes Content-Length or Content-Range. The UI caches size metadata for 30 days and displays decimal MB.
- Model bytes are not bundled in the APK.

## Licensing caveat

The model card and model README state Apache-2.0, but the model subtree currently shows a GPL-3.0 license tag. AKeyboard does not redistribute model weights. This discrepancy must be resolved upstream before model-weight redistribution.

## Official sources

- https://huggingface.co/TelegramMessenger/TinyASR/tree/444b8ff30da9237f4b0e9532bf483d158dde40cb/models
- https://huggingface.co/TelegramMessenger/TinyASR/blob/444b8ff30da9237f4b0e9532bf483d158dde40cb/checkpoints/manifest.json
- https://huggingface.co/TelegramMessenger/TinyASR
- https://github.com/dkaraush/tinyasr
