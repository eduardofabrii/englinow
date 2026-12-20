"""Extração de fatos (spike 01) com PydanticAI: saída validada, nova tentativa e reserva de modelos."""
import os
import re
from pathlib import Path
from typing import Literal

from pydantic import BaseModel
from pydantic_ai import Agent, ModelRetry, RunContext
from pydantic_ai.models import Model
from pydantic_ai.models.fallback import FallbackModel

PROMPT_VERSION = "extract_facts.v1"
PROMPT = (Path(__file__).parent / "prompts" / f"{PROMPT_VERSION}.md").read_text()
DEFAULT_MODELS = "google:gemini-3.5-flash-lite,google:gemini-3.5-flash"
GROQ_MODEL = "groq:llama-3.3-70b-versatile"

Category = Literal["world", "brazil", "politics", "curiosities", "accidents"]

# Spike 04: o LLM sozinho deixou passar "condenado"; a regex marca o tema sensível junto com ele.
SENSITIVE = re.compile(r"\b(mort[oae]s?|morre|feridos?|acidente|assassin\w*|homic\w*|estupr\w*|crime|vítima\w*|"
                       r"desaparecid\w*|baleado|tiroteio|conden\w*|pres[oa]s?|pris[aã]o|julgament\w*|julgad[oa]s?|cust[oó]dia|"
                       r"acusad[oa]s?|r[eé]us?|suspeit[oa]s?|killed|dead|death|murder|crash|convicted|sentenced|"
                       r"arrest\w*|prison|trial|suspect\w*|custody)\b", re.I)

# O modelo às vezes ignora o "in English" (spike 01). Palavras comuns do português que não existem em inglês.
PT_WORDS = {"que", "não", "nao", "do", "da", "dos", "das", "uma", "foi", "para", "com", "pelo", "pela", "após", "sobre"}


class Fact(BaseModel):
    text: str
    sources: list[str]


class Extraction(BaseModel):
    facts: list[Fact]
    category: Category
    sensitive: bool


def looks_portuguese(text: str) -> bool:
    """Palavras comuns do português, final -ção ou palavra minúscula com acento ("tributária").
    Nomes próprios ("São Paulo", "Agência Brasil") começam com maiúscula e não contam."""
    words = re.findall(r"[A-Za-zÀ-ú]+", text)
    lower = [w.lower() for w in words]
    return (sum(w in PT_WORDS for w in lower) >= 2 or any(w.endswith(("ção", "ções")) for w in lower)
            or any(w[0].islower() and re.search(r"[ãõçáéíóúâêô]", w) for w in words))


agent = Agent(output_type=Extraction, instructions=PROMPT, deps_type=set, retries=2)


@agent.output_validator
def validate(ctx: RunContext[set], out: Extraction) -> Extraction:
    if not out.facts:
        raise ModelRetry("List at least one factual claim.")
    for f in out.facts:
        if unknown := set(f.sources) - ctx.deps:
            raise ModelRetry(f"Outlets {sorted(unknown)} are not in the items. Use only: {sorted(ctx.deps)}.")
        if looks_portuguese(f.text):
            raise ModelRetry(f"Write every claim in English. This one is not: {f.text!r}")
    return out


def build_model() -> Model | str | None:
    """Modelos de LLM_MODELS que têm chave, em ordem; o Groq entra no fim se houver chave. None sem nenhuma chave."""
    names = [m.strip() for m in os.getenv("LLM_MODELS", DEFAULT_MODELS).split(",") if m.strip()]
    if os.getenv("GROQ_API_KEY") and GROQ_MODEL not in names:
        names.append(GROQ_MODEL)
    has_key = {"google": bool(os.getenv("GEMINI_API_KEY") or os.getenv("GOOGLE_API_KEY")), "groq": bool(os.getenv("GROQ_API_KEY"))}
    names = [n for n in names if has_key.get(n.split(":")[0], True)]
    if not names:
        return None
    return names[0] if len(names) == 1 else FallbackModel(*names)
