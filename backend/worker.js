/**
 * LUMAVEYRA Visual Intelligence AI gateway.
 * Deploy as a Cloudflare Worker. Configure AI_API_URL, AI_API_KEY and AI_MODEL as Worker secrets/vars.
 * The mobile app calls POST /vision; provider credentials remain server-side.
 */
export default {
  async fetch(request, env) {
    if (request.method !== "POST" || new URL(request.url).pathname !== "/vision") {
      return new Response("Not found", { status: 404 });
    }
    if (!env.AI_API_URL || !env.AI_API_KEY || !env.AI_MODEL) {
      return Response.json({ error: "AI backend is not configured" }, { status: 503 });
    }

    let input;
    try {
      input = await request.json();
    } catch {
      return Response.json({ error: "Invalid JSON" }, { status: 400 });
    }
    const question = typeof input.question === "string" ? input.question.trim().slice(0, 2000) : "";
    const profile = typeof input.profile === "string" ? input.profile.slice(0, 200) : "";
    if (!question) return Response.json({ error: "A question is required" }, { status: 400 });

    const upstream = await fetch(env.AI_API_URL, {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${env.AI_API_KEY}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model: env.AI_MODEL,
        messages: [
          {
            role: "system",
            content: "You are LUMAVEYRA Visual Intelligence. Offer cautious, practical suggestions for digital reading comfort and visual presentation. Do not diagnose eye conditions, prescribe treatment, or claim to measure eyesight. Explain that user preferences are not a clinical eye test. Never claim to change third-party apps or Android settings unless the platform supports it."
          },
          {
            role: "user",
            content: `Question: ${question}\nUser-selected visual profile (preference values only): ${profile}`
          }
        ],
        temperature: 0.3
      })
    });
    if (!upstream.ok) {
      return Response.json({ error: "AI provider request failed" }, { status: 502 });
    }
    const result = await upstream.json();
    const answer = result?.choices?.[0]?.message?.content;
    if (typeof answer !== "string" || !answer.trim()) {
      return Response.json({ error: "AI provider returned no answer" }, { status: 502 });
    }
    return Response.json({ answer: answer.slice(0, 6000) });
  }
};
