## Context

O repositório só tem os spikes (`/spikes/01..03`), que já provaram cada peça sozinha: o agrupamento com MiniLM, o Kokoro no Actions (~65 s para 3 níveis) e o pré-render com Angular 22 (1000 rotas em ~3 s). Motivação em proposal.md. Requisitos em `specs/daily-run` e `specs/site-publish`.

Restrições que guiam o desenho: custo zero, nenhum segredo nesta change, tudo rodando dentro de um job do GitHub Actions.

## Goals / Non-Goals

**Goals:**
- Um job diário verde que publica um site real com 1 notícia fixa, passando por todas as camadas (Java → HTTP → Python → JSON → Angular → branch `site` → Pages).
- Cada módulo com build e teste próprios rodando no Mac com um comando.

**Non-Goals:**
- Coleta de RSS, agrupamento, LLM, TTS e estado entre execuções (cada um tem a sua change).
- Contrato de conteúdo final (change `content-contract`): aqui vale o formato mínimo do spike 03.
- Design visual: o web só precisa de HTML correto, sem a marca.

## Decisions

### D1. Maven com wrapper no `/pipeline`
Maven (`./mvnw`) com Spring Boot 4.x e Java 21, gerado pelo start.spring.io. `spring.main.web-application-type=none` e um `CommandLineRunner` que roda e encerra.
- Alternativa: Gradle. É mais rápido em builds grandes, mas aqui o projeto é pequeno, e Maven é o mais comum em vagas Java.

### D2. Cliente HTTP escrito à mão, contrato vindo do FastAPI
O FastAPI gera o OpenAPI. O `ai-service/openapi.json` fica versionado, e um teste do pytest falha se ele divergir do gerado. O Java usa `RestClient` com records que espelham esse arquivo.
- Alternativa: openapi-generator no Maven. Gera muito código e um plugin a mais para 2 endpoints. Reavaliar quando houver mais de ~4 endpoints.

### D3. ai-service em container no job
Dockerfile baseado na imagem oficial do uv. No job: `docker build`, `docker run -d -p 8000:8000` e espera em `GET /health` com limite de 60 s (spec "Serviço de IA saudável").
- Alternativa: `uv run uvicorn` direto no runner. É mais rápido, mas a decisão do projeto é rodar como container, e isso garante que o mesmo artefato roda no Mac e no job.

### D4. Pipeline grava direto em `web/public/content`
A pasta vem da propriedade `englinow.content-dir` (padrão `../web/public/content`). Ela fica no `.gitignore` do web, porque nesta change o conteúdo não é estado: ele é refeito a cada execução. O slug segue `AAAA-MM-DD-titulo-em-kebab`.
- Alternativa: gravar em `/content` na raiz e copiar no build. Seria um passo a mais sem ganho por enquanto.

### D5. Publicação por force-push na branch `site`
O job usa `permissions: contents: write` e, dentro de `web/dist/web/browser`, roda `git init`, faz 1 commit e `git push --force origin HEAD:site`. O Cloudflare Pages fica ligado à branch `site`, sem comando de build e com a raiz como saída.
- Alternativa: deploy pelo `wrangler pages deploy`. Exige um token da Cloudflare como segredo e tira o histórico do GitHub do caminho. Fica descartado enquanto a branch der conta.

### D6. Web a partir do spike 03, sem Express
O `/web` repete a configuração do spike 03 (`outputMode: "static"`, `getPrerenderParams` lendo o `index.json`, `httpResource`), sem `server.ts` e sem Express. Cada rota define o próprio `title`, que foi o achado do spike.

### D7. Cron às 09:00 UTC (06:00 em Brasília)
Notícias do dia anterior prontas de manhã. O push diário na `site` conta como atividade e impede o GitHub de desligar o cron depois de 60 dias.

## Risks / Trade-offs

- [O Cloudflare Pages pede a ligação com o GitHub pelo painel, com OAuth] → É um passo manual do dono (tarefa 6.1). O job funciona e publica a branch `site` mesmo antes disso.
- [Records Java escritos à mão podem divergir do OpenAPI] → O teste de contrato do lado Python, mais o teste de integração do pipeline contra o container, pegam a divergência no próprio job.
- [Force-push apaga o histórico do site] → Isso é intencional: o histórico que importa está na `main`, e o rollback é rodar o job de novo num commit anterior.
- [Docker build a cada execução deixa o job mais lento] → Aceitável nesta change (imagem pequena). Cache de camadas entra quando o Kokoro e o spaCy chegarem.

## Migration Plan

Não há nada em produção. Rollback: desligar o workflow ou apagar a branch `site`.

## Open Questions

- Domínio próprio: fica para a change `deploy`. Nesta change o site usa o endereço `*.pages.dev`.
