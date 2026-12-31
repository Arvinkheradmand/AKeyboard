# Phase 6 — Voice, settings, and final quality

## Implemented

- Speech language is now independent from keyboard language. Users can follow the keyboard language, choose a fixed speech language from the installed TinyASR catalog, or request automatic detection within a compatible model pack.
- Automatic detection chooses an already-installed compatible pack first, otherwise the broadest catalog pack that includes the keyboard language. It uses TinyLID only when the identifier model is installed and loaded; otherwise it safely falls back to the keyboard language.
- Dictation key displays an active stop state while recording. Existing partial/final recognition, microphone permission checks, local model verification, and graceful engine/model failure paths remain integrated.
- Voice typing can be disabled independently in settings.
- Keyboard appearance now supports system, light, and dark modes independently of the app theme.
- Key-label scale is adjustable and bounded to avoid unbounded text growth.
- Existing haptics and key-sound settings remain available alongside the new appearance controls.
- Privacy controls independently disable clipboard history and session-only personalized next-word learning. Clipboard history is cleared from memory when disabled or when a new input session starts in a sensitive field.
- Sensitive fields suppress dictation, clipboard capture/display, and suggestions. Audio remains in memory and model downloads remain explicit user actions.
- New controls and labels are localized in English, Persian, and Arabic.

## Boundaries

- Automatic speech-language detection is limited to the language codes provided by the compatible installed ASR model pack; it is not universal language identification.
- A fixed speech language requires the corresponding TinyASR pack and shared VAD model to be installed. The app does not download speech models automatically while typing.
- The active dictation key stops the current capture; tapping it again starts a fresh recognition session. It does not preserve a native recognition session across a pause.
- No build, test, emulator, instrumentation, or CI workflow was run. Those checks remain reserved for Phase 7.
