# TinyASR integration

## Pinned upstream

- Rust source: https://github.com/dkaraush/tinyasr
- Source revision: `c2e03f26442ab2e4b9e14c3919a85eede2f86d84`
- API version: 10
- Source license: Apache-2.0.

## Runtime contract

- Input is mono 16 kHz float PCM in [-1, 1].
- TinyASR loads the uncompressed `.tzf` model and Silero VAD ONNX file from app-private storage.
- ASR pack and TinyLID SHA-256 values are runtime hashes and are verified after decompression.
- A model session recognizes exactly one language. TinyLID may choose one language from the loaded model's supported language list. If TinyLID is absent or fails, dictation uses the selected keyboard language.
- All native model and session calls run on one serialized worker thread. Sessions are destroyed before their model handle.
- Audio is captured in memory only. It is not written to disk or sent over the network.

## Android capture and editor integration

- `OfflineSpeechController` captures mono 16 kHz PCM with `AudioRecord`.
- Partial recognition is sent to the active editor using composing text; final recognition commits the completed text.
- Capture start/stop is guarded against overlapping sessions, and the recorder is released in every exit path.
- Microphone dictation is hidden and blocked in password fields.
- Lifecycle-driven stops discard unfinished dictation rather than inserting it into a different editor.

## JNI boundary

`native/src/lib.rs` calls the upstream Rust API directly. It exposes model loading, language enumeration, optional TinyLID loading/detection, session creation, streaming audio, finalization, and destruction. The native engine owns the model and drops any active session before freeing the model handle.

## Release verification

The source integration is not declared production-verified until the final native build passes for every declared ABI and device tests cover model loading, partial/final output, permission denial, interruptions, repeated session teardown, and low-memory behavior.
