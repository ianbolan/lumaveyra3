# LUMAVEYRA product roadmap and release rules

## Permanent brand standard
- Vision Core (Design 1) is the approved, permanent company mark. Do not redesign, replace, recolour arbitrarily, or substitute another logo in later releases.
- Use the approved Vision Core visual language consistently: deep midnight/navy backgrounds, luminous electric cyan/teal, silver-white typography, and restrained iris-inspired amber, green, blue and grey accents.
- Keep the LUMAVEYRA wordmark futuristic, clear and legible. The natural iris colours are brand accents, not a user eye-colour selector.
- Keep the brand lines: “Your Screen. Your Vision. Your Way.” and “Lumanate Your Vision.”

## Release sequence

### Version 0.9 — Adaptive Vision Engine foundation
- Visual readability calibration with clear sample comparisons.
- Personalised starting settings based on the user's responses.
- User-adjustable text size, definition, contrast, spacing and tracking.
- Save and reapply local vision profiles.
- Be explicit that this is a comfort/readability assessment, not a clinical eye test, diagnosis or prescription.

### Version 1.0 — Intelligent Reading Mode
- Establish the permanent Vision Core brand identity across launcher icon, app header, screens and relevant app assets.
- Apply a coherent, polished design system throughout the app, not just the home/header screen.
- Build a usable reading experience for content the user deliberately opens or shares into Lumaveyra.
- Provide readable typography controls: size, weight/definition, line height, letter spacing, contrast and background options.
- Preserve original content and provide a clear way back; do not imply the app can freely restyle every third-party app.
- Keep the existing assessment and saved preferences connected to reading-mode defaults.
- Test on supported Android versions and real devices; document any platform limitations.

### Version 1.1 — Smart Screen Assistance
- Improve Android accessibility-service onboarding and status visibility.
- Add practical reading aids such as magnification/reading focus tools where supported by Android APIs.
- Make permissions, restricted-setting guidance, privacy behaviour and service state clear.
- Never claim universal system-wide control where Android does not provide it.
- Test actual behaviour on Samsung and other supported Android devices.

### Version 1.2 — AI Personalisation
- Add a secure server-side AI integration; never embed private API keys or secrets in the APK or repository.
- Send only the minimum user-approved data needed; explain what is sent, why, retention and controls.
- Make AI connection state visible and distinguish live AI from offline fallback guidance.
- Use feedback and saved preferences to refine suggestions, with user control to review, change or reset them.
- Provide safe fallback behaviour when offline or when the service is unavailable.

## Mandatory engineering and release rules
1. Build in the order above. Do not silently pull 1.1 or 1.2 features into 1.0 merely to inflate the version.
2. Every feature must be functional, accessible, privacy-conscious and tested; no placeholder controls presented as working features.
3. Do not claim a build has been device-tested just because GitHub Actions compiled it.
4. Keep Android platform limits explicit. App-local typography changes are not the same as system-wide changes.
5. Do not call offline rules or scripted responses “live AI”.
6. Preserve the permanent Vision Core logo and visual identity in all future builds unless the owner explicitly changes the brand.
7. Increment Android versionCode for every distributable build and use a clear versionName.
8. Keep user data local unless a clearly explained, user-approved feature requires a secure service.
9. Record known limitations and test results for each release.

## Release acceptance checklist
- [ ] Correct versionCode and versionName.
- [ ] Vision Core logo and approved colours used consistently.
- [ ] No broken navigation or inert controls.
- [ ] Readability settings visibly affect the relevant Lumaveyra experience.
- [ ] Accessibility and privacy statements match actual implementation.
- [ ] GitHub Actions build succeeds.
- [ ] APK is installed and smoke-tested on a physical Android device before calling it device-verified.
- [ ] Known limitations and test status are reported honestly.
