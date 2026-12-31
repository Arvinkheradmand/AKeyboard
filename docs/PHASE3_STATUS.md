# Phase 3 — Professional typography and rendering

## Implementation

- Added a lazy, cached, writing-system-aware font resolver.
- Kept Vazirmatn for Persian and added dedicated Noto font faces for Arabic, Urdu, Devanagari, Bengali, Thai, Tamil, Korean, Japanese, Simplified and Traditional Chinese, Hebrew, Armenian, and Georgian.
- Added a pinned Google Fonts source revision and build-time provisioning of the selected font assets with TTF header/size validation and retry-safe temporary downloads.
- Preserved Android's native fallback for other scripts and as a non-crashing fallback if an optional font asset cannot be loaded.
- Added locale-aware text paint selection so language-specific glyph shaping and typographic behavior are selected per active keyboard profile.
- Kept font loading lazy; only the currently selected language's font is loaded into the process cache.

## Validation policy

No build, test, emulator, or workflow was run for this phase. Full automated and device validation remains intentionally reserved for Phase 7.
