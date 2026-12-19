# englinow

**English, every day.** As notícias do dia reescritas em inglês em três níveis (Beginner · A2, Intermediate · B1, Advanced · B2), com áudio.

Projeto de estudo e portfólio, com custo zero: um job diário no GitHub Actions gera tudo e o site estático é servido pelo Cloudflare Pages. Arquitetura em [docs/adr/0001-arquitetura.md](docs/adr/0001-arquitetura.md) e [docs/adr/0002-sem-banco.md](docs/adr/0002-sem-banco.md). As specs ficam em [`openspec/`](openspec/).

| Pasta | O que é | Stack |
|---|---|---|
| [`pipeline/`](pipeline/) | coleta, estado, orquestração e export do conteúdo | Java 21, Spring Boot 4 (sem web), Maven |
| [`ai-service/`](ai-service/) | toda a IA (reescrita por nível, validação, TTS) | Python 3.12, FastAPI, uv |
| [`web/`](web/) | site estático, uma página pré-renderizada por notícia | Angular 22, Node 24 |
| [`contract/`](contract/) | formato do conteúdo que o pipeline grava e o site lê (JSON Schema + exemplos) | JSON Schema 2020-12 |
| [`spikes/`](spikes/) | experimentos que embasaram as decisões | |

## Rodar localmente

Pré-requisitos: Docker, Java 21, [uv](https://docs.astral.sh/uv/) e Node 24 (`nvm use`).

```bash
# 1. ai-service em container (testes: cd ai-service && uv run pytest)
docker build -t englinow-ai ai-service
docker run -d --name englinow-ai -p 8000:8000 englinow-ai

# 2. pipeline: grava web/public/content (testes: ./mvnw test)
cd pipeline && ./mvnw -q package && java -jar target/pipeline-0.0.1-SNAPSHOT.jar && cd ..

# 3. site estático em web/dist/web/browser
cd web && npm ci && npx ng build
```

O mesmo fluxo roda todo dia em [`.github/workflows/daily.yml`](.github/workflows/daily.yml), que no final publica o site na branch `site`.

Depois de mudar a API do ai-service, regenere o contrato com `cd ai-service && uv run python -m englinow_ai.openapi`.
