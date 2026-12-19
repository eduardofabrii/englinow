## Context

Hoje o `ContentExporter` grava records Java sem schema, e o `/web` tem tipos TypeScript escritos à parte (`pages.ts`), que já divergem: o web espera `audio` e o pipeline não manda. Motivação em proposal.md e requisitos em `specs/content-contract`. A foto segue o ADR 0003. As telas que vão ler este formato estão na página "Protótipo v2 · Marca" do Figma (card com a cor e o ícone da categoria, foto, resumo, nível ativo, áudio e vocabulário).

## Goals / Non-Goals

**Goals:**
- Um formato só, escrito uma vez (JSON Schema), que o pipeline obedece em tempo de execução e o web obedece em tempo de build.
- Cobrir tudo que as telas da v2 mostram, para o web-mvp não precisar mudar o contrato.

**Non-Goals:**
- Gerar o conteúdo de verdade (ai-generate, ai-tts, image): aqui a notícia fixa do setup só ganha valores de exemplo.
- Retenção de 90 dias e quantas notícias o índice lista (change `export`).
- Estado interno do pipeline (story, news_level, model, prompt_version): isso não vai para o site.
- O visual das telas (change `web-mvp`).

## Decisions

### D1. JSON Schema versionado em `/contract`
Os arquivos `contract/index.schema.json` e `contract/news.schema.json` (draft 2020-12) ficam na raiz, porque não pertencem a nenhum módulo. Junto deles vão `contract/examples/index.json` e `contract/examples/news.json`, com todos os campos opcionais preenchidos.
- Alternativa: o record Java como fonte e o resto copiado à mão. É o que existe hoje, e já divergiu.
- Alternativa: gerar os tipos TypeScript a partir do schema (json-schema-to-typescript). É mais uma dependência e mais um passo de build para 2 arquivos. Reavaliar se o contrato crescer.

### D2. O pipeline valida antes de gravar
O `ContentExporter` valida cada JSON contra o schema com `com.networknt:json-schema-validator` e lança erro na primeira violação. O `DailyRun` já transforma erro em código de saída diferente de zero, então o job fica vermelho e a branch `site` não muda (como provado na tarefa 4.3 do setup).
- Alternativa: validar só nos testes. É mais barato, mas o conteúdo virá de LLM nas próximas changes, e é na execução que ele pode sair errado.

### D3. O web confere o exemplo no build
Os tipos ficam em `web/src/app/content.ts`. Um arquivo do web importa `contract/examples/news.json` e `index.json` com `resolveJsonModule` e compara o tipo deles com os de `content.ts` por igualdade de tipos, em `contract.check.ts` (um `satisfies` não pegaria campo a mais no JSON). Se o exemplo e os tipos divergirem, o `ng build` quebra. O schema e o exemplo já são conferidos entre si por um teste do pipeline.

### D4. Campos
- **Nomes em camelCase**, como o resto do JSON (`publishedAt`). Os campos da foto do ADR 0003 ficam `licenseUrl` e `pageUrl` (o ADR escreveu em snake_case; o significado é o mesmo).
- **`schemaVersion: 1`** no índice e em cada notícia. Mudança que quebra o web sobe a versão.
- **Ausente, nunca `null`**: campos opcionais (`image`, `audio`) não aparecem no JSON quando não existem. Jackson com `NON_NULL` nos records do exporter.
- **`category`**: `world`, `brazil`, `politics`, `curiosities` ou `accidents`. O nome em português e a cor ficam no web.
- **`title` e `summary` em inglês, um só para os três níveis**, escritos no nível A2 para funcionar no card e no `meta description` para qualquer leitor.
- **`paragraphs`** em vez de `text`: o web renderiza com `@for`, sem quebrar texto nem usar `innerHTML`. O pipeline divide o texto do ai-service em linhas em branco.
- **`vocabulary`** por nível: `{ term, definition, translation }`, com a definição em inglês simples e a tradução em português.
- **`audio`** por nível: caminho relativo ao site (`/audio/{slug}/{level}.mp3`).
- **`sensitive`**: o web mostra "Atualizado em" e o pipeline aplica a regra de foto sem pessoas (ADR 0003).
- **`image`** igual ao ADR 0003, também no item do índice, porque o card da home mostra a foto.

## Risks / Trade-offs

- [Versão do Jackson do validador] → A versão 3.x da networknt já usa Jackson 3, o mesmo do Spring Boot 4 (conferido na tarefa 2.1).
- [Validar em execução deixa o export mais lento] → São poucos arquivos pequenos por dia.
- [O schema e os tipos TypeScript são escritos à mão em dois lugares] → O exemplo completo é conferido contra os dois (D1 e D3), o que pega a divergência mais comum: campo novo num lado só.

## Migration Plan

O site publicado hoje tem 1 notícia fixa no formato do setup. O pipeline e o web mudam no mesmo commit, e a próxima execução do daily publica tudo no formato novo. Rollback: reverter o commit e rodar o daily.

## Open Questions

Nenhuma. Decidido com o dono em 2026-12-19: o vocabulário traz a definição em inglês e a tradução em português, e cada notícia tem um título só, no nível A2.
