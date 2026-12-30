# Blizu — backend integration (work in progress)

This branch is based on `week2` and keeps the existing Compose voice assistant UI.

## What is wired
- Firebase email/password registration and sign-in in the app's entry activity.
- Firebase ID token sent as `Authorization: Bearer ...` to FastAPI and verified server-side.
- Microphone permission, AudioRecord PCM 16 kHz mono WAV recording (up to 30 seconds).
- Android -> `POST /v1/asr` -> Vezilka Moonshine Base MK adapter -> `POST /v1/commands`.
- Text-only fallback buttons and text input use the same backend command endpoint.
- Typed command allowlist, basic STOP/REPEAT behavior, Android TTS if a Macedonian voice is installed.

## Required manual setup
1. Create a Firebase project; enable Authentication > Sign-in method > Email/Password.
2. Add an Android app with **exact** application ID `mk.ukim.finki.blizu.core.designsystem`.
3. Download `google-services.json` into `Blizu/app/google-services.json`. **Do not commit this file.**
4. On the backend machine, create a Python virtual environment and install:
   `pip install -r backend/requirements.txt -r backend/requirements-asr.txt`.
5. Set `GOOGLE_APPLICATION_CREDENTIALS` to the path of a Firebase service account JSON on the backend machine. **Never put this service account file into the Android app or Git.**
6. Start backend from repository root:
   `ENABLE_ASR=1 uvicorn app.main:app --app-dir backend --host 0.0.0.0 --port 8000`
   (PowerShell: `$env:ENABLE_ASR="1"; uvicorn app.main:app --app-dir backend --host 0.0.0.0 --port 8000`).
7. Start the Android emulator. `BlizuApi.kt` uses `http://10.0.2.2:8000` for emulator -> host.
8. On a real phone, change `base` to an HTTPS address reachable from the phone. The cleartext HTTP manifest flag is **development-only**; remove it before release.
9. Install a Macedonian TTS voice on the Android device, if available; otherwise the assistant shows text without speaking.

## Known limitations / do not claim production-ready
- **Moonshine adapter not validated on real audio**. Verify the model's exact loading API, processor and decoder requirements against its model card; generic Transformers pipeline may need replacement.
- No live streaming/partial ASR; recording is push-to-start, push-to-stop.
- Android `HttpURLConnection` network calls are not actively disconnected on coroutine cancellation. Replace with cancellation-aware OkHttp/Ktor for production.
- No external emergency calling or reminders: SOS is interpreted as a command only. Do not imply it calls a caregiver or emergency services.
- No LLM is connected. The typed rule-based allowlist returns UNKNOWN for other requests.
- Android build and end-to-end Firebase/Moonshine testing have **not** been run here.
- TTS phase is reset after a timeout, not an utterance completion listener.
- Existing Firebase auth screen has been added to the entry activity; this is a functional basic form, not the prior separate Login/Register design.
- The Android applicationId and package must match the Firebase registration. The original GitHub code uses `mk.ukim.finki.blizu.core.designsystem`, not `com.example.blizu`.

## Suggested smoke tests
- Register new user; sign out/restart; sign in; invalid password.
- Send `здраво` using text-only fallback and verify a real backend response.
- Record 3–5 seconds of Macedonian speech and inspect `/v1/asr` response.
- Deny microphone permission and confirm text fallback remains usable.
- Stop during recording; stop during speech; disconnect network and retry.
