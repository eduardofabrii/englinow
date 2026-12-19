# /// script
# requires-python = ">=3.12"
# dependencies = [
#   "feedparser>=6",
#   "sentence-transformers>=3",
#   "scikit-learn>=1.5",
#   "pydantic-ai-slim[google,groq]>=1",
#   "truststore>=0.10",
# ]
# ///
"""Spike 01: 1 dia de RSS -> agrupar por embeddings -> ranking por veículos -> extrair fatos.

Rodar da raiz do repo:  uv run --env-file .env spikes/01-rss-cluster-facts/spike.py
Sem chave de LLM, para depois do ranking. Variáveis: SIM (corte de similaridade), TOP (grupos p/ fatos), LLM_MODEL.
"""
import calendar
import html
import json
import os
import re
import time
from datetime import datetime, timezone
from pathlib import Path

import feedparser
import truststore
from pydantic import BaseModel
from sentence_transformers import SentenceTransformer
from sklearn.cluster import AgglomerativeClustering

truststore.inject_into_ssl()  # usa os certificados do sistema (o Python do python.org não acha os dele)

# Google News traz vários veículos num feed só (campo <source>); os outros completam.
FEEDS = {
    "Google News BR": "https://news.google.com/rss?hl=pt-BR&gl=BR&ceid=BR:pt-419",
    "Google News World": "https://news.google.com/rss/topics/CAAqKggKIiRDQkFTRlFvSUwyMHZNRGx1YlY4U0JYQjBMVUpTR2dKQ1VpZ0FQAQ?hl=pt-BR&gl=BR&ceid=BR:pt-419",
    "G1": "https://g1.globo.com/rss/g1/",
    "Folha": "https://feeds.folha.uol.com.br/emcimadahora/rss091.xml",
    "BBC Brasil": "https://feeds.bbci.co.uk/portuguese/rss.xml",
    "Agência Brasil": "https://agenciabrasil.ebc.com.br/rss/ultimasnoticias/feed.xml",
    "CNN Brasil": "https://www.cnnbrasil.com.br/feed/",
    "BBC World": "https://feeds.bbci.co.uk/news/world/rss.xml",
    "The Guardian World": "https://www.theguardian.com/world/rss",
}
# o mesmo veículo vem com nomes diferentes no Google News e no feed direto
ALIASES = {"folha de s.paulo": "Folha", "g1": "G1", "o globo": "O Globo", "cnn brasil": "CNN Brasil",
           "bbc news brasil": "BBC Brasil", "bbc": "BBC World", "bbc news": "BBC World", "the guardian": "The Guardian World"}
SIM = float(os.getenv("SIM", "0.6"))
TOP = int(os.getenv("TOP", "5"))
OUT = Path(__file__).parent / "out"


def clean(s: str) -> str:
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", s or ""))).strip()


def collect() -> list[dict]:
    now, items, seen = time.time(), [], set()
    for feed_name, url in FEEDS.items():
        d = feedparser.parse(url, agent="englinow-spike/0.1")
        if d.bozo and not d.entries:
            print(f"  ! {feed_name}: {d.bozo_exception}")
            continue
        n = 0
        for e in d.entries:
            t = e.get("published_parsed") or e.get("updated_parsed")
            if t and now - calendar.timegm(t) > 24 * 3600:
                continue
            title, source = clean(e.get("title")), feed_name
            if feed_name.startswith("Google News"):
                source = e.get("source", {}).get("title") or feed_name
                title = title.removesuffix(f" - {source}")
                source = ALIASES.get(source.lower(), source)
                summary = ""  # no GN o resumo só repete títulos relacionados
            else:
                summary = clean(e.get("summary"))[:300]
            key = title.lower()
            if not title or key in seen:
                continue
            seen.add(key)
            items.append({"title": title, "summary": summary, "source": source, "link": e.get("link")})
            n += 1
        print(f"  {feed_name}: {n}")
    return items


def cluster(items: list[dict]) -> list[list[dict]]:
    model = SentenceTransformer("paraphrase-multilingual-MiniLM-L12-v2")
    emb = model.encode([f"{i['title']}. {i['summary'][:200]}" for i in items], normalize_embeddings=True)
    labels = AgglomerativeClustering(
        n_clusters=None, distance_threshold=1 - SIM, metric="cosine", linkage="average"
    ).fit_predict(emb)
    groups: dict[int, list[dict]] = {}
    for item, label in zip(items, labels):
        groups.setdefault(int(label), []).append(item)
    # ranking = nº de veículos distintos (shortcut: sem cotas por categoria, entram na change cluster/rank)
    return sorted(groups.values(), key=lambda g: (len({i["source"] for i in g}), len(g)), reverse=True)


class Fact(BaseModel):
    text: str
    sources: list[str]


class Facts(BaseModel):
    facts: list[Fact]


INSTRUCTIONS = """You receive headlines and short summaries from several news outlets about the same story.
List the atomic factual claims (who, what, where, when, numbers) as short English sentences, even if the items are in Portuguese.
Use ONLY what the items say; never add outside knowledge or guesses.
Each claim appears ONCE: if several outlets say the same thing in different words, merge it into one claim and list all of them.
For each claim, list the exact outlet names (as given) whose item states it.
Ignore items about a different event than the main story.
Do not include victims' names."""


def keep(facts: Facts, real_sources: set[str]) -> bool:
    """Corte B: o fato principal com 2+ veículos e 3+ fatos com fonte real (os de 1 fonte entram atribuídos).
    shortcut: "principal" = qualquer fato confirmado (no spike sempre foi o da manchete); marcar pelo LLM se um eval mostrar o contrário."""
    return len(confirmed(facts, real_sources)) >= 1 and sum(1 for f in facts.facts if set(f.sources) & real_sources) >= 3


def confirmed(facts: Facts, real_sources: set[str]) -> list[Fact]:
    """Fatos sustentados por 2+ veículos reais do grupo (a lista do LLM não é confiável)."""
    return [f for f in facts.facts if len(set(f.sources) & real_sources) >= 2]


def llm_model() -> str | None:
    if m := os.getenv("LLM_MODEL"):
        return m
    if os.getenv("GEMINI_API_KEY"):
        return "google:gemini-3.5-flash-lite"
    if os.getenv("GROQ_API_KEY"):
        return "groq:llama-3.3-70b-versatile"
    return None


def extract(groups: list[list[dict]], model: str) -> list[dict]:
    from pydantic_ai import Agent

    agent = Agent(model, output_type=Facts, instructions=INSTRUCTIONS)
    results = []
    for g in [g for g in groups if len({i["source"] for i in g}) >= 2][:TOP]:
        prompt = "\n".join(f"- [{i['source']}] {i['title']}. {i['summary']}" for i in g)
        facts = agent.run_sync(prompt).output
        ok = confirmed(facts, {i["source"] for i in g})
        results.append({
            "headline": g[0]["title"],
            "sources": sorted({i["source"] for i in g}),
            "facts": [f.model_dump() for f in facts.facts],
            "confirmed": len(ok),
            "kept": keep(facts, {i["source"] for i in g}),
        })
    return results


def main() -> None:
    assert len(confirmed(Facts(facts=[Fact(text="x", sources=["A", "B"]), Fact(text="y", sources=["A", "Z"])]), {"A", "B"})) == 1

    three = [Fact(text=t, sources=["A"]) for t in "xyz"]
    assert keep(Facts(facts=[Fact(text="w", sources=["A", "B"]), *three[:2]]), {"A", "B"})
    assert not keep(Facts(facts=three), {"A", "B"})  # nenhum confirmado
    assert not keep(Facts(facts=[Fact(text="w", sources=["A", "B"]), Fact(text="v", sources=["Z"])]), {"A", "B"})  # fonte inventada não conta

    print("Coletando RSS (últimas 24h)...")
    items = collect()
    if len(items) < 2:
        raise SystemExit("Coleta veio vazia: confira a rede/feeds.")
    print(f"{len(items)} itens. Agrupando (SIM={SIM})...")
    groups = cluster(items)
    multi = [g for g in groups if len({i["source"] for i in g}) >= 2]
    print(f"{len(groups)} grupos, {len(multi)} com 2+ veículos.\n\nTop 15:")
    for g in groups[:15]:
        srcs = sorted({i["source"] for i in g})
        print(f"\n[{len(srcs)} veículos, {len(g)} itens] {', '.join(srcs)}")
        for i in g[:6]:
            print(f"   - {i['title'][:110]}")

    report = {"at": datetime.now(timezone.utc).isoformat(), "sim": SIM, "items": len(items),
              "groups": len(groups), "multi_source": len(multi), "top": groups[:30]}
    if model := llm_model():
        print(f"\nExtraindo fatos dos {TOP} primeiros com {model}...")
        report["model"] = model
        report["facts"] = extract(groups, model)
        for r in report["facts"]:
            print(f"\n{'MANTIDA' if r['kept'] else 'DESCARTADA'} ({r['confirmed']} confirmados) {r['headline'][:90]}")
            for f in r["facts"]:
                print(f"   - {f['text']}  {f['sources']}")
    else:
        print("\nSem GEMINI_API_KEY/GROQ_API_KEY: pulando extração de fatos.")

    OUT.mkdir(exist_ok=True)
    path = OUT / f"{datetime.now():%Y-%m-%d_%H%M}.json"
    path.write_text(json.dumps(report, ensure_ascii=False, indent=2))
    print(f"\nRelatório: {path}")


if __name__ == "__main__":
    main()
