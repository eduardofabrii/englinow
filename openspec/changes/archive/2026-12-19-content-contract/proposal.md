## Why

O setup publica o site com o formato mínimo do spike 03: título e um texto por nível. As próximas changes (ai-generate, ai-tts, a imagem do ADR 0003 e o web-mvp do protótipo v2) precisam de um formato fechado para escrever e ler: categoria, resumo, parágrafos, vocabulário, áudio, fontes e foto com atribuição. Fixar o contrato agora, com um schema validado nos dois lados, deixa o pipeline e o web evoluírem em paralelo sem quebrar o site em silêncio.

## What Changes

- Pasta nova `/contract` com o JSON Schema de `index.json` e de `news/{slug}.json` e um exemplo completo de cada um.
- O formato da notícia passa a ter `schemaVersion`, `category`, `summary`, `sensitive`, `image` opcional (ADR 0003) e, em cada nível, `paragraphs`, `audio` opcional e `vocabulary`. **BREAKING** para o formato do setup: o `text` de cada nível vira `paragraphs`.
- O `index.json` passa a ter, por notícia, os dados do card da home: `category`, `summary` e `image` opcional, ordenados da mais nova para a mais velha.
- `/pipeline`: os records do export seguem o schema, campos ausentes não aparecem no JSON (nunca `null`), e o export valida cada arquivo contra o schema antes de gravar. Arquivo inválido faz o job falhar, e o site não muda.
- `/web`: tipos TypeScript do contrato num arquivo só, e o exemplo do `/contract` é checado contra eles no build.

## Capabilities

### New Capabilities
- `content-contract`: formato e validação do conteúdo que o pipeline exporta e o site lê (`index.json` e `news/{slug}.json`).

### Modified Capabilities
(nenhuma: o formato mínimo do setup não virou requisito em `site-publish`)

## Impact

- Pasta nova `/contract`. Mudam `ContentExporter`, `DailyRun` (a notícia fixa ganha os campos novos) e `web/src/app/pages.ts`.
- Dependência nova no pipeline: um validador de JSON Schema (`com.networknt:json-schema-validator`).
- Sem mudança no `ai-service` nem no `openapi.json`: o pipeline converte o texto que recebe em parágrafos.
