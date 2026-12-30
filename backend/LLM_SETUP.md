# Blizu LLM configuration

The Android app sends text to `POST /v1/commands` using its Firebase ID token. The FastAPI server optionally calls an **OpenAI-compatible chat completions endpoint** to classify Macedonian intent. No provider key is stored in the APK.

## Server configuration

Set the following environment variables **on the backend server** (never commit real values):

```powershell
$env:BLIZU_LLM_BASE_URL="https://YOUR_PROVIDER/v1"
$env:BLIZU_LLM_MODEL="YOUR_MODEL_NAME"
$env:BLIZU_LLM_API_KEY="YOUR_SECRET_KEY"
```

Start from the `backend` directory:

```powershell
python -m pip install -r requirements.txt
python -m uvicorn app.main:app --reload
python -m pytest -q
```

The endpoint must support `POST /chat/completions` and `response_format: {"type":"json_object"}`. If the provider does not support JSON mode, use a compatible provider or adjust the adapter with tests. HTTPS is mandatory for remote providers. Local development HTTP is permitted only with `BLIZU_LLM_ALLOW_LOCAL_HTTP=1` and localhost/127.0.0.1.

## Contract and safety

Expected provider JSON message:

```json
{"command":"REMINDERS","parameters":{}}
```

Allowed commands: `HELP`, `REPEAT`, `STOP`, `GREETING`, `REMINDERS`, `WELLBEING_OK`, `WELLBEING_UNWELL`, `CONTACT_CAREGIVER`, `UNKNOWN`.

- Pydantic rejects extra fields, nonempty parameters and unrecognized commands.
- LLM **never executes actions**; the server owns the reply.
- No SOS, caregiver contact, reminder, or wellbeing message is actually dispatched until the corresponding team's integration is implemented and confirms success.
- If no LLM is configured, the existing deterministic phrase map and UNKNOWN fallback remain functional.
- Invalid output, network failure or timeout falls back safely to UNKNOWN.
- Exact known phrases use deterministic routing for reliability; other text goes to the LLM.
- Do not log user transcripts, audio or API credentials. Obtain appropriate user consent before sending sensitive text to a third-party LLM.

## Verification still required

Tests are added but have not been executed in this environment. Configure an actual provider, run pytest, test several Macedonian utterances and confirm backend and Android work end-to-end.
