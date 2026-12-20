# LUMAVEYRA Visual Intelligence AI gateway

This is the server-side integration for the optional live AI feature. The Android app contains no provider API key. It sends a short user-entered question and the selected visual preference values to this HTTPS endpoint only after the user taps **Ask AI Vision**.

## Deploy

1. Create a Cloudflare Worker.
2. Deploy `worker.js` from this folder.
3. Set Worker variables/secrets:
   - `AI_API_URL`: your provider's OpenAI-compatible chat-completions endpoint.
   - `AI_API_KEY`: provider key, stored as a Worker secret (never in GitHub or the APK).
   - `AI_MODEL`: model identifier supported by your provider.
4. Add a Cloudflare rate-limiting rule for the Worker route before public use. Monitor usage and configure provider spending limits.
5. Build Android with the HTTPS Worker base URL:
   `gradle assembleDebug -PVISION_AI_ENDPOINT=https://YOUR-WORKER.workers.dev`

The app calls `POST {endpoint}/vision` and expects JSON `{"answer":"..." }`.

## Privacy and limitations

- The gateway receives only the submitted question and selected display preference values.
- Do not send screenshots, screen contents, medical records, or identifying details.
- The service gives general digital readability suggestions, not eye diagnoses or prescriptions.
- The AI feature remains unavailable until this Worker is deployed, configured, rate-limited and built into the app using its HTTPS endpoint.
