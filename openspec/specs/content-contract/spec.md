# content-contract Specification

## Purpose
Definir o formato do conteúdo que o pipeline exporta e o site lê (`content/index.json` e `content/news/{slug}.json`) e garantir que nenhum arquivo fora do formato chegue ao site.

## Requirements

### Requirement: Formato da notícia
Cada `news/{slug}.json` SHALL seguir `contract/news.schema.json`: `schemaVersion`, `slug`, `title`, `summary`, `category` (`world`, `brazil`, `politics`, `curiosities` ou `accidents`), `sensitive`, `publishedAt`, `updatedAt`, pelo menos uma fonte em `sources` e os três níveis `A2`, `B1` e `B2` em `levels`, cada um com `paragraphs` não vazio e `vocabulary`.

#### Scenario: Notícia completa
- **WHEN** o pipeline exporta uma notícia
- **THEN** o arquivo dela passa na validação do `news.schema.json`

#### Scenario: Nível faltando
- **WHEN** uma notícia chega ao export sem o nível `B2`
- **THEN** o export falha e nenhum arquivo dessa execução é gravado

### Requirement: Campos opcionais ausentes
Os campos opcionais (`image` e o `audio` de cada nível) SHALL ficar fora do JSON quando não existirem, nunca com o valor `null`.

#### Scenario: Notícia sem foto
- **WHEN** uma notícia não tem foto aprovada
- **THEN** o arquivo dela não tem a chave `image`

### Requirement: Foto com atribuição
Quando existir, `image` SHALL trazer `url`, `alt`, `author`, `source`, `license`, `licenseUrl`, `pageUrl` e `kind` (`event` ou `illustrative`), como no ADR 0003.

#### Scenario: Foto sem licença
- **WHEN** uma notícia chega ao export com `image` sem `license`
- **THEN** o export falha

### Requirement: Índice para a home
O `index.json` SHALL seguir `contract/index.schema.json`, com `schemaVersion`, `generatedAt` e, para cada notícia, `slug`, `title`, `summary`, `category`, `publishedAt` e a `image` quando existir, da mais nova para a mais velha.

#### Scenario: Ordem do índice
- **WHEN** o pipeline exporta duas notícias publicadas em dias diferentes
- **THEN** a mais nova vem primeiro no `index.json`

#### Scenario: Cada item tem a sua página
- **WHEN** o `index.json` lista um slug
- **THEN** existe o arquivo `news/{slug}.json` correspondente

### Requirement: Conteúdo inválido não chega ao site
Uma violação do schema SHALL fazer o job terminar com erro, sem publicar.

#### Scenario: Export inválido no job diário
- **WHEN** o export encontra um arquivo que não passa no schema
- **THEN** o pipeline sai com código diferente de zero, o job fica vermelho e a branch `site` não muda

### Requirement: Site e contrato conferidos no build
O build do web SHALL falhar se os tipos do site não aceitarem os exemplos de `contract/examples`.

#### Scenario: Campo novo só no contrato
- **WHEN** um campo obrigatório é adicionado ao exemplo da notícia sem estar nos tipos do web
- **THEN** o `ng build` falha
