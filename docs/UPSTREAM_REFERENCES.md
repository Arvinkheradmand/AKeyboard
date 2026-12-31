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
