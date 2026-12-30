from fastapi.testclient import TestClient
from app.main import app, authenticated

app.dependency_overrides[authenticated] = lambda: "test-user"
client = TestClient(app)

def test_greeting():
    r = client.post("/v1/commands", json={"text": "здраво"})
    assert r.status_code == 200
    assert r.json()["command"] == "GREETING"

def test_unknown_command_never_executes():
    r = client.post("/v1/commands", json={"text": "испрати пари"})
    assert r.status_code == 200
    assert r.json()["command"] == "UNKNOWN"

def test_help_not_falsely_sent():
    r = client.post("/v1/commands", json={"text": "Побарај помош"})
    assert r.json()["command"] == "HELP"
    assert "не е испратено" in r.json()["reply"]

def test_reminders_not_fabricated():
    r = client.post("/v1/commands", json={"text": "Потсетници"})
    assert r.json()["command"] == "REMINDERS"
    assert "не се поврзани" in r.json()["reply"]

def test_empty_rejected():
    assert client.post("/v1/commands", json={"text": ""}).status_code == 422

def test_asr_requires_enabled(monkeypatch):
    monkeypatch.delenv("ENABLE_ASR", raising=False)
    r = client.post("/v1/asr", files={"file": ("audio.wav", b"invalid", "audio/wav")})
    assert r.status_code == 503
