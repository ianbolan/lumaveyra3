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
    const isCoach = url.pathname === "/v1/coach";
    const isRecommendation = url.pathname === "/v1/recommendation";
    if ((!isCoach && !isRecommendation) || request.method !== "POST") {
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

    let body: { question?: unknown; preferences?: unknown; answers?: unknown };
    try {
      const parsed: unknown = JSON.parse(raw);
      if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) {
        return json({ error: "The request body must be a JSON object." }, 400);
      }
      body = parsed as { question?: unknown; preferences?: unknown; answers?: unknown };
    } catch {
      return json({ error: "Invalid JSON request." }, 400);
    }

    if (isRecommendation) {
      const answerLimits = [3, 2, 3, 2, 2, 3, 3, 3];
      if (!Array.isArray(body.answers) || body.answers.length !== answerLimits.length ||
          !body.answers.every((value, index) => Number.isInteger(value) && value >= 0 && value <= answerLimits[index])) {
        return json({ error: "The assessment answers are invalid." }, 400);
      }
      const labels = [
        ["Smallest sample comfortable", "Second sample comfortable", "Only larger samples comfortable", "Need the largest sample"],
        ["All character groups look clear", "Some characters look similar", "Several characters are hard to distinguish"],
        ["Dark text on a light background", "Light text on a dark background", "Very strong contrast", "Softer contrast is easier"],
        ["Colour samples look distinct", "Some colours look similar", "Several colours are difficult to distinguish"],
        ["Follow each line easily", "Sometimes lose my place", "Need more space between lines"],
        ["Regular weight is clearest", "Medium weight is clearest", "Bold weight is clearest", "No strong preference"],
        ["Compact line spacing is easiest", "Balanced line spacing is easiest", "Wide line spacing is easiest", "No strong preference"],
        ["Tight letter spacing is clearest", "Balanced letter spacing is clearest", "Wider letter spacing is clearest", "No strong preference"],
      ];
      const selected = (body.answers as number[]).map((answer, index) => ({
        area: ["reading size", "character definition", "contrast", "colour separation", "line tracking", "text weight", "line spacing", "letter spacing"][index],
        response: labels[index][answer],
      }));
      try {
        const result = await env.AI.run(MODEL, {
          messages: [
            {
              role: "system",
              content: "You create an app-local reading-comfort preference profile for LUMAVEYRA. This is not an eye test, eyesight measurement, diagnosis or medical prescription. Use the assessment answers only as comfort preferences. Return only one valid JSON object with keys settings and explanation. settings must contain integer text (14-30), spacing (0-4), contrast (0-3), warmth (0-100), definition (0-3), tracking (0-4), sharpness (0-3), edgeBoost (0-4), weightBoost (0-4), characterGap (0-4), lineGap (0-4), filterMode (0-4), and boolean motion and focusMode. Use filterMode 0 neutral, 1 warm, 2 soft amber, 3 cool blue, 4 greyscale-style. Prefer gradual, comfortable settings, not extreme values. Do not claim to change Android or other apps.",
            },
            {
              role: "user",
              content: 'Create the best starting display profile from these responses: ' + JSON.stringify(selected) + '. Return JSON only with settings and explanation keys. Example shape: { "settings": { "text": 19, "spacing": 2, "contrast": 2, "warmth": 0, "motion": false, "definition": 2, "tracking": 1, "sharpness": 2, "edgeBoost": 2, "weightBoost": 2, "characterGap": 1, "lineGap": 2, "focusMode": false, "filterMode": 0 }, "explanation": "Short explanation" }',
            },
          ],
          max_completion_tokens: 400,
          temperature: 0.15,
          store: false,
        }) as { response?: string; choices?: Array<{ message?: { content?: string } }> };
        const generated = typeof result?.response === "string"
          ? result.response
          : result?.choices?.[0]?.message?.content || "";
        const start = generated.indexOf("{");
        const end = generated.lastIndexOf("}");
        if (start < 0 || end <= start) throw new Error("No JSON profile returned.");
        const parsed = JSON.parse(generated.slice(start, end + 1)) as {
          settings?: Record<string, unknown>;
          explanation?: unknown;
        };
        const s = parsed.settings || {};
        const bounded = (key: string, min: number, max: number): number | null => {
          const value = s[key];
          return typeof value === "number" && Number.isInteger(value) && value >= min && value <= max ? value : null;
        };
        const settings = {
          text: bounded("text", 14, 30),
          spacing: bounded("spacing", 0, 4),
          contrast: bounded("contrast", 0, 3),
          warmth: bounded("warmth", 0, 100),
          definition: bounded("definition", 0, 3),
          tracking: bounded("tracking", 0, 4),
          sharpness: bounded("sharpness", 0, 3),
          edgeBoost: bounded("edgeBoost", 0, 4),
          weightBoost: bounded("weightBoost", 0, 4),
          characterGap: bounded("characterGap", 0, 4),
          lineGap: bounded("lineGap", 0, 4),
          filterMode: bounded("filterMode", 0, 4),
          focusMode: typeof s.focusMode === "boolean" ? s.focusMode : null,
          motion: typeof s.motion === "boolean" ? s.motion : null,
        };
        if (Object.values(settings).some(value => value === null)) throw new Error("Invalid profile values.");
        const explanation = typeof parsed.explanation === "string"
          ? parsed.explanation.slice(0, 600)
          : "A balanced starting profile based on your selected reading preferences.";
        return json({ settings, explanation, mode: "live-ai", model: MODEL });
      } catch {
        return json({ error: "The AI could not create a valid profile. Your local assessment recommendation is still available." }, 503);
      }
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
