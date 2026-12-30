# Gemini AI Studio setup — Blizu (free tier)

Gemini is the default intent classifier for Blizu. The server uses Google's OpenAI-compatible endpoint:
`https://generativelanguage.googleapis.com/v1beta/openai/chat/completions`.

## 1. Create a free-tier API key

Open https://aistudio.google.com/apikey and create an API key in a project eligible for the **Gemini API free tier**. Do not enable billing or upgrade to a paid tier if you require zero charges. Availability and quotas are determined by Google and may change; verify your project's tier and model quota in AI Studio. This application cannot enforce Google's billing/account settings.

## 2. Configure locally (PowerShell)

```powershell
cd backend
$env:GEMINI_API_KEY="PASTE_YOUR_KEY_HERE"
$env:GEMINI_MODEL="gemini-3.5-flash-lite"
python -m pip install -r requirements.txt
python -m pytest -q
python -m uvicorn app.main:app --reload
```

The key stays **only in the backend environment**. Never commit it, place it in `google-services.json`, or ship it inside the Android APK.

The server uses Gemini for free-form Macedonian text, while known fixed phrases still use deterministic routing. It asks for strict JSON `{"command":"REMINDERS","parameters":{}}` and validates the response with Pydantic. If Gemini returns an error, invalid JSON or a disallowed command, the backend safely returns UNKNOWN. Sensitive actions are **not executed** without the other teams' real integrations and confirmation.

## 3. Verify

The `/v1/capabilities` endpoint should report `llm_enabled: true` after setting the key (Firebase authentication is required). Send a non-exact Macedonian phrase to `POST /v1/commands` and check the classified intent. Exact phrases bypass Gemini intentionally.

**Important:** The current backend has no provider-level spending control. Avoid upgrading to a paid tier, and check Google AI Studio quota/usage. Free-tier prompts may be subject to different data-use terms; avoid sending real sensitive user information in demonstrations.

If Google retires or restricts the default model, set `GEMINI_MODEL` to a currently free-tier eligible model supported by your project. No other code changes should be necessary.
