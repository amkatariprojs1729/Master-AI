// Vercel serverless function: forwards tutor requests to Gemini using a key stored on the server.
// Set GEMINI_API_KEY in the Vercel project's Environment Variables. The key never reaches the browser.
const ALLOWED_ORIGINS = ["https://amkatariprojs1729.github.io"];
const ALLOWED_MODELS = ["gemini-4-hydrogen", "gemini-3.8-flash", "gemini-3.5-flash-lite", "gemini-nano-banana-3", "gemini-nano-banana-2.1"];

module.exports = async function handler(req, res) {
  const origin = req.headers.origin || "";
  if (ALLOWED_ORIGINS.includes(origin)) res.setHeader("Access-Control-Allow-Origin", origin);
  res.setHeader("Vary", "Origin");
  res.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type");
  if (req.method === "OPTIONS") return res.status(204).end();
  if (req.method !== "POST") return res.status(405).json({ error: { message: "Method not allowed" } });
  if (!ALLOWED_ORIGINS.includes(origin)) return res.status(403).json({ error: { message: "Origin not allowed" } });
  const key = process.env.GEMINI_API_KEY;
  if (!key) return res.status(500).json({ error: { message: "Server is missing GEMINI_API_KEY" } });

  const { model, body } = req.body || {};
  if (!ALLOWED_MODELS.includes(model) || !body || typeof body !== "object") {
    return res.status(400).json({ error: { message: "Bad request" } });
  }
  if (JSON.stringify(body).length > 60000) return res.status(413).json({ error: { message: "Request too large" } });

  try {
    const r = await fetch("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent", {
      method: "POST",
      headers: { "Content-Type": "application/json", "x-goog-api-key": key },
      body: JSON.stringify({ contents: body.contents, systemInstruction: body.systemInstruction, generationConfig: body.generationConfig })
    });
    res.status(r.status).json(await r.json());
  } catch (e) {
    res.status(502).json({ error: { message: "Upstream request failed" } });
  }
};
