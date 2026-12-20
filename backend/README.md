# LUMAVEYRA Visual Intelligence AI gateway

This Cloudflare Worker is the server-side AI gateway used by the Android app. The APK contains **no AI provider key**. The app sends only the text the user submits and their selected visual preference values when they tap **Ask AI Vision**.

## Deploy to Cloudflare

1. Sign in to Cloudflare and open **Workers & Pages**.
2. Create a Worker named `lumaveyra-vision`.
3. Deploy the contents of `worker.js` (or deploy this folder with Wrangler).
4. In the Worker settings, add these values:
   - `AI_API_URL` — your AI provider's OpenAI-compatible chat-completions HTTPS endpoint.
   - `AI_MODEL` — a model identifier supported by that provider.
   - `AI_API_KEY` — add this using **Secrets**, not a plain variable. Never put it in GitHub, source files, screenshots or the Android app.
5. Add the rate-limit binding shown in `wrangler.toml`. The Worker fails closed if the binding is missing. The included starting limit is 20 requests per IP per minute; adjust it to suit testing and your provider's budget.
6. Deploy, then check `https://YOUR-WORKER.workers.dev/health`. It should return an online status.
7. Configure a provider spending limit/usage alert as well. Cloudflare rate limiting is a basic abuse guard, not a complete user-account quota system.

### Build the Android app against the deployed Worker

Use the HTTPS base URL (no trailing `/vision`):

```bash
gradle assembleDebug -PVISION_AI_ENDPOINT=https://YOUR-WORKER.workers.dev
```

The Android client calls `POST {endpoint}/vision` and expects JSON `{"answer":"..." }`.

## Security controls in this prototype

- Provider key is held only as a Cloudflare Worker secret.
- HTTPS is required for the provider URL and Android endpoint.
- Cloudflare edge rate limiting is applied per connecting IP; client-supplied forwarded-IP headers are not trusted.
- Request body is size-limited; question and preference fields are bounded.
- Provider calls have a timeout and responses/errors are sanitised.
- Responses are marked no-store; the Worker does not persist submitted text.
- No permissive browser CORS policy is enabled; this endpoint is intended for the Android client.
- Health check reveals service status only, not secret/configuration values.

## Privacy and product limits

The gateway receives only the question explicitly submitted in Reader and the selected preference values. This version does not upload screenshots, whole-screen contents, medical records or identifying details. Avoid entering sensitive personal information.

AI suggestions are general digital readability guidance, not an eye diagnosis, prescription or substitute for an optician. Android does not permit this app to arbitrarily redraw every other app's text; supported use is within LUMAVEYRA Reader and Android features the user explicitly enables.

## Prototype readiness checklist

- [ ] Deploy Worker and confirm `/health`.
- [ ] Set `AI_API_URL`, `AI_MODEL` and secret `AI_API_KEY`.
- [ ] Confirm rate-limit binding is present and deployed.
- [ ] Build Android with the deployed HTTPS endpoint.
- [ ] Ask AI Vision in Reader and confirm a recommendation returns.
- [ ] Test invalid payload, missing configuration and rate limiting.
