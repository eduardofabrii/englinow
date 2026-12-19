"""Agrupamento do spike 01: embeddings multilíngues + cosseno, e a categoria pela descrição mais próxima."""
import json
from functools import cache
from pathlib import Path

import numpy as np
from sentence_transformers import SentenceTransformer
from sklearn.cluster import AgglomerativeClustering

MODEL = "paraphrase-multilingual-MiniLM-L12-v2"
CATEGORIES: dict[str, list[str]] = json.loads((Path(__file__).parent / "categories.json").read_text())


@cache
def model() -> SentenceTransformer:
    return SentenceTransformer(MODEL)


@cache
def category_vectors() -> tuple[list[str], np.ndarray]:
    names = list(CATEGORIES)
    vecs = [model().encode(CATEGORIES[n], normalize_embeddings=True).mean(axis=0) for n in names]
    return names, np.stack([v / np.linalg.norm(v) for v in vecs])


def cluster(texts: list[str], sim: float) -> list[tuple[list[int], str]]:
    """Devolve (posições dos itens, categoria) por grupo; cada posição aparece em exatamente um grupo."""
    emb = model().encode(texts, normalize_embeddings=True)
    if len(texts) == 1:
        labels = np.array([0])
    else:
        labels = AgglomerativeClustering(
            n_clusters=None, distance_threshold=1 - sim, metric="cosine", linkage="average"
        ).fit_predict(emb)
    names, cats = category_vectors()
    groups = []
    for label in sorted(set(labels.tolist())):
        idx = [i for i, l in enumerate(labels.tolist()) if l == label]
        centroid = emb[idx].mean(axis=0)
        groups.append((idx, names[int(np.argmax(cats @ centroid))]))
    return groups
