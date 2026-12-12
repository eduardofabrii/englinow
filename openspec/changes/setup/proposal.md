## Why

Os spikes confirmaram que o agrupamento, o TTS e o pré-render cabem no custo zero, mas ainda não existe o caminho de ponta a ponta: um job diário que liga Java → Python → Angular e publica o site. Montar esse esqueleto primeiro, com tudo de mentira mas publicado de verdade, faz cada change seguinte (collect, cluster, ai-generate...) só trocar uma peça que já roda em produção.

## What Changes

- `/ai-service`: projeto Python com uv e FastAPI, com `GET /health` e `POST /v1/rewrite`, que devolve textos A2/B1/B2 de exemplo (stub, sem LLM). Tem Dockerfile e testes com pytest.
- `/pipeline`: projeto Java 21 + Spring Boot sem web (Maven). Ao rodar, chama o `/v1/rewrite` com uma notícia fixa e grava `content/index.json` e `content/news/{slug}.json` na pasta de conteúdo do `/web`. Termina com código de saída diferente de zero se o ai-service falhar.
- `/web`: app Angular 22 com `outputMode: "static"`, home com a lista e uma página por notícia pré-renderizada a partir do `index.json` (o mesmo padrão do spike 03, sem Express).
- `.github/workflows/daily.yml`: cron 1x/dia + disparo manual. Sobe o ai-service em container, roda o pipeline, faz o build do web e publica `dist` na branch `site` com force-push de 1 commit.
- Cloudflare Pages ligado à branch `site` (configuração manual feita pelo usuário no painel).
- `docs/adr/` com os primeiros ADRs (arquitetura geral e sem banco).

## Capabilities

### New Capabilities
- `daily-run`: execução diária do pipeline: agenda, chamada ao ai-service, export do conteúdo e falha visível quando uma etapa quebra.
- `site-publish`: geração do site estático a partir do conteúdo exportado e publicação na branch `site` servida pelo Cloudflare Pages.

### Modified Capabilities
(nenhuma)

## Impact

- Pastas novas `/pipeline`, `/ai-service`, `/web`, `/docs/adr` e o workflow `daily.yml`. Os spikes continuam em `/spikes`, sem mudança.
- Branch nova `site` no GitHub (gerada pelo job, nunca editada à mão).
- Dependências: Spring Boot 3.x, FastAPI, uvicorn, pytest, Angular 22. Nenhum serviço pago e nenhum segredo nesta change: o deploy usa só o `GITHUB_TOKEN` do próprio job.
