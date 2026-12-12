# Spike 01: agrupar 1 dia de RSS + extrair fatos

Pergunta: título + chamada de RSS, agrupados com `paraphrase-multilingual-MiniLM-L12-v2` + cosseno, dão notícias com 2+ veículos e fatos confirmados suficientes para o corte (≥ 3 fatos com 2+ fontes)?

```bash
cp .env.example .env   # preencha GEMINI_API_KEY ou GROQ_API_KEY
uv run --env-file .env spikes/01-rss-cluster-facts/spike.py
SIM=0.65 TOP=8 uv run --env-file .env spikes/01-rss-cluster-facts/spike.py
```

Sem chave, roda até o ranking. O relatório JSON fica em `out/` (no .gitignore).

## Resultados (2026-12-12, 9 feeds, últimas 24h)

- 372 itens, 295 grupos, 34 com 2+ veículos. A coleta inteira + embeddings leva ~1 min no Mac (a primeira vez baixa o modelo).
- **Agrupamento entre línguas funciona:** BBC World e Guardian (EN) caíram no mesmo grupo que G1, Folha e CNN Brasil (PT) para a explosão na Sérvia, o shutdown nos EUA e Puigdemont.
- **SIM=0.6** é o melhor corte por enquanto. Com 0.65 o pacote fiscal se divide e perde fontes. Com 0.7 sobram 21 grupos multi-fonte. A 0.6 alguns grupos ainda misturam temas próximos (alertas de tempo em estados diferentes, notícias soltas de agro), mas não no topo do ranking.
- Top 5 de hoje, todos bons candidatos: Sérvia (6 veículos), ajuste fiscal (4), shutdown nos EUA (4), caso Jeff Machado (3), Puigdemont (3).

## Achados para as specs

- **Normalizar o nome do veículo:** o Google News diz "Folha de S.Paulo" e o feed direto diz "Folha". Sem os aliases, o mesmo veículo contava duas vezes e inflava o ranking.
- **Colunas de opinião** ("Nome: título") e loterias entram como notícia. Filtrar por padrão de título/categoria na change `cluster/rank`.
- O Python do python.org no Mac não acha os certificados: `truststore` resolve (usa o Keychain, e no Actions usa o sistema).
- Um feed do Google News falhou uma vez com XML inválido e voltou na execução seguinte: a coleta precisa de retry e não pode falhar inteira por um feed.
- Resumo do Google News só repete títulos relacionados: usar só o título.

## Pendente

- Extração de fatos com LLM (Gemini Flash-Lite ou Groq) nos 5 primeiros grupos e o corte, que depende da chave no `.env`.
