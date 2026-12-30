import asyncio
import io
import logging
import os
from enum import Enum

import numpy as np
import soundfile as sf
from fastapi import Depends, FastAPI, File, Header, HTTPException, UploadFile
from pydantic import BaseModel, Field
from . import llm

app = FastAPI(title="Blizu Moonshine API")
MODEL = "vezilka-ai/vezilka-moonshine-base-mk"
logger = logging.getLogger(__name__)
asr_pipeline = None
asr_lock = asyncio.Lock()

def authenticated(authorization: str | None = Header(None)) -> str:
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(401, "Firebase ID token required")
    try:
        import firebase_admin
        from firebase_admin import auth
        if not firebase_admin._apps:
            firebase_admin.initialize_app()
        return auth.verify_id_token(authorization[7:], check_revoked=True)["uid"]
    except Exception:
        raise HTTPException(401, "Invalid Firebase token")

class Command(str, Enum):
    HELP = "HELP"
    REPEAT = "REPEAT"
    STOP = "STOP"
    GREETING = "GREETING"
    REMINDERS = "REMINDERS"
    WELLBEING_OK = "WELLBEING_OK"
    WELLBEING_UNWELL = "WELLBEING_UNWELL"
    CONTACT_CAREGIVER = "CONTACT_CAREGIVER"
    UNKNOWN = "UNKNOWN"

class CommandInput(BaseModel):
    text: str = Field(min_length=1, max_length=2000)

class CommandOutput(BaseModel):
    command: Command
    reply: str

@app.get("/health")
def health():
    return {"status": "ok", "model": MODEL}

@app.get("/v1/capabilities")
def capabilities(uid: str = Depends(authenticated)):
    return {"language": "mk", "asr_model": MODEL, "asr_enabled": os.getenv("ENABLE_ASR") == "1", "tts": "android_device", "text_fallback": True, "llm_enabled": llm.configured()}

@app.post("/v1/commands", response_model=CommandOutput)
def command(req: CommandInput, uid: str = Depends(authenticated)):
    text = " ".join(req.text.casefold().strip(" .!?").split())
    commands = {
        "помош": (Command.HELP, "Можам да помогнам со основни наредби."),
        "побарај помош": (Command.HELP, "Барањето за помош не е испратено. Потребна е интеграција со модулот за комуникација."),
        "ми треба помош": (Command.HELP, "Барањето за помош не е испратено. Потребна е интеграција со модулот за комуникација."),
        "јави се на негувател": (Command.CONTACT_CAREGIVER, "Повик не е започнат. Потребна е интеграција со модулот за комуникација."),
        "потсетници": (Command.REMINDERS, "Потсетниците не се поврзани со модулот на Тим 5."),
        "прочитај ми ги потсетниците": (Command.REMINDERS, "Потсетниците не се поврзани со модулот на Тим 5."),
        "кога е следниот лек": (Command.REMINDERS, "Немам пристап до распоредот на лекови. Поврзете го модулот за потсетници."),
        "добро сум": (Command.WELLBEING_OK, "Одговорот е препознаен, но не е испратен до модулот за проверки."),
        "не се чувствувам добро": (Command.WELLBEING_UNWELL, "Одговорот е препознаен, но не е испратен до модулот за проверки."),
        "помогни ми": (Command.HELP, "Можам да помогнам со основни наредби."),
        "повтори": (Command.REPEAT, "Повторувам."),
        "стоп": (Command.STOP, "Во ред, прекинувам."),
        "запри": (Command.STOP, "Во ред, прекинувам."),
        "здраво": (Command.GREETING, "Здраво! Како можам да помогнам?"),
        "добар ден": (Command.GREETING, "Добар ден! Како можам да помогнам?"),
    }
    selected, reply = commands.get(text, (Command.UNKNOWN, "Не ја разбрав наредбата. Пробај со копчињата за избор."))
    # The model only classifies. Backend owns replies and execution policy.
    # Known exact phrases remain deterministic, so essential fallback buttons work
    # even if the external LLM provider is unavailable.
    if selected == Command.UNKNOWN and llm.configured():
        try:
            parsed = llm.classify(req.text)
            selected = Command(parsed.command.value)
            replies = {
                Command.HELP: "Барањето за помош не е испратено. Потребна е интеграција со модулот за комуникација.",
                Command.CONTACT_CAREGIVER: "Повик не е започнат. Потребна е интеграција со модулот за комуникација.",
                Command.REMINDERS: "Потсетниците не се поврзани со модулот на Тим 5.",
                Command.WELLBEING_OK: "Одговорот е препознаен, но не е испратен до модулот за проверки.",
                Command.WELLBEING_UNWELL: "Одговорот е препознаен, но не е испратен до модулот за проверки.",
                Command.REPEAT: "Повторувам.",
                Command.STOP: "Во ред, прекинувам.",
                Command.GREETING: "Здраво! Како можам да помогнам?",
                Command.UNKNOWN: reply,
            }
            reply = replies[selected]
        except (RuntimeError, ValueError):
            logger.warning("LLM classification unavailable or invalid; using safe fallback")
    return CommandOutput(command=selected, reply=reply)

def recognize(samples: np.ndarray) -> str:
    global asr_pipeline
    if asr_pipeline is None:
        from transformers import pipeline
        asr_pipeline = pipeline("automatic-speech-recognition", model=MODEL, trust_remote_code=False, device=-1)
    return asr_pipeline(
        {"array": samples, "sampling_rate": 16000},
        generate_kwargs={"max_new_tokens": 192, "num_beams": 4},
    )["text"].strip()

@app.post("/v1/asr")
async def asr(file: UploadFile = File(...), uid: str = Depends(authenticated)):
    if os.getenv("ENABLE_ASR") != "1":
        raise HTTPException(503, "Moonshine not enabled")
    data = await file.read(5 * 1024 * 1024 + 1)
    if len(data) > 5 * 1024 * 1024:
        raise HTTPException(413, "Audio too large")
    try:
        samples, rate = sf.read(io.BytesIO(data), dtype="float32")
    except Exception:
        raise HTTPException(400, "Invalid WAV")
    if rate != 16000 or samples.ndim != 1 or not 0 < len(samples) <= 30 * 16000:
        raise HTTPException(422, "Expected mono 16 kHz WAV, up to 30 seconds")
    # Moonshine may hallucinate words on silence; do not interpret silent audio as a command.
    if float(np.sqrt(np.mean(np.square(samples.astype(np.float64))))) < 0.002:
        return {"text": "", "language": "mk", "model": MODEL}
    try:
        async with asr_lock:
            text = await asyncio.to_thread(recognize, samples)
    except Exception:
        logger.exception("Moonshine inference failed")
        raise HTTPException(503, "Moonshine unavailable")
    return {"text": text, "language": "mk", "model": MODEL}
