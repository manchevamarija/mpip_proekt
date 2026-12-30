import json
from unittest.mock import patch

import pytest
from pydantic import ValidationError
from fastapi.testclient import TestClient

from app import llm
from app.main import app, authenticated

app.dependency_overrides[authenticated] = lambda: "test-user"
client = TestClient(app)

def test_strict_schema_rejects_unknown_command():
    with pytest.raises(ValidationError):
        llm.ParsedIntent.model_validate({"command": "SEND_MONEY", "parameters": {}})

def test_strict_schema_rejects_extra_fields():
    with pytest.raises(ValidationError):
        llm.ParsedIntent.model_validate({"command": "HELP", "parameters": {}, "execute": True})

def test_strict_schema_rejects_parameters():
    with pytest.raises(ValidationError):
        llm.ParsedIntent.model_validate({"command": "HELP", "parameters": {"phone": "123"}})

def test_llm_classification_uses_safe_server_reply(monkeypatch):
    monkeypatch.setenv("BLIZU_LLM_BASE_URL", "https://example.invalid/v1")
    monkeypatch.setenv("BLIZU_LLM_MODEL", "test")
    monkeypatch.setenv("BLIZU_LLM_API_KEY", "fake")
    with patch.object(llm, "classify", return_value=llm.ParsedIntent(command=llm.Intent.CONTACT_CAREGIVER, parameters={})):
        response = client.post("/v1/commands", json={"text": "Може ли да го контактираш мојот негувател?"})
    assert response.status_code == 200
    assert response.json()["command"] == "CONTACT_CAREGIVER"
    assert "не е започнат" in response.json()["reply"]

def test_llm_failure_safe_fallback(monkeypatch):
    monkeypatch.setenv("BLIZU_LLM_BASE_URL", "https://example.invalid/v1")
    monkeypatch.setenv("BLIZU_LLM_MODEL", "test")
    monkeypatch.setenv("BLIZU_LLM_API_KEY", "fake")
    with patch.object(llm, "classify", side_effect=ValueError("invalid output")):
        response = client.post("/v1/commands", json={"text": "нешто непознато"})
    assert response.status_code == 200
    assert response.json()["command"] == "UNKNOWN"

def test_no_llm_configuration_fallback(monkeypatch):
    monkeypatch.delenv("BLIZU_LLM_API_KEY", raising=False)
    response = client.post("/v1/commands", json={"text": "нешто непознато"})
    assert response.json()["command"] == "UNKNOWN"
