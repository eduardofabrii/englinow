from fastapi.testclient import TestClient

from englinow_ai.main import app

client = TestClient(app)


def groups(*titles: str, sim: float | None = None) -> list[dict]:
    body = {"items": [{"id": i * 10, "title": t} for i, t in enumerate(titles)]}
    if sim is not None:
        body["sim"] = sim
    r = client.post("/v1/cluster", json=body)
    assert r.status_code == 200, r.text
    return r.json()["groups"]


def test_same_story_across_languages_and_different_stories():
    g = groups(
        "Explosion in Serbian factory kills 11",
        "Explosão em fábrica na Sérvia deixa 11 mortos",
        "Flamengo vence o Palmeiras e conquista o campeonato",
    )
    ids = sorted(sorted(x["ids"]) for x in g)
    assert ids == [[0, 10], [20]]


def test_every_item_in_exactly_one_group():
    titles = [f"Notícia número {n} sobre assunto {n * 7}" for n in range(12)]
    all_ids = [i for x in groups(*titles) for i in x["ids"]]
    assert sorted(all_ids) == [i * 10 for i in range(12)]


def test_single_item():
    assert groups("Só uma notícia") == [{"ids": [0], "category": groups("Só uma notícia")[0]["category"]}]


def test_rejects_empty_items():
    assert client.post("/v1/cluster", json={"items": []}).status_code == 422


def category(title: str) -> str:
    return groups(title)[0]["category"]


def test_categories():
    assert category("Ônibus cai em ribanceira e deixa 20 feridos na BR-116") == "accidents"
    assert category("Russia and Ukraine hold peace talks in Istanbul") == "world"
    assert category("Câmara aprova projeto do governo e texto segue para o Senado") == "politics"
    assert category("Polvo aprende a abrir pote de vidro em aquário e surpreende cientistas") == "curiosities"
    assert category("Inflação no Brasil desacelera e preço da gasolina cai nos postos") == "brazil"
