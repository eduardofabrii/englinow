# /// script
# requires-python = ">=3.12"
# dependencies = [
#   "httpx>=0.27",
#   "feedparser>=6",
#   "truststore>=0.10",
#   "pydantic-ai-slim[google,groq]>=1",
# ]
# ///
"""Spike 04: as notícias do spike 01 conseguem foto com licença que mostre o assunto?

Rodar da raiz do repo, depois do spike 01:  uv run --env-file .env spikes/04-imagens/spike.py
Fontes, em ordem: Agência Brasil (RSS por seção + crédito da foto), Wikimedia Commons, Flickr (só com FLICKR_API_KEY).
Com GEMINI_API_KEY/GROQ_API_KEY a IA monta as buscas; com GEMINI_API_KEY um juiz de visão aprova a foto.
Sem chave: buscas por heurística e nenhuma foto julgada (a prancha HTML serve para julgar a olho).
Variáveis: TOP (notícias, padrão 12), REPORT (JSON do spike 01; padrão o mais recente).
"""
import html
import json
import os
import re
import time
import unicodedata
from datetime import datetime, timedelta, timezone
from pathlib import Path

import feedparser
import httpx
import truststore
from pydantic import BaseModel

truststore.inject_into_ssl()

ROOT = Path(__file__).resolve().parents[2]
OUT = Path(__file__).parent / "out"
TOP = int(os.getenv("TOP", "12"))
# A Wikimedia bloqueia (403) User-Agent sem contato: https://w.wiki/4wJS
UA = {"User-Agent": f"englinow-spike/0.1 (+{os.getenv('CONTACT', 'https://github.com/eduardofabrii/englinow')})"}
AB_SECTIONS = ["ultimasnoticias", "politica", "economia", "geral", "internacional", "justica",
               "saude", "esportes", "meio-ambiente", "direitos-humanos", "educacao"]
STOP = set("""para pelo pela pelos pelas como mais menos sobre após apos entre contra desde até ate este esta
esse essa isso aqui onde quando porque depois antes ainda também tambem muito muita outros outras outro outra
seus suas deve devem será sera foram está estao estão diz dizem veja vídeo video ano anos dias novo nova
from with that this have will about after their what more into than they says said over""".split())
SENSITIVE = re.compile(r"\b(mort[oae]s?|morre|feridos?|acidente|assassin\w*|homic\w*|estupr\w*|crime|vítima\w*|"
                       r"desaparecid\w*|baleado|tiroteio|conden\w*|pres[oa]s?|pris[aã]o|julgament\w*|julgad[oa]s?|cust[oó]dia|"
                       r"acusad[oa]s?|r[eé]us?|suspeit[oa]s?|killed|dead|death|murder|crash|convicted|sentenced|"
                       r"arrest\w*|prison|trial|suspect\w*|custody)\b", re.I)
OPEN_LICENSE = re.compile(r"^(cc[ -]?by(-sa)?( \d\.\d)?( [a-z-]+)?|cc0( 1\.0)?|public domain|pd[-\w]*|no restrictions)$", re.I)
FLICKR_LICENSES = {"4": "CC BY 2.0", "5": "CC BY-SA 2.0", "7": "Sem restrição conhecida", "8": "Governo dos EUA",
                   "9": "CC0", "10": "Domínio público"}


def norm(s: str) -> str:
    return unicodedata.normalize("NFKD", s.lower()).encode("ascii", "ignore").decode()


def tokens(s: str) -> set[str]:
    return {w for w in re.findall(r"[a-z0-9]{4,}", norm(s)) if w not in STOP}


def overlap(a: set[str], b: set[str]) -> float:
    return len(a & b) / min(len(a), len(b)) if a and b and len(a & b) >= 3 else 0.0


def entities(title: str) -> list[str]:
    """Heurística sem LLM: sequências de palavras com maiúscula (Lula, PT, Equador, Luigi Mangione).
    shortcut: também pega a 1ª palavra do título ("Enchentes"); o LLM substitui isto quando houver chave."""
    words = re.findall(r"[\wÀ-ÿ']+", title)
    ents, cur = [], []
    for w in words:
        if w[0].isupper() and len(w) > 1 and not w[0].isdigit() and norm(w) not in {"video", "analise"}:
            cur.append(w)
        else:
            if cur: ents.append(" ".join(cur))
            cur = []
    if cur: ents.append(" ".join(cur))
    return list(dict.fromkeys(ents))


# ---------- LLM (opcional) ----------

class Plan(BaseModel):
    queries: list[str]      # 2-3 buscas curtas, em inglês, para banco de fotos (entidades + assunto)
    sensitive: bool         # morte, crime, acidente: sem foto de pessoas


class Verdict(BaseModel):
    shows_subject: bool     # a foto mostra o assunto da notícia
    is_event: bool          # é do próprio evento, não só ilustrativa
    shows_people: bool      # aparece alguma pessoa reconhecível (rosto ou corpo)
    reason: str


def text_model() -> str | None:
    if m := os.getenv("LLM_MODEL"): return m
    if os.getenv("GEMINI_API_KEY"): return "google:gemini-3.5-flash-lite"
    if os.getenv("GROQ_API_KEY"): return "groq:llama-3.3-70b-versatile"
    return None


def ask(models: list[str], output_type, system: str, prompt):
    """Chama o LLM com reserva: 2 tentativas por modelo, depois o próximo (o Gemini dá 503/429 em pico).
    Devolve None se nenhum responder; quem chama decide o que fazer sem resposta."""
    from pydantic_ai import Agent
    for m in models:
        for attempt in range(2):
            try:
                return Agent(m, output_type=output_type, system_prompt=system).run_sync(prompt).output
            except Exception as e:  # 503, 429, saída inválida: todos tratados igual num spike
                ERRORS.append(f"{m}: {type(e).__name__} {str(e)[:80]}")
                time.sleep(3 + 5 * attempt)
    return None


def heuristic_plan(titles: list[str]) -> Plan:
    ents = entities(titles[0]) or [" ".join(sorted(tokens(titles[0]))[:3])]
    return Plan(queries=[" ".join(ents[:3]), *ents[:2]], sensitive=bool(SENSITIVE.search(" ".join(titles))))


def plan(titles: list[str], model: str | None) -> tuple[Plan, str]:
    if not model:
        return heuristic_plan(titles), "heurística"
    p = ask([model, "google:gemini-3.5-flash"], Plan, (
        "Você recebe títulos de uma mesma notícia. Gere 2 a 3 buscas curtas para achar uma foto real do assunto "
        "em bancos de imagem (Wikimedia Commons, Flickr): nomes próprios completos de lugares, órgãos, pessoas "
        "públicas ou espécies, em inglês ou no nome original. Marque sensitive se envolver morte, crime, acidente "
        "ou vítimas."), "\n".join(titles[:6]))
    return (p, "llm") if p else (heuristic_plan(titles), "heurística (LLM falhou)")


def judge(img_url: str, titles: list[str]) -> Verdict | None:
    from pydantic_ai import BinaryContent
    try:
        data = httpx.get(img_url, headers=UA, follow_redirects=True, timeout=30)
    except httpx.HTTPError:
        return None
    models = [os.getenv("VISION_MODEL", "google:gemini-3.5-flash"), "google:gemini-3.5-flash-lite"]
    return ask(models, Verdict, (
        "Você confere se uma foto pode ilustrar uma notícia. Seja rigoroso: mostrar o assunto quer dizer a pessoa, "
        "o lugar, o órgão ou o objeto da notícia, não algo só parecido."),
        ["Notícia:\n" + "\n".join(titles[:4]),
         BinaryContent(data=data.content, media_type=data.headers.get("content-type", "image/jpeg").split(";")[0])])


# ---------- fontes ----------

def ab_feed(client: httpx.Client) -> list[dict]:
    seen, items = set(), []
    for s in AB_SECTIONS:
        try:
            feed = feedparser.parse(client.get(f"https://agenciabrasil.ebc.com.br/rss/{s}/feed.xml").text)
        except httpx.HTTPError:
            continue  # uma seção fora do ar não para o resto
        for e in feed.entries:
            if e.link not in seen:
                seen.add(e.link)
                items.append({"title": html.unescape(e.title), "link": e.link})
    return items


def ab_photo(client: httpx.Client, link: str) -> dict | None:
    page = client.get(link).text
    img = re.search(r'<meta property="og:image" content="([^"]+)"', page)
    credit = re.search(r"©\s*([^<]+?)</", page) or re.search(r'Foto:\s*([^"<]+)"', page)
    if not img or not credit: return None
    credit = html.unescape(credit.group(1)).strip()
    if "direitos reservados" in credit.lower() or "agência brasil" not in credit.lower():
        return None  # foto de agência parceira: não tem a mesma política de reprodução
    day = re.search(r"/image/(\d{4})/(\d{2})/(\d{2})/", img.group(1))
    taken = datetime(*map(int, day.groups()), tzinfo=timezone.utc) if day else None
    return {"source": "Agência Brasil", "url": img.group(1), "page_url": link, "author": credit.split("/")[0],
            "license": "Reprodução autorizada com fins jornalísticos, citando a fonte",
            "license_url": "https://agenciabrasil.ebc.com.br/sobre", "taken": taken.isoformat() if taken else None}


ERRORS: list[str] = []


def commons(client: httpx.Client, q: str, n: int = 3) -> list[dict]:
    for attempt in range(4):  # a busca da Commons responde "too busy" com frequência: espera e tenta de novo
        time.sleep(1 + 3 * attempt)
        r = client.get("https://commons.wikimedia.org/w/api.php", params={
            "action": "query", "format": "json", "generator": "search", "gsrnamespace": 6, "gsrlimit": n,
            "gsrsearch": f"{q} filetype:bitmap", "prop": "imageinfo", "iiprop": "url|extmetadata", "iiurlwidth": 960,
            "iiextmetadatafilter": "LicenseShortName|LicenseUrl|Artist|DateTimeOriginal"}).json()
        if "error" not in r: break
    else:
        ERRORS.append(f"commons '{q}': {r['error'].get('code')}")
        return []
    out = []
    for p in sorted(r.get("query", {}).get("pages", {}).values(), key=lambda p: p.get("index", 99)):
        ii = p["imageinfo"][0]; m = ii.get("extmetadata", {})
        lic = m.get("LicenseShortName", {}).get("value", "")
        if not OPEN_LICENSE.match(lic.strip()): continue
        out.append({"source": "Wikimedia Commons", "url": ii["thumburl"], "page_url": ii["descriptionurl"],
                    "author": re.sub(r"<[^>]+>", "", m.get("Artist", {}).get("value", "")).strip()[:80],
                    "license": lic, "license_url": m.get("LicenseUrl", {}).get("value", ""),
                    "taken": m.get("DateTimeOriginal", {}).get("value", "")[:10] or None, "query": q})
    return out


def flickr(client: httpx.Client, q: str, n: int = 3) -> list[dict]:
    key = os.getenv("FLICKR_API_KEY")
    if not key: return []
    r = client.get("https://api.flickr.com/services/rest/", params={
        "method": "flickr.photos.search", "api_key": key, "text": q, "license": ",".join(FLICKR_LICENSES),
        "sort": "relevance", "content_type": 1, "safe_search": 1, "per_page": n, "format": "json",
        "nojsoncallback": 1, "extras": "license,owner_name,url_l,url_m,date_taken"}).json()
    return [{"source": "Flickr", "url": p.get("url_l") or p.get("url_m"), "author": p.get("ownername", ""),
             "page_url": f"https://www.flickr.com/photos/{p['owner']}/{p['id']}",
             "license": FLICKR_LICENSES[str(p["license"])], "license_url": "https://www.flickr.com/creativecommons/",
             "taken": (p.get("datetaken") or "")[:10] or None, "query": q}
            for p in r.get("photos", {}).get("photo", []) if p.get("url_l") or p.get("url_m")]


def kind(c: dict, now: datetime) -> str:
    """Palpite sem visão: foto de até 3 dias é do evento; mais antiga é ilustrativa (foto de arquivo)."""
    try:
        t = datetime.fromisoformat(c["taken"][:10]).replace(tzinfo=timezone.utc)
        return "event" if now - t <= timedelta(days=3) else "illustrative"
    except (TypeError, ValueError):
        return "illustrative"


# ---------- relatório ----------

def board(rows: list[dict], path: Path) -> None:
    cards = []
    for r in rows:
        c = r["chosen"]
        img = (f'<img src="{html.escape(c["url"])}">' if c else
               f'<div class="fb">{"tema sensível · capa da categoria" if r["sensitive"] else "sem foto · capa da categoria"}</div>')
        cred = (f'<div class="cr">Foto: {html.escape(c["author"] or "?")} / {c["source"]} · {html.escape(c["license"])}'
                f' · <b>{"do evento" if c["kind"] == "event" else "ilustrativa"}</b></div>') if c else ""
        v = r.get("verdict")
        jv = (f'<div class="jv {"ok" if r["approved"] else "no"}">juiz: {html.escape(v["reason"])}</div>' if v
              else '<div class="jv">sem juiz (sem GEMINI_API_KEY)</div>')
        alts = "".join(f'<img title="{html.escape(a["source"] + " · " + (a.get("query") or ""))}" src="{html.escape(a["url"])}">'
                       for a in r["candidates"][1:5])
        cards.append(f'<div class="card"><div class="ph">{img}</div><div class="bd"><div class="n">{r["n_sources"]} veículos</div>'
                     f'<h3>{html.escape(r["headline"])}</h3>{cred}{jv}<div class="q">buscas: {html.escape(" | ".join(r["queries"]))}</div>'
                     f'<div class="alts">{alts}</div></div></div>')
    with_photo = sum(1 for r in rows if r["chosen"])
    path.write_text(f"""<!DOCTYPE html><meta charset="utf-8"><title>Spike 04 · imagens</title>
<style>body{{font:14px Inter,system-ui;background:#F4F5FB;color:#1A1A4B;margin:32px}}h1{{font-size:24px}}
.grid{{display:grid;grid-template-columns:repeat(3,1fr);gap:18px}}.card{{background:#fff;border-radius:18px;overflow:hidden}}
.ph img,.fb{{width:100%;height:200px;object-fit:cover;display:block}}.fb{{background:#E7EBFF;display:grid;place-items:center;color:#6b6b85}}
.bd{{padding:12px 14px}}h3{{font-size:16px;margin:4px 0 8px}}.n{{font-size:11px;color:#8a8ea8}}.cr,.q{{font-size:12px;color:#6b6b85;margin-top:4px}}
.jv{{font-size:12px;margin-top:4px}}.ok{{color:#1E7A48}}.no{{color:#B8401F}}.alts img{{width:64px;height:44px;object-fit:cover;border-radius:6px;margin:6px 4px 0 0}}</style>
<h1>Spike 04 · {with_photo} de {len(rows)} notícias com foto candidata</h1><div class="grid">{''.join(cards)}</div>""")


def main() -> None:
    assert entities("Boulos e outros 14 ex-Psol se filiam ao PT em ato com Lula") == ["Boulos", "Psol", "PT", "Lula"]
    assert overlap(tokens("Aeroportos do país devem receber 8,5 milhões de passageiros"),
                   tokens("Aeroportos devem receber 8,5 milhões de passageiros até 5/1")) == 1.0
    assert SENSITIVE.search("Militar dos EUA é condenado por lucrar com apostas") and not SENSITIVE.search("Boulos se filia ao PT")
    assert OPEN_LICENSE.match("CC BY-SA 4.0") and OPEN_LICENSE.match("Public domain") and not OPEN_LICENSE.match("CC BY-NC 2.0")

    report = Path(os.getenv("REPORT") or max((ROOT / "spikes/01-rss-cluster-facts/out").glob("*.json")))
    groups = json.loads(report.read_text())["top"][:TOP]
    model, now = text_model(), datetime.now(timezone.utc)
    print(f"{len(groups)} notícias de {report.name}. Buscas: {model or 'heurística'}. Juiz: {'Gemini' if os.getenv('GEMINI_API_KEY') else 'nenhum'}.")

    rows = []
    with httpx.Client(headers=UA, follow_redirects=True, timeout=30) as client:
        ab = ab_feed(client)
        print(f"Agência Brasil: {len(ab)} matérias recentes nos feeds.\n")
        for g in groups:
            titles = [i["title"] for i in g]
            p, plan_by = plan(titles, model)
            p.sensitive = p.sensitive or bool(SENSITIVE.search(" ".join(titles)))  # o LLM sozinho deixou passar "condenado"
            cands: list[dict] = []
            gt = set().union(*(tokens(t) for t in titles))
            links = [i["link"] for i in g if "agenciabrasil.ebc.com.br" in i["link"]]
            links += [a["link"] for a in sorted(ab, key=lambda a: -overlap(gt, tokens(a["title"]))) if overlap(gt, tokens(a["title"])) >= 0.5][:2]
            for link in dict.fromkeys(links):
                try:
                    if c := ab_photo(client, link): cands.append(c)
                except httpx.HTTPError:
                    pass
            for q in p.queries[:3]:
                try:
                    cands += commons(client, q) + flickr(client, q)
                except (httpx.HTTPError, ValueError):
                    pass
            cands = list({c["url"]: c for c in cands}.values())
            for c in cands: c["kind"] = kind(c, now)

            chosen, verdict, approved = None, None, False
            if os.getenv("GEMINI_API_KEY"):
                for c in cands[:3]:  # no máximo 3 chamadas de visão por notícia
                    v = judge(c["url"], titles)
                    if v is None: continue  # juiz não respondeu: a foto não entra sem aprovação
                    # tema sensível: nenhuma pessoa na foto, decidido aqui e não pelo juiz (ADR 0003)
                    if v.shows_subject and not (p.sensitive and v.shows_people):
                        # "do evento" só se a data da foto também disser; o juiz chamou foto de 2017 de evento
                        c["kind"] = "event" if v.is_event and c["kind"] == "event" else "illustrative"
                        chosen, verdict, approved = c, v.model_dump(), True
                        break
                    verdict = v.model_dump()
            elif cands and not p.sensitive:
                chosen = cands[0]  # sem juiz: a primeira candidata, para julgar a olho na prancha
            rows.append({"headline": titles[0], "n_sources": len({i["source"] for i in g}), "queries": p.queries, "plan_by": plan_by,
                         "sensitive": p.sensitive, "candidates": cands, "chosen": chosen, "verdict": verdict, "approved": approved})
            tag = f"{chosen['source']} ({chosen['kind']})" if chosen else ("SENSÍVEL" if p.sensitive else "sem foto")
            print(f"[{tag:28}] {titles[0][:80]}  · {len(cands)} candidatas")

    OUT.mkdir(exist_ok=True)
    stem = OUT / f"{datetime.now():%Y-%m-%d_%H%M}"
    stem.with_suffix(".json").write_text(json.dumps(rows, ensure_ascii=False, indent=2, default=str))
    board(rows, stem.with_suffix(".html"))
    n = len(rows); wp = sum(1 for r in rows if r["chosen"])
    print(f"\nCom foto: {wp}/{n} · do evento (palpite pela data): {sum(1 for r in rows if r['chosen'] and r['chosen']['kind'] == 'event')}"
          f" · sensíveis: {sum(r['sensitive'] for r in rows)}"
          f" · buscas com erro: {len(ERRORS)}\nPrancha: {stem.with_suffix('.html')}")


if __name__ == "__main__":
    main()
