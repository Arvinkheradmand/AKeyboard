# Compatibility matrix

| Area | Declared baseline | Verification status |
|---|---:|---|
| Android app shell | Android 5.0 / API 21 | Build/device matrix pending |
| InputMethodService | API 21 | Source implemented; device matrix pending |
| Custom keyboard view | API 21 | Source implemented; rotation/density matrix pending |
| Android target | Android 17 / API 37 | SDK target configured |
| Android 18 / API 38 | Preview at research date | Not targeted |
| TinyASR native engine | Per-ABI build required | JNI source pinned; CI/device verification pending |
| Speech model packs | Per-package mapping | Manifest not published until upstream metadata is fully verified |
| Emoji font fallback | Android platform dependent | Noto assets not yet bundled; old-version rendering pending |

A feature is marked verified only after an actual build or runtime test has passed on the named API/ABI. Installing on a newer device does not prove Android 5 compatibility.
