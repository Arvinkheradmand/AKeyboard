# Upstream research references

This project studies upstream architecture and algorithms but does not copy GPL-licensed source files into AKeyboard.

- OpenBoard: https://github.com/openboard-team/openboard
  - GPL-3.0. Used as a design reference for dictionary facilitation, suggestion ranking, correction thresholds, word composition, and n-gram context.
- CleverKeys: https://github.com/tribixbite/CleverKeys
  - GPL-3.0. Reviewed for on-device typing architecture, gesture decoding, and clipboard-history interaction patterns.
- Android Open Source Project LatinIME: https://android.googlesource.com/platform/packages/inputmethods/LatinIME/
  - Reviewed as the platform reference for Android IME input processing and spell-checker integration.
- Easy Clipboard: https://github.com/Qutaiba-Khader/easy-clipboard
  - Reviewed for user-facing clipboard history patterns such as full-item preview, selection, and deletion.

The AKeyboard suggestion ranker and clipboard storage implementation are independently written. Before any future source-code reuse, the exact upstream file license and compatibility with the AKeyboard repository license must be checked, and required notices must be added.


## Visual design research

- SoftKeys: https://github.com/Public-Bytes/softkeys
  - Reviewed its real Android screenshots and iOS-inspired layout description: continuous key rows, one wide space bar, restrained neutral palette, and separate light/dark themes. Repository metadata currently reports no SPDX license identifier; no source code is copied.
- Stark Keyboard: https://github.com/Stark-iindustries/stark-keyboard
  - Reviewed its iPhone-style theme approach and key drawing architecture. GPL-3.0; used as a visual/architectural reference only, with no GPL source copied into AKeyboard.
- BlurKeyboardSample: https://github.com/lucf15/BlurKeyboardSample
  - Reviewed the iOS 27-inspired blur presentation and fallback behavior. Apache-2.0; the sample explicitly notes it is not an exact reproduction and is not a full keyboard.
- MaKeeb: https://github.com/MaKeeb/app
  - Reviewed its shared keyboard render-model architecture and platform-specific rendering strategy. MIT; used as an architectural reference only.

AKeyboard's current keyboard renderer remains its own Android Canvas implementation. The visual adjustments in this phase are independently authored and do not import the upstream projects' UI source.
