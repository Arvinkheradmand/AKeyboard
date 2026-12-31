# iOS 26 keyboard visual research

Research date: 2026-12-31.

## Reference observations

The inspected light-mode references show a cool light-gray keyboard bed, white rounded keycaps, subtle key elevation, a three-part suggestion strip, and a bottom control row with language/emoji access and dictation. The dark-mode reference uses a near-black bed with charcoal keycaps and light labels while retaining the same basic row hierarchy.

The keyboard should be recreated with original drawing code and platform fonts, not by copying screenshots or extracting Apple assets.

## Reference links

- Apple Support, iOS 26 keyboard switching and language management: https://support.apple.com/en-gb/guide/iphone/iph73b71eb/26/ios/26
- Apple Support, typing with the onscreen keyboard and language-specific candidate behavior: https://support.apple.com/en-asia/guide/iphone/iph3c50f96e/26/ios/26
- Apple Support, iOS keyboard settings and one-handed layout selection: https://support.apple.com/en-gb/guide/iphone/iph3c50f96e/ios
- Light-mode visual reference: https://immagini.trovaprezzi.it/magazine/2026/03/ios-26-4-tastiera-migliorata.jpg
- Dark-mode visual reference: https://www.donanimhaber.com/images/images/haber/203423/src/apple-iphone-lardaki-klavye-sorununu-yillar-sonra-cozdu203423_0.jpg
- iOS 26 keyboard one-handed controls: https://mcmw.abilitynet.org.uk/how-to-enable-the-one-handed-keyboard-in-ios-26-on-your-iphone-or-ipad

## Design measurements and behavior to reproduce

Use responsive proportions rather than screenshot pixel values:

- Three alphabet rows plus a distinct bottom control row.
- A compact suggestion strip above the alphabet rows, with three balanced candidate areas.
- A wider space key and weighted modifier/action keys in the bottom row.
- Rounded keycaps, modest separation, restrained shadows in light mode, and clear pressed feedback.
- Dark mode should change both the keyboard bed and keycaps, not merely invert text.
- Layout geometry must be recalculated from actual available width, height, orientation, and density.
- Language switching, emoji access, and one-handed layout controls must remain reachable without colliding with system navigation.
- Arabic-script layouts require proper RTL ordering and candidate presentation. The available iOS 26 Persian screenshot evidence was insufficient to claim exact key ordering; validate against a physical iPhone and authoritative locale layout data before calling it a faithful reproduction.

## Scope and legal boundary

This is a design reference, not a license to reuse Apple artwork. AKeyboard must use independently authored vector/canvas drawing, open fonts, and original interaction code.
