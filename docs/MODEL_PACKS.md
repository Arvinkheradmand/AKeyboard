# TinyASR runtime model inventory

Source inspected: https://huggingface.co/TelegramMessenger/TinyASR/tree/main/models (2026-12-31).

The published directory exposes 38 ASR runtime pack files, plus three shared support assets: Silero VAD, TinyLID, and TinyPar. Several ASR packs contain multiple language codes. Therefore the number of selectable language/script entries is not the number of downloadable files.

## ASR pack filenames

```text
am.tzf.gz
ar.tzf.gz
be.tzf.gz
bg-sr-hr-bs-sl-mk.tzf.gz
bn.tzf.gz
el.tzf.gz
en-es-it-pt.tzf.gz
en-fa.tzf.gz
en-km.tzf.gz
en-ru-uk.tzf.gz
fa.tzf.gz
fr-de.tzf.gz
gu-bn-pa-si-or-as.tzf.gz
he.tzf.gz
hi-mr-ur.tzf.gz
hu-fi-et.tzf.gz
id-ms.tzf.gz
ja.tzf.gz
ka-hy.tzf.gz
kk-ky.tzf.gz
ko.tzf.gz
ku.tzf.gz
lt-lv.tzf.gz
mn.tzf.gz
my.tzf.gz
nl-sv-no-da-is-af.tzf.gz
pl-cs-sk.tzf.gz
ro-sq.tzf.gz
ta-te-kn-ml.tzf.gz
tg.tzf.gz
th-lo.tzf.gz
tk.tzf.gz
tr-az.tzf.gz
tt-ba.tzf.gz
uz.tzf.gz
vi.tzf.gz
yue.tzf.gz
zh.tzf.gz
```

## Shared support assets

- `silero_vad.onnx.gz` — approximately 1.94 MB in the Hugging Face file listing.
- `tinylid.bin.gz` — approximately 3.88 MB.
- `tinypar.tpar.gz` — approximately 715 kB.

## Important verification notes

- The upstream GitHub README says 75 languages and script variants. The Hugging Face model page currently labels the repository as 74 languages. Treat this as an upstream metadata discrepancy, not as permission to invent a 75th entry.
- The Hugging Face directory UI rounds file sizes to one decimal MB. Those values are not exact byte counts and must not be presented as exact sizes in the app.
- The file listing does not expose SHA-256 checksums in the page text. Do not fill checksum fields with guesses. Obtain exact byte size and SHA-256 from the official file metadata/API before enabling a package for download.
- The package filenames are recorded here, but a complete language-to-pack registry must be generated from each model's embedded language metadata and checked against `tinyasr_lang_count` / `tinyasr_lang` at runtime.
- The runtime API accepts exactly one language per session. TinyLID selects one candidate code; it does not turn a multi-language package into a multi-language session.

## Official source

https://huggingface.co/TelegramMessenger/TinyASR/tree/main/models
