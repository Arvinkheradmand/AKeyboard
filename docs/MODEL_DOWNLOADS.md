# Model download and installation contract

The Android model installer now provides:

- HTTPS-only downloads.
- Resume from a retained partial file when the server supports HTTP Range.
- Pause and cancel checks between read chunks.
- Exact expected-byte-count validation.
- SHA-256 validation of the compressed upstream package.
- GZIP extraction into a temporary file.
- File descriptor sync and same-directory atomic rename.
- Cleanup of incomplete extraction and cancelled downloads.

The installer deliberately accepts a `ModelPackage` only when an exact byte count, SHA-256, HTTPS URL, and non-empty language-code list are supplied. It does not invent metadata from rounded Hugging Face UI values.

## Remaining before enabling downloads

1. Retrieve exact byte sizes and SHA-256 values for each upstream file from official Hugging Face file metadata.
2. Verify every pack's embedded language codes against the upstream Rust loader.
3. Publish a versioned manifest pinned to the upstream model revision.
4. Add the user-facing package list, storage accounting, retry controls, and package-level deduplication.
5. Add integration tests for resume, pause, cancel, corrupt hashes, truncated gzip files, and interrupted atomic installs.
