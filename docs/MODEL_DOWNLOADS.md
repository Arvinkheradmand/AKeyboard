# Model download and installation contract

The Android model manager exposes the 38 grouped ASR packs and the shared TinyASR speech assets from one immutable upstream model revision.

## Transfer and installation

- Model URLs must use HTTPS and the official Hugging Face host.
- Model identifiers and filenames are validated; path separators and traversal filenames are rejected.
- The downloader uses app-private partial files and resumes with HTTP Range when the server supports it.
- A stale or invalid resume range is discarded and restarted once. Unexpected response ranges fail closed.
- Pause retains the partial archive. Cancel removes it. Retry resumes or restarts based on the server response.
- Exact transfer size is read from Content-Length or Content-Range when available. The UI displays decimal MB and caches size metadata for 30 days.
- Available private storage is checked before starting a transfer. Decompression has a bounded maximum output size.
- ASR and TinyLID runtime SHA-256 values are verified against the decompressed model file.
- The VAD asset has no runtime hash in the upstream manifest. Its compressed archive is accepted only if the HTTPS response provides a 64-hex SHA-256 ETag; otherwise installation is rejected.
- GZIP integrity is checked during extraction. The output is written to a temporary file, synced, and atomically renamed into place.
- Model files are stored under the app-private `files/models` directory and are never included in the APK.

## Current limitations

- Exact size cannot be displayed before transfer when the upstream endpoint omits both Content-Length and Content-Range.
- Model-weight licensing metadata conflicts between the upstream model card/README and the `models/` subtree. AKeyboard does not redistribute the weights.
- Pause/resume, corrupt archive, invalid range, low-storage, and device-memory cases still require final automated and device validation.
