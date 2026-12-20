# LUMAVEYRA 1.2.0 — integrated AI beta

## Included in this build
- Neon Vision interface with Living Aurora ambient background and full motion effects.
- Reduced-motion preference pauses ambient background animation.
- Existing Vision Core logo and current app navigation retained.
- Personal Display Studio keeps adjustable text size, spacing, contrast, warmth, text definition, edge clarity, letter spacing and motion.
- Completing the eight-part visual-comfort assessment generates a local starting profile. When the Cloudflare endpoint is configured, the app also requests an AI-generated profile, validates the returned values and applies them to LUMAVEYRA's own display experience.
- LUMAVEYRA Guide connects to Cloudflare Workers AI for live guidance and falls back to offline guidance when the service is unavailable.
- Cloudflare Worker exposes health, guide and assessment-profile endpoints.
- GitHub Actions validates the Android app and Worker bundle; the main-branch deployment workflow deploys the Worker, verifies health, stores its URL as a repository variable and triggers a fresh Android build.

## Privacy and safety
- Only the Guide question and current app-local display preference values, or the eight assessment selections for profile generation, are sent to the backend.
- Screen contents, saved profiles, contacts and identity details are not sent.
- The Worker does not persist prompts or responses and marks responses as no-store.
- AI-created values are bounded and validated before the app applies them.
- The assessment is a reading-comfort preference exercise, not a clinical eye test, diagnosis or prescription.

## Known limitations before public launch
- Individual user authentication is not implemented. This is a private-beta baseline with per-IP rate limiting, not a complete public identity and abuse-prevention system.
- The AI can adjust LUMAVEYRA's own preview and reading experience. It cannot freely redesign every third-party Android app or bypass Android permissions.
- Applying Android system font size uses the supported system setting and may not affect every app.
- Workers AI usage is subject to Cloudflare's current included allocation and model pricing.
- A successful CI build is not proof of physical-device testing. Install and smoke-test on a real Android device before calling this release device-verified.

## Release status
- Version: 1.2.0 (versionCode 20)
- Android CI build: passed; installable `lumaveyra-debug-apk` artifact is available from GitHub Actions run 50637546916.
- Cloudflare Worker bundle dry-run: passed on the latest branch commit.
- Live Worker deployment and the final APK with the deployed AI URL: pending merge to `main`; the deployment workflow will trigger that build automatically.
- Physical device verification: pending.
