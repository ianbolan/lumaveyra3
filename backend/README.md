# LUMAVEYRA AI backend

Cloudflare Worker API for LUMAVEYRA Guide.

## Routes

- `GET /health` — health check; no AI inference.
- `POST /v1/coach` — sends a bounded question and app-local display preference values to Cloudflare Workers AI.

## Security and privacy baseline

- Workers AI is accessed through a server-side binding. No AI provider key is included in the Android APK.
- The Worker applies Cloudflare's per-client-IP rate-limit binding (12 requests per 60 seconds; Cloudflare documents these limits as approximate and location-scoped).
- Request size, question length, content type and fields are validated.
- The Worker does not write prompts or answers to a database and does not log request content.
- Responses are marked `no-store`; security headers are set.
- The Android client sends only the question and current app-local preference values. It does not send screen contents, contacts, names or saved profile history.

This is a private-beta baseline, not a complete public-launch identity system. It does not yet authenticate individual users. Before a public release, add user sign-in and verify short-lived identity tokens at the Worker; do not put a shared API secret in the APK.

## Model and cost

The Worker currently uses Cloudflare Workers AI model `@cf/qwen/qwen3.8-27b`. Workers AI usage is subject to the Cloudflare account's current included allocation and pricing. Monitor usage and configure spending limits before inviting a large beta group.

## Deploy

The GitHub Actions workflow `.github/workflows/deploy-ai-backend.yml` deploys this Worker from `main`. It requires repository Actions secrets:

- `CLOUDFLARE_API_TOKEN`
- `CLOUDFLARE_ACCOUNT_ID`

The API token must be allowed to deploy Workers. The Worker AI binding is declared in `wrangler.toml`.

After the first deployment, copy the Worker HTTPS URL (for example, the URL ending in `.workers.dev`) into the GitHub repository variable `LUMAVEYRA_API_BASE_URL`. The Android build workflow injects that URL into the app at build time. Do not add API tokens or other credentials to this variable.
