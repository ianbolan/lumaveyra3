# LUMAVEYRA AI backend

Cloudflare Worker API for LUMAVEYRA Guide.

## Routes

- `GET /health` — health check; no AI inference.
- `POST /v1/coach` — sends a bounded question and app-local display preference values to Cloudflare Workers AI.
- `POST /v1/recommendation` — uses the user's eight visual-comfort assessment choices to generate a validated app-local starting profile.

## Security and privacy baseline

- Workers AI is accessed through a server-side binding. No AI provider key is included in the Android APK.
- The Worker applies Cloudflare's per-client-IP rate-limit binding (12 requests per 60 seconds; Cloudflare documents these limits as approximate and location-scoped).
- Request size, question length, content type and fields are validated.
- The Worker does not write prompts or answers to a database and does not log request content.
- Responses are marked `no-store`; security headers are set.
- The Android client sends only the question and current app-local preference values for Guide requests, or the eight selected assessment answers for profile generation. It does not send screen contents, contacts, names, medical records or saved profile history.

This is a private-beta baseline, not a complete public-launch identity system. It does not yet authenticate individual users. Before a public release, add user sign-in and verify short-lived identity tokens at the Worker; do not put a shared API secret in the APK.

## Model and cost

The Worker currently uses Cloudflare Workers AI model `@cf/google/gemma-4-26b-a4b-it`. Cloudflare currently lists this model at $0.10 per million input tokens and $0.30 per million output tokens. Any included allowance and account billing rules still apply; monitor usage and configure spending limits before inviting a large beta group.

## Deploy

The GitHub Actions workflow `.github/workflows/deploy-ai-backend.yml` deploys this Worker from `main`. It requires repository Actions secrets:

- `CLOUDFLARE_API_TOKEN`
- `CLOUDFLARE_ACCOUNT_ID`

The API token must be allowed to deploy Workers. The Worker AI binding is declared in `wrangler.toml`.

After deployment, the workflow verifies the Worker health endpoint, saves the HTTPS Worker URL as the GitHub repository variable `LUMAVEYRA_API_BASE_URL`, and automatically triggers a fresh Android build with live AI enabled. Do not put API tokens or other credentials in this variable.
