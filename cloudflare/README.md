# WORLDWATCH AI analysis service

The Android app and GitHub Pages site must never contain an OpenAI API key. This Cloudflare Worker is a small server-side proxy that keeps the key in a Cloudflare secret and sends only the current public-news headline metadata to the OpenAI Responses API.

## Deploy

1. Create or sign in to a Cloudflare account.
2. Open **Workers & Pages** and create a Worker named `worldwatch-ai`.
3. Replace its starter code with the contents of `worldwatch-ai-worker.js`, then deploy.
4. In the Worker, open **Settings → Variables and Secrets**. Add a secret named `OPENAI_API_KEY` and paste your OpenAI API key there. Do not paste the key into this repository, the app, GitHub issues, or chat.
5. Optionally add a text variable named `OPENAI_MODEL` to override the default model. The default is `gpt-6.2-astra`.
6. Redeploy if the dashboard asks you to.
7. Open `https://YOUR-WORKER.workers.dev/health`. It should return JSON with `ok: true` and `configured: true`.
8. In WORLDWATCH, open **More → Settings → OpenAI analyst connection**. Enter the Worker base URL (without `/health` or `/analyse`), save it, then test the connection.
9. Open **Global Briefing** and tap **RUN AI ANALYSIS**.

## Security and limitations

- The API key stays in the Worker secret store. The app only stores the Worker URL locally on that device.
- CORS is restricted to the WORLDWATCH GitHub Pages origin and the Capacitor Android WebView origins.
- The endpoint accepts at most 30 headlines per request and truncates individual fields.
- The AI analyses the headlines supplied by the app. It does not independently verify events or browse every linked article. It must not be treated as an official warning or a verified intelligence assessment.
- OpenAI API usage is billed separately under the API account and is not included with a ChatGPT subscription. Set usage limits/budget alerts in the OpenAI platform before regular use.
- For production use, add Cloudflare rate limiting and monitor usage. Do not expose the Worker URL as a private credential; it is an endpoint, not a secret.
