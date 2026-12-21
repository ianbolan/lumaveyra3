# LUMAVEYRA 2.0 release readiness

This is an internal release gate. A checked item requires evidence; a successful compilation alone is not proof of release readiness.

## Current state
- App version label: 2.0.0-beta.1 (private evaluation candidate, not a public release).
- Android package: com.lumaveyra.app.
- AI backend: Cloudflare Worker at the configured LUMAVEYRA endpoint.
- Website: Floot preview; not published.
- Introductory price decision: £0.99 one-time purchase, no subscription. This is a pricing decision, not a working checkout.

## Required before the seven-day beta starts
- [ ] Build the beta APK from the 2.0.0-beta.1 source and confirm CI succeeds.
- [ ] Confirm the APK installs on the Samsung Galaxy S22 without data loss or signature conflicts.
- [ ] Confirm the permanent signing key strategy. Current CI produces a debug APK and is not suitable for public distribution or reliable update continuity.
- [ ] Run a focused smoke test of onboarding, every control, assessment, AI recommendation, AI Guide, saved profile persistence, reader, accessibility permission, live text panel, tint overlay, app background/foreground, rotation, and process restart.
- [ ] Confirm the accessibility permission explanation matches the actual service behavior.
- [ ] Confirm backend health, recommendation and coach endpoints, rate limiting, error handling, and AI-provider availability.
- [ ] Provide the tester with a known build number, install instructions, feedback route and issue log.

## Seven-day private test
- [ ] Day 1: clean install, permissions, onboarding, settings persistence.
- [ ] Day 2: assessment and recommendation; repeat with different answer patterns.
- [ ] Day 3: text size, weight, contrast, warmth, spacing, focus and reduced-motion controls.
- [ ] Day 4: reader, capture flow, live text panel and supported-app compatibility.
- [ ] Day 5: AI Guide, offline fallback, network loss, rate limiting and backend errors.
- [ ] Day 6: Samsung-specific behavior, battery, performance, accessibility conflicts and restart/update behavior.
- [ ] Day 7: review issues, retest fixes, decide whether to extend beta or approve release candidate.

Record device model, Android version, app build number, steps, expected result, actual result and screenshots with personal information hidden. Do not upload private screen text, passwords or personal data in bug reports.

## Required before public sale
- [ ] Permanent release signing key generated and securely backed up by the owner.
- [ ] GitHub Actions signing secrets configured by the owner; never commit keystore files or passwords.
- [ ] Release APK/AAB built and verified with the permanent key; update test from the beta build.
- [ ] Google Play Console account, app listing, screenshots, content rating, target audience, app access instructions and Data safety declarations completed.
- [ ] Google Play Billing one-time product configured at £0.99 and tested in Play's license-testing environment, or another legally and technically complete payment/distribution route selected.
- [ ] Purchase restore/refund/support behavior and customer entitlement handling tested. No payment code is currently present in this app.
- [ ] Full privacy notice completed with the legal data controller, contact details, data categories, purposes, legal bases, processors, retention, rights and complaint route.
- [ ] Final EULA/customer terms, consumer cancellation/refund information and support process completed.
- [ ] Accessibility-service policy review and Play declaration completed. Explain precisely what content is read, why, where it is processed and how users disable it.
- [ ] Security review, dependency review, crash/error review and regression test suite completed.
- [ ] Website legal pages updated to match actual production behavior and commercial terms.
- [ ] Website domain, support contact, download/Play link and SEO/social previews checked.
- [ ] Final owner approval explicitly recorded before publishing or enabling purchases.

## Release decision
The final action must remain manual. Do not publish the website, upload a public release, enable purchases or announce general availability until the owner has completed the seven-day test and explicitly confirms the release candidate.
