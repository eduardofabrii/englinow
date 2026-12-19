## 1. Configuração

- [x] 1.1 Trocar `application.properties` por `application.yaml` com `englinow.feeds` (nome, URL, `googleNews`) e `englinow.sources` (nome + aliases), com os 9 feeds e os aliases do spike 01, lidos por `@ConfigurationProperties`; verificar com teste que os 9 feeds e os aliases carregam
- [x] 1.2 Adicionar `com.rometools:rome`; verificar com `./mvnw test`

## 2. Coleta

- [x] 2.1 Implementar o `RssCollector` (download com `RestClient`, timeout de 15 s e User-Agent com o link do repo; leitura com Rome; limpeza, Google News, aliases, janela de 24h e deduplicação) devolvendo `SourceItem(title, summary, source, link, publishedAt, feed)`; verificar com testes contra um servidor HTTP local servindo XML de exemplo de `src/test/resources` (um feed direto com HTML e um do Google News), cobrindo cada cenário da spec
- [x] 2.2 Implementar 3 tentativas por feed (espera de 2 s e 4 s, configurável para os testes) e o erro quando menos da metade dos feeds responde; verificar com testes: falha seguida de sucesso, XML inválido nas 3 tentativas, e 5 de 9 feeds fora
- [x] 2.3 Chamar a coleta no `DailyRun` antes da notícia fixa e registrar no log a contagem por feed e o total; verificar rodando localmente com os feeds reais e conferindo o log

## 3. Produção

- [ ] 3.1 Rodar o daily pelo `workflow_dispatch`; verificar que fica verde e que o log mostra itens de todos os feeds, incluindo os 2 do Google News (se algum vier zerado ou bloqueado, registrar no README do spike 01 e abrir a decisão)
