interface AiBinding {
  run(model: string, input: Record<string, unknown>): Promise<unknown>;
}
interface RateLimitBinding {
  limit(options: { key: string }): Promise<{ success: boolean }>;
}
interface Env {
  AI: AiBinding;
  API_LIMITER: RateLimitBinding;
}

const MODEL = "@cf/google/gemma-4-26b-a4b-it";
const MAX_QUESTION_CHARS = 1200;
const SYSTEM_PROMPT = `You are LUMAVEYRA Guide, an accessibility and reading-comfort assistant.
Help people explore app-local text size, weight, sharpness/definition, contrast, colour warmth, line spacing, letter spacing and reduced motion.
Use the user's supplied display preferences only to make suggestions. Offer small, reversible changes and encourage comparing the preview at their normal reading distance.
Never diagnose an eye condition, interpret symptoms, prescribe treatment, claim to measure eyesight, or replace an optometrist. If the user mentions sudden vision loss, eye pain, flashes, a curtain/shadow, injury, or other urgent symptoms, advise urgent professional medical assessment.
Be clear that LUMAVEYRA cannot freely redesign other apps or apply unsupported Android-wide changes. Do not claim to have changed settings: explain the user must choose and apply them.
Do not ask for names, addresses, dates of birth, medical records, or other identifying details. Keep the answer concise, practical, supportive and non-judgemental. If asked unrelated questions, briefly explain your role and steer back to visual accessibility.`;

async function readBoundedBody(request: Request, maxBytes: number): Promise<string> {
  const reader = request.body?.getReader();
  if (!reader) return "";
  const chunks: Uint8Array[] = [];
  let total = 0;
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      total += value.byteLength;
      if (total > maxBytes) {
        await reader.cancel();
        throw new RangeError("Request body too large");
      }
      chunks.push(value);
    }
  } finally {
    reader.releaseLock();
  }
  const bytes = new Uint8Array(total);
  let offset = 0;
  for (const chunk of chunks) {
    bytes.set(chunk, offset);
    offset += chunk.byteLength;
  }
  return new TextDecoder().decode(bytes);
}

function json(data: unknown, status = 200): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "cache-control": "no-store, max-age=0",
      "x-content-type-options": "nosniff",
      "referrer-policy": "no-referrer",
      "content-security-policy": "default-src 'none'; frame-ancestors 'none'",
    },
  });
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") {
      return new Response(null, {
        status: 204,
        headers: {
          "access-control-allow-origin": "*",
          "access-control-allow-methods": "GET, POST, OPTIONS",
          "access-control-allow-headers": "content-type",
          "access-control-max-age": "600",
        },
      });
    }

    if (url.pathname === "/health" && request.method === "GET") {
      return json({ ok: true, service: "lumaveyra-ai", status: "ready" });
    }
    if (url.pathname !== "/v1/coach" || request.method !== "POST") {
      return json({ error: "Not found" }, 404);
    }
    if (!request.headers.get("content-type")?.toLowerCase().includes("application/json")) {
      return json({ error: "Content-Type must be application/json" }, 415);
    }

    const clientIp = request.headers.get("cf-connecting-ip") || "unknown-client";
    const rate = await env.API_LIMITER.limit({ key: clientIp });
    if (!rate.success) {
      return json({ error: "Too many requests. Please wait a moment and try again." }, 429);
    }

    const declaredLength = Number(request.headers.get("content-length") || "0");
    if (Number.isFinite(declaredLength) && declaredLength > 8000) {
      return json({ error: "Request is too large." }, 413);
    }
    let raw: string;
    try {
      raw = await readBoundedBody(request, 8000);
    } catch {
      return json({ error: "Request is too large." }, 413);
    }

    let body: { question?: unknown; preferences?: unknown };
    try {
      body = JSON.parse(raw) as { question?: unknown; preferences?: unknown };
    } catch {
      return json({ error: "Invalid JSON request." }, 400);
    }

    if (typeof body.question !== "string") {
      return json({ error: "A question is required." }, 400);
    }
    const question = body.question.trim();
    if (!question || question.length > MAX_QUESTION_CHARS) {
      return json({ error: `Question must be between 1 and ${MAX_QUESTION_CHARS} characters.` }, 400);
    }
    const preferences = typeof body.preferences === "string"
      ? body.preferences.slice(0, 180)
      : "not supplied";

    try {
      const result = await env.AI.run(MODEL, {
        messages: [
          { role: "system", content: SYSTEM_PROMPT },
          {
            role: "user",
            content: `User question: ${question}\nCurrent app-local display preference values: ${preferences}\nGive practical advice only. Do not imply you have changed settings.`,
          },
        ],
        max_completion_tokens: 320,
        temperature: 0.25,
        store: false,
      }) as { response?: string; choices?: Array<{ message?: { content?: string } }> };

      const answer = typeof result?.response === "string"
        ? result.response
        : result?.choices?.[0]?.message?.content;
      if (!answer || !answer.trim()) throw new Error("The model returned an empty answer.");
      return json({ answer: answer.trim(), mode: "live-ai", model: MODEL });
    } catch {
      // Do not log prompts or provider error payloads: the request may contain personal context.
      return json({ error: "The AI service is temporarily unavailable. Please use offline guidance and try again later." }, 503);
    }
  },
};
