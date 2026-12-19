"""Grava o openapi.json versionado (contrato com o /pipeline)."""
import json
from pathlib import Path

from englinow_ai.main import app

Path(__file__).parents[2].joinpath("openapi.json").write_text(json.dumps(app.openapi(), indent=2) + "\n")
