from typing import Annotated

from contextlib import asynccontextmanager
from typing import Literal

from fastapi import FastAPI
from pydantic import BaseModel, Field, StringConstraints

from englinow_ai import cluster as clustering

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
