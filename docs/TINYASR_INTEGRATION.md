# TinyASR integration

## Pinned upstream

- Repository: https://github.com/dkaraush/tinyasr
- Pinned revision: `c2e03f26442ab2e4b9e14c3919a85eede2f86d84`
- API version inspected: 10
- License at the pinned revision: Apache-2.0 (the upstream LICENSE, Cargo metadata and README agree after the upstream license correction commit).

## Runtime contract

- ASR input: mono 16 kHz float samples in [-1, 1].
- Load the uncompressed `.tzf` model and Silero VAD ONNX from app-private files.
- The downloaded `.tzf.gz` asset must be SHA-256 verified before decompression; the decompressed file is then atomically installed.
- A session takes exactly one language code. For automatic language selection, use TinyLID with the installed candidate language set, then pass its single result to the session constructor.
- The engine object and all sessions are confined to one serialized worker thread. Do not invoke a session concurrently.
- Destroy each session before destroying its model handle.

## JNI boundary

`native/src/lib.rs` uses the upstream Rust API directly, not a substitute recognizer. It exposes model load, session start, streaming audio push, finalization, and model destruction. The native handle owns the model and guarantees session teardown before model release.

## Not yet release-verified

The JNI bridge is source-integrated but is not considered complete until CI compiles all selected Android ABIs and a device test verifies model loading, partial output, final output, repeated session creation/destruction, and low-memory behavior.
