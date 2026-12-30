# MPIP Milestone 3 — Близу (Тим 4)

**Branch:** `week3` (based on `week2` and backend integration).
**Due:** 10 January 2027, 23:59.

## One SRS functionality implemented in code
Authenticated text-only interaction: Firebase email/password registration/sign-in, buttons and text input, authenticated FastAPI `POST /v1/commands`, typed allowlist response, conversation UI. This covers the SRS's "внес без микрофон" and parts of account/session management. **It still requires Firebase setup and a running backend for a successful live demo.**

Other implemented code: Android microphone permission, 16 kHz mono WAV recorder, Moonshine Base MK backend adapter, Android TTS with Macedonian availability check, state machine.

## What to configure (owner: team)
1. Firebase project shared with other teams: enable Email/Password. Add Android app ID `mk.ukim.finki.blizu.core.designsystem`; download `google-services.json` into `Blizu/app/`. Do not commit private credentials.
2. Create backend Firebase Admin credentials and set `GOOGLE_APPLICATION_CREDENTIALS` **on the server only**.
3. Python virtual environment, install dependencies:
   `pip install -r backend/requirements.txt -r backend/requirements-asr.txt`.
4. From repo root, PowerShell:
   `$env:ENABLE_ASR="1"; uvicorn app.main:app --app-dir backend --host 0.0.0.0 --port 8000`
5. Android Studio: open `Blizu/`, sync Gradle, run emulator. The API points to `http://10.0.2.2:8000` for emulator only. For a phone use reachable HTTPS backend.
6. Run tests from repo root: `PYTHONPATH=backend pytest backend/tests -q` (PowerShell: `$env:PYTHONPATH="backend"; pytest backend/tests -q`).

## Acceptance demo (after setup)
1. Register with a valid email and password; verify wrong credentials cannot enter.
2. Open **Користи без микрофон**; enter **здраво**; verify reply appears from backend.
3. Enter **Потсетници**; verify app explicitly says module 5 is not yet connected (never invent medicine times).
4. Enter **Побарај помош**; verify app does **not** claim a caregiver was contacted.
5. Grant mic permission, record Macedonian speech, stop recording, inspect backend logs and recognized text. **Moonshine inference not verified yet**.

## Remaining work / other teams
- **Team 1 (communications):** API contract for authorized contacts, SOS request delivery, acknowledgement, call initiation and confirmation; integrate only after contract and security checks. Do not treat a local button click as a delivered emergency alert.
- **Team 5 (reminders):** authenticated API to list reminders by user and time; never fabricate medication schedule.
- **Team 7 (wellbeing):** authenticated API to start check and receive answer, including timeout and acknowledgement.
- **Team 4:** verify Moonshine model loading on actual audio; add LLM adapter with JSON schema/allowlist; make HTTP cancellation interrupt network requests; test lifecycle, rotation, offline/retry, permission denial, TTS voice support; HTTPS for release; privacy notice before uploading speech; confirmation dialog and settings/logout UI; add common STT/TTS SDK interface for other teams.
- **All members:** each member must contribute their own meaningful commits. Do not create commits on anyone else's behalf.

## Limitations
- Backend uses a deterministic typed command router, **not an LLM**.
- Moonshine adapter uses generic Transformers pipeline and may require model-specific code.
- Audio is sent to backend after stopping recording; no streaming/partial ASR.
- TTS uses Android device engine; availability of Macedonian voice varies.
- No real caregiver call, help delivery, reminder lookup, or wellbeing dispatch.
- Existing UI retained but login form is a basic functional screen.
- The code has **not been built or end-to-end tested** here.
- HTTP cleartext is enabled only for local emulator development and violates the SRS HTTPS release requirement until changed.

See `INTEGRATION_SETUP.md` for detailed setup.

## Additional milestone work
- Added explicit **Стоп / Откажи** UI action during Thinking/Speaking, connected to ViewModel cancellation.
- Added consent dialog before recording speech intended for backend upload.
- Fixed ASR -> command coroutine self-cancellation.
- Reminder/SOS/wellbeing commands return explicit **not sent/not connected** responses until external teams supply APIs.
- These changes have not been compiled or run on an Android device; perform a Gradle build and smoke tests before merging or submitting.
