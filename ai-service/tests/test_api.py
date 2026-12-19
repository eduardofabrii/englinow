import json
from pathlib import Path

from fastapi.testclient import TestClient

from englinow_ai.main import app

client = TestClient(app)
OPENAPI = Path(__file__).parent.parent / "openapi.json"


def test_health():
    assert client.get("/health").json() == {"status": "ok"}


def test_rewrite_returns_three_levels():
    r = client.post("/v1/rewrite", json={"title": "Big fire", "facts": ["A factory burned."]})
    assert r.status_code == 200
    levels = r.json()["levels"]
    assert set(levels) == {"A2", "B1", "B2"} and all(levels.values())


def test_rewrite_rejects_missing_title_or_facts():
    assert client.post("/v1/rewrite", json={"title": " ", "facts": ["x"]}).status_code == 422
    assert client.post("/v1/rewrite", json={"title": "x", "facts": []}).status_code == 422


def test_openapi_file_is_up_to_date():
    # o Java segue este arquivo; regenerar com: uv run python -m englinow_ai.openapi
    assert json.loads(OPENAPI.read_text()) == app.openapi()
