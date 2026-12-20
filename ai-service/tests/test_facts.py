"""/v1/facts com modelos falsos (FunctionModel): sem rede e sem chave."""
import pytest
from fastapi.testclient import TestClient
from pydantic_ai.exceptions import ModelHTTPError
from pydantic_ai.messages import ModelResponse, ToolCallPart
from pydantic_ai.models.fallback import FallbackModel
from pydantic_ai.models.function import FunctionModel

from englinow_ai import facts as extraction
from englinow_ai.main import app

client = TestClient(app)
ITEMS = [
    {"source": "G1", "title": "Medina conquista o tetracampeonato mundial de surfe"},
    {"source": "BBC World", "title": "Medina wins fourth world surfing title", "summary": "In Hawaii."},
]
GOOD = {"facts": [{"text": "Medina won his fourth world surfing title.", "sources": ["G1", "BBC World"]}],
        "category": "brazil", "sensitive": False}


def fake(*outputs: dict, name: str = "fake-model") -> tuple[FunctionModel, list]:
    """Responde as saídas em ordem (a última se repete) e guarda as mensagens recebidas."""
    calls = []

    def respond(messages, info):
        calls.append(messages)
        out = outputs[min(len(calls), len(outputs)) - 1]
        return ModelResponse(parts=[ToolCallPart(info.output_tools[0].name, out)], model_name=name)

    return FunctionModel(respond, model_name=name), calls


def post(monkeypatch, model, items=ITEMS):
    monkeypatch.setattr(extraction, "build_model", lambda: model)
    return client.post("/v1/facts", json={"items": items})


def test_happy_path(monkeypatch):
    model, _ = fake(GOOD)
    r = post(monkeypatch, model)
    assert r.status_code == 200, r.text
    body = r.json()
    assert body["facts"] == GOOD["facts"]
    assert body["category"] == "brazil" and body["sensitive"] is False
    assert body["model"] == "fake-model" and body["prompt_version"] == "extract_facts.v1"


def test_rejects_empty_items(monkeypatch):
    model, _ = fake(GOOD)
    assert post(monkeypatch, model, items=[]).status_code == 422


def test_no_key_is_503(monkeypatch):
    for k in ("GEMINI_API_KEY", "GOOGLE_API_KEY", "GROQ_API_KEY"):
        monkeypatch.delenv(k, raising=False)
    assert extraction.build_model() is None
    assert client.post("/v1/facts", json={"items": ITEMS}).status_code == 503


def test_build_model_uses_only_models_with_keys(monkeypatch):
    monkeypatch.delenv("GOOGLE_API_KEY", raising=False)
    monkeypatch.delenv("LLM_MODELS", raising=False)
    monkeypatch.delenv("GEMINI_API_KEY", raising=False)
    monkeypatch.setenv("GROQ_API_KEY", "x")
    assert extraction.build_model() == extraction.GROQ_MODEL


def test_falls_back_after_429(monkeypatch):
    def quota(messages, info):
        raise ModelHTTPError(status_code=429, model_name="first")

    second, _ = fake(GOOD, name="second")
    r = post(monkeypatch, FallbackModel(FunctionModel(quota, model_name="first"), second))
    assert r.status_code == 200, r.text
    assert r.json()["model"] == "second"


@pytest.mark.parametrize("bad", [
    {**GOOD, "facts": []},
    {**GOOD, "facts": [{"text": "Medina won.", "sources": ["G1", "Reuters"]}]},
    {**GOOD, "facts": [{"text": "O governo adiou a reforma tributária", "sources": ["G1"]}]},
])
def test_invalid_output_is_retried(monkeypatch, bad):
    model, calls = fake(bad, GOOD)
    r = post(monkeypatch, model)
    assert r.status_code == 200, r.text
    assert len(calls) == 2


def test_502_after_three_invalid_outputs(monkeypatch):
    model, calls = fake({**GOOD, "facts": []})
    assert post(monkeypatch, model).status_code == 502
    assert len(calls) == 3


def test_regex_marks_sensitive_when_the_llm_does_not(monkeypatch):
    model, _ = fake({**GOOD, "facts": [{"text": "A US soldier was found guilty.", "sources": ["G1"]}]})
    r = post(monkeypatch, model, items=[{"source": "G1", "title": "Militar dos EUA é condenado por apostar em Maduro"}])
    assert r.json()["sensitive"] is True


def test_portuguese_heuristic():
    assert extraction.looks_portuguese("O governo adiou a reforma tributária para março, após acordo")
    assert extraction.looks_portuguese("A votação foi adiada")
    assert extraction.looks_portuguese("O governo adiou a reforma tributária")
    assert not extraction.looks_portuguese("Brazil's Supreme Court sentenced a former adviser to 11 years in São Paulo.")
    assert not extraction.looks_portuguese("Lula met the president of Agência Brasil do Sul")
