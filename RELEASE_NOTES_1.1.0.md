# LUMAVEYRA 1.1.0 — Release notes

## Visual identity
- Retains the Vision Core eye/iris logo as the app's launcher icon and in-app brand mark.
- Extends the midnight layered interface with luminous cyan focus accents, metallic text, iris-inspired highlights, translucent deep panels and higher-contrast section framing.
- Keeps the interface readable and accessible rather than relying on decorative effects alone.

## Adaptive text clarity
- Adds a persistent Edge clarity control with Natural, Defined, Crisp and Maximum emphasis levels.
- Edge clarity adjusts font weight and preview contrast in LUMAVEYRA's own screens and reading view.
- Existing text size, definition, contrast, line spacing, letter spacing and warmth controls remain available.
- Saved settings remain local on the device.

## Important platform and AI limitations
- Android does not expose a universal text-sharpening API for third-party apps. Edge clarity therefore changes typography and contrast in LUMAVEYRA only; it does not sharpen pixels or rewrite other apps.
- The Guide remains explicitly offline in 1.1.0. No live generative AI backend is configured, and offline rule-based guidance is not described as AI.
- A real AI service requires a secure server-side integration, provider credentials stored as deployment secrets, privacy disclosures and network/security testing. No API secret should be embedded in the Android APK.

## Validation
- GitHub Actions builds the debug APK automatically after the source commits.
- A successful CI build confirms compilation and packaging only. Physical Samsung device testing is still required before calling the release fully validated.
