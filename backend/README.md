# LUMAVEYRA Visual Intelligence AI gateway

This Cloudflare Worker is the server-side AI gateway used by the Android app. The APK contains **no AI provider key**. The app sends text only when the user explicitly submits it to the AI feature, together with the selected visual preference values.

## Automated deployment from GitHub

The repository includes `.github/workflows/deploy-ai-backend.yml`. It deploys this Worker when backend files change on the `lumaveyra-1.2-visual-intelligence` branch, or when manually started from GitHub Actions.

Before the first deployment, add these five GitHub Actions repository secrets under **GitHub → repository Settings → Secrets and variables → Actions → New repository secret**:

| Secret name | What it contains |
|---|---|
| `CLOUDFLARE_API_TOKEN` | Cloudflare API token scoped to the account with permission to edit/deploy Workers |
| `CLOUDFLARE_ACCOUNT_ID` | Cloudflare account ID |
| `AI_API_URL` | HTTPS OpenAI-compatible chat-completions endpoint for the AI provider |
| `AI_MODEL` | Model identifier supported by that provider |
| `AI_API_KEY` | Provider API key; the deployment workflow installs it as a Worker secret |

**Never paste any of these values into ChatGPT or commit them to the repository.** The Cloudflare token should be restricted to the single account and Workers deployment permissions. Cloudflare documents the required CI credentials and permissions here: https://developers.cloudflare.com/workers/ci-cd/external-cicd/github-actions/

Once all five secrets exist, open **Actions → Deploy LUMAVEYRA AI backend → Run workflow**. A successful run deploys the Worker named `lumaveyra-vision`. Check the deployment log for the generated `workers.dev` URL, then visit `https://YOUR-WORKER.workers.dev/health`. It should return an online status.

## Runtime configuration

The workflow sets `AI_API_URL`, `AI_MODEL` and `AI_API_KEY` on the Worker during deployment. The API key is sent to Cloudflare as a Worker secret, not embedded in the app or source.

The Worker also requires the `RATE_LIMITER` binding in `wrangler.toml`. The included starting limit is 20 requests per IP per minute. Keep provider spending limits/alerts enabled; rate limiting is only a basic abuse guard.

## Build the Android app against the deployed Worker

Use the HTTPS base URL (no trailing `/vision`):

```bash
gradle assembleDebug -PVISION_AI_ENDPOINT=https://YOUR-WORKER.workers.dev
```

The Android client currently calls `POST {endpoint}/vision` and expects JSON `{"answer":"..." }`.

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

The gateway receives only the question explicitly submitted in the AI feature and the selected preference values. This version does not upload screenshots, whole-screen contents, medical records or identifying details. Avoid entering sensitive personal information.

AI suggestions are general digital readability guidance, not an eye diagnosis, prescription or substitute for an optician. Android does not permit this app to arbitrarily redraw every other app's text; supported use is within LUMAVEYRA Reader and Android features the user explicitly enables.

## Prototype deployment checklist

- [ ] Add the five GitHub Actions secrets above.
- [ ] Run the deployment workflow and confirm it succeeds.
- [ ] Confirm `/health` returns online.
- [ ] Build Android with the deployed HTTPS endpoint.
- [ ] Ask AI Vision in Reader and confirm a recommendation returns.
- [ ] Test invalid payload, missing configuration and rate limiting.
