# ADR 0001: Monólito modular rodando no GitHub Actions

- Status: aceito (2026-12-10)

## Contexto

O englinow precisa custar zero, ser simples de manter por uma pessoa e ter IA de verdade. O conteúdo muda 1 vez por dia.

## Decisão

- Nenhum servidor ligado o tempo todo. Um workflow do GitHub Actions (repositório público, cron diário) roda tudo, e o site estático vai para o Cloudflare Pages pela branch `site`.
- Monólito modular com três pastas: `/pipeline` (Java 21 + Spring Boot sem web: coleta, estado, orquestração, export), `/ai-service` (Python + FastAPI: toda a IA; sobe como container durante o job; o Java chama por HTTP seguindo `ai-service/openapi.json`) e `/web` (Angular, pré-render de uma página por notícia).
- Contrato entre pipeline e web: `content/index.json` e `content/news/{slug}.json`.

## Alternativas descartadas

- Microsserviços ou Kubernetes: custo e complexidade sem ganho para 1 execução por dia.
- Hostinger ou VPS: não tem plano grátis, a hospedagem compartilhada não roda Java e a VPS exige pagar 24 meses adiantados.
- Tudo em Python ou tudo em Java: o Java fica por ser o uso real no portfólio; a IA fica em Python por causa do ecossistema (PydanticAI, spaCy, Kokoro).

## Consequências

- O job inteiro precisa caber no tempo e na memória de um runner grátis. Os spikes 02 e 03 mostraram folga.
- O push diário na `site` mantém o cron ativo (o GitHub desliga o agendamento depois de 60 dias sem atividade).
