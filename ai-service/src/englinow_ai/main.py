from typing import Annotated

from fastapi import FastAPI
from pydantic import BaseModel, Field, StringConstraints

NonEmpty = Annotated[str, StringConstraints(strip_whitespace=True, min_length=1)]

app = FastAPI(title="englinow ai-service", version="0.1.0")


class RewriteRequest(BaseModel):
    title: NonEmpty
    facts: list[NonEmpty] = Field(min_length=1)


class Levels(BaseModel):
    A2: str
    B1: str
    B2: str


class RewriteResponse(BaseModel):
    levels: Levels


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}


@app.post("/v1/rewrite")
def rewrite(req: RewriteRequest) -> RewriteResponse:
    raise RuntimeError("quebrado de propósito (tarefa 4.3)")
    # shortcut: texto de exemplo sem LLM; a change ai-generate troca por PydanticAI
    facts = " ".join(req.facts)
    return RewriteResponse(levels=Levels(
        A2=f"{req.title}. {facts}",
        B1=f"{req.title}. {facts} This is the intermediate version.",
        B2=f"{req.title}. {facts} This is the advanced version, with more detail.",
    ))
