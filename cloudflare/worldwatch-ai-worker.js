// WORLDWATCH AI analysis proxy for Cloudflare Workers.
// Add OPENAI_API_KEY as a Worker secret. Never put it in the Android app.
const ALLOWED_ORIGINS = ["https://danshish.github.io", "capacitor://localhost", "http://localhost", "https://localhost"];
const DEFAULT_MODEL = "gpt-6.2-astra";
const cors = (origin) => ({
  "Access-Control-Allow-Origin": ALLOWED_ORIGINS.includes(origin) ? origin : ALLOWED_ORIGINS[0],
  "Access-Control-Allow-Methods": "POST, GET, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type",
  "Vary": "Origin"
});
function reply(data, status = 200, requestOrigin = "") {
  return new Response(JSON.stringify(data), {
    status,
    headers: { ...cors(requestOrigin), "Content-Type": "application/json", "Cache-Control": "no-store" }
  });
}
export default {
  async fetch(request, env) {
    const origin = request.headers.get("Origin") || "";
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: cors(origin) });
    if (origin && !ALLOWED_ORIGINS.includes(origin)) return reply({ error: "Origin not allowed." }, 403, origin);
    const url = new URL(request.url);
    if (request.method === "GET" && url.pathname === "/health") {
      return reply({ ok: true, service: "WORLDWATCH AI proxy", configured: Boolean(env.OPENAI_API_KEY) }, 200, origin);
    }
    if (request.method !== "POST" || url.pathname !== "/analyse") return reply({ error: "Not found." }, 404, origin);
    if (!env.OPENAI_API_KEY) return reply({ error: "Server is missing OPENAI_API_KEY. Add it as a Worker secret." }, 503, origin);
    let body;
    try { body = await request.json(); } catch { return reply({ error: "Request must contain valid JSON." }, 400, origin); }
    const reports = Array.isArray(body.reports) ? body.reports.slice(0, 30) : [];
    if (!reports.length) return reply({ error: "No reports supplied. Refresh the news feeds first." }, 400, origin);
    const safeReports = reports.map((r, i) => ({
      id: i + 1,
      headline: String(r.title || "").slice(0, 300),
      publisher: String(r.publisher || "").slice(0, 80),
      published: String(r.date || "").slice(0, 80),
      url: /^https:\/\//i.test(String(r.url || "")) ? String(r.url).slice(0, 500) : ""
    })).filter(r => r.headline);
    const instructions = [
      "Prepare a concise intelligence briefing using ONLY the supplied publisher headlines and metadata.",
      "Separate what headlines explicitly say from cautious interpretation. Do not claim events are verified, infer exact locations, invent casualties, motives, dates, or developments, or imply independent confirmation unless the supplied material demonstrates it.",
      "Identify key developments, geographic themes, notable changes or gaps, and what analysts should verify next using original reporting and official sources.",
      "Cite supplied report IDs like [1] and include matching headline URLs where useful.",
      "State clearly that this is machine-generated open-source analysis of headlines, not an official warning or verified intelligence assessment.",
      "Use headings: Executive summary; Key developments; Regional picture; Confidence and information gaps; What to verify next."
    ].join(" ");
    try {
      const response = await fetch("https://api.openai.com/v1/responses", {
        method: "POST",
        headers: { "Authorization": "Bearer " + env.OPENAI_API_KEY, "Content-Type": "application/json" },
        body: JSON.stringify({
          model: env.OPENAI_MODEL || DEFAULT_MODEL,
          instructions,
          input: JSON.stringify(safeReports),
          max_output_tokens: 1400,
          store: false
        })
      });
      const result = await response.json();
      if (!response.ok) return reply({ error: result.error?.message || "OpenAI request failed.", request_id: response.headers.get("x-request-id") }, response.status >= 500 ? 502 : response.status, origin);
      const output = (result.output || []).filter(x => x.type === "message")
        .flatMap(x => x.content || []).filter(x => x.type === "output_text")
        .map(x => x.text).join("\n").trim();
      if (!output) return reply({ error: "The AI service returned no briefing text." }, 502, origin);
      return reply({ analysis: output, model: result.model || env.OPENAI_MODEL || DEFAULT_MODEL, generated_at: new Date().toISOString(), reports_used: safeReports.length }, 200, origin);
    } catch (error) {
      return reply({ error: "Could not reach the AI service. " + String(error.message || error).slice(0, 180) }, 502, origin);
    }
  }
};
