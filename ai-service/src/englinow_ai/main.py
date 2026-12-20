from typing import Annotated

from contextlib import asynccontextmanager
from typing import Literal

from fastapi import FastAPI, HTTPException
from pydantic_ai.exceptions import AgentRunError, FallbackExceptionGroup
from pydantic import BaseModel, Field, StringConstraints

from englinow_ai import cluster as clustering
from englinow_ai import facts as extraction

NonEmpty = Annotated[str, StringConstraints(strip_whitespace=True, min_length=1)]



@asynccontextmanager
async def lifespan(_: FastAPI):
    clustering.category_vectors()  # carrega o modelo na subida, não no primeiro pedido
    yield


app = FastAPI(title="englinow ai-service", version="0.1.0", lifespan=lifespan)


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
    # shortcut: texto de exemplo sem LLM; a change ai-generate troca por PydanticAI
    facts = " ".join(req.facts)
    return RewriteResponse(levels=Levels(
        A2=f"{req.title}. {facts}",
        B1=f"{req.title}. {facts} This is the intermediate version.",
        B2=f"{req.title}. {facts} This is the advanced version, with more detail.",
    ))


Category = Literal["world", "brazil", "politics", "curiosities", "accidents"]


class ClusterItem(BaseModel):
    id: int
    title: NonEmpty
    summary: str = ""


class ClusterRequest(BaseModel):
    items: list[ClusterItem] = Field(min_length=1)
    sim: float = Field(default=0.6, gt=0, lt=1)


class Group(BaseModel):
    ids: list[int]
    category: Category


class ClusterResponse(BaseModel):
    groups: list[Group]


@app.post("/v1/cluster")
def cluster(req: ClusterRequest) -> ClusterResponse:
    texts = [f"{i.title}. {i.summary[:200]}" for i in req.items]
    return ClusterResponse(groups=[
        Group(ids=[req.items[p].id for p in positions], category=category)
        for positions, category in clustering.cluster(texts, req.sim)
    ])


class FactsItem(BaseModel):
    source: NonEmpty
    title: NonEmpty
    summary: str = ""


class FactsRequest(BaseModel):
    items: list[FactsItem] = Field(min_length=1)


class FactsResponse(BaseModel):
    facts: list[extraction.Fact]
    category: Category
    sensitive: bool
    model: str
    prompt_version: str


@app.post("/v1/facts", responses={502: {"description": "O LLM não deu saída válida"}, 503: {"description": "Sem chave de LLM"}})
async def facts(req: FactsRequest) -> FactsResponse:
    model = extraction.build_model()
    if model is None:
        raise HTTPException(503, "Sem chave de LLM (GEMINI_API_KEY ou GROQ_API_KEY)")
    prompt = "\n".join(f"- [{i.source}] {i.title}. {i.summary}".rstrip(". ") for i in req.items)
    try:
        result = await extraction.agent.run(prompt, model=model, deps={i.source for i in req.items})
    except (AgentRunError, FallbackExceptionGroup) as e:  # saída inválida depois das tentativas, ou todos os modelos falharam
        raise HTTPException(502, f"LLM sem saída válida: {e}") from e
    out = result.output
    titles = " ".join(i.title for i in req.items)
    return FactsResponse(facts=out.facts, category=out.category, model=result.response.model_name or str(model),
                         sensitive=out.sensitive or bool(extraction.SENSITIVE.search(titles)),
                         prompt_version=extraction.PROMPT_VERSION)
