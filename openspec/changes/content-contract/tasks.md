## 1. Contrato

- [x] 1.1 Criar `contract/news.schema.json` e `contract/index.schema.json` (draft 2020-12, `additionalProperties: false`) e os exemplos completos em `contract/examples/`; verificar validando os exemplos com um validador de linha de comando
- [x] 1.2 Teste no pipeline que valida os dois exemplos contra os schemas e que um exemplo com `B2` removido e um com `image` sem `license` falham; verificar que o teste quebra ao apagar um campo obrigatório do exemplo

## 2. pipeline (Java)

- [x] 2.1 Adicionar `com.networknt:json-schema-validator` e carregar os schemas de `/contract` (copiados para o classpath pelo Maven); verificar com `./mvnw test` que o validador usa o mesmo Jackson 3 do Spring Boot
- [x] 2.2 Atualizar os records do `ContentExporter` para o contrato (`schemaVersion`, `category`, `summary`, `sensitive`, `image`, `paragraphs`, `audio`, `vocabulary`), com `NON_NULL` e o índice da mais nova para a mais velha; verificar com teste em pasta temporária que a notícia sem foto não tem a chave `image` e que a ordem está certa
- [x] 2.3 Validar cada arquivo antes de gravar e não gravar nada se um falhar; verificar com teste que uma notícia sem `B2` lança erro e deixa a pasta vazia
- [x] 2.4 Preencher a notícia fixa do `DailyRun` com categoria, resumo, parágrafos (texto do ai-service dividido em linhas em branco) e 2 palavras de vocabulário por nível; verificar rodando contra o ai-service local e conferindo os arquivos

## 3. web (Angular)

- [x] 3.1 Criar `web/src/app/content.ts` com os tipos do contrato e conferir os exemplos de `contract/examples` contra eles (`contract.check.ts`); verificar que o `ng build` quebra ao adicionar um campo obrigatório só no exemplo
- [x] 3.2 Trocar os tipos de `pages.ts` pelos do `content.ts`, renderizar `paragraphs`, usar o `summary` no `meta description` e mostrar o áudio só quando existir; verificar com `ng build` que a página pré-renderizada tem os parágrafos no HTML

## 4. Fechamento

- [x] 4.1 Apontar o `/contract` no README; verificar o link
- [ ] 4.2 Rodar o daily pelo `workflow_dispatch`; verificar que fica verde e que o `news/{slug}.json` publicado na branch `site` passa no schema
