## Context

O spike 01 (`spikes/01-rss-cluster-facts`) coletou 372 itens de 9 feeds em 24h e mostrou o que a coleta precisa tratar: o mesmo veículo com nomes diferentes no Google News e no feed direto, o resumo do Google News que só repete títulos relacionados, HTML nas chamadas e um feed que falhou uma vez com XML inválido. Motivação em proposal.md e requisitos em `specs/collect`.

Pela arquitetura (`CONTEXTO.md`), a coleta é do `/pipeline` em Java. O agrupamento, que usa embeddings, é do `ai-service` e fica para a change `cluster/rank`.

## Goals / Non-Goals

**Goals:**
- Uma lista de itens limpa e sem repetição, igual à do spike, produzida pelo pipeline no job diário.
- Provar que os feeds respondem a partir do runner do GitHub Actions.

**Non-Goals:**
- Agrupamento, ranking, cotas por categoria e o filtro de colunas de opinião e loteria (change `cluster/rank`).
- Guardar os itens entre execuções. O estado em JSON (ADR 0002) entra na change `orchestration`. Aqui os itens vivem só na memória da execução.
- Decidir se o Google News pode ser usado (os termos de uso continuam pendentes). Como os feeds ficam na configuração, tirá-lo é mudar uma linha.

## Decisions

### D1. Rome para ler os feeds
`com.rometools:rome` lê RSS 0.9x, RSS 2.0 e Atom e entende as várias formas de data dos feeds. O download continua com o `RestClient` que o pipeline já usa, com timeout de 15 s e um User-Agent com o link do repositório (o mesmo contato usado com a Wikimedia no spike 04). O Rome recebe só o corpo da resposta.
- Alternativa: ler o XML com a API do JDK. São poucas linhas para o RSS 2.0, mas as datas (RFC 822 com variações) e o RSS 0.91 da Folha dariam mais código e mais casos para testar.

### D2. Feeds e aliases na configuração
`application.yaml` traz `englinow.feeds` (nome, URL e se é Google News) e `englinow.sources` (nome canônico de cada veículo e a lista dos outros nomes dele, comparados em minúsculas; uma lista em vez de um mapa porque as chaves teriam pontos e espaços), lidos com `@ConfigurationProperties`. Os valores iniciais são os do spike 01.
- Alternativa: deixar a lista no código. Mudar um feed exigiria mexer em Java e nos testes.

### D3. Regras de limpeza, iguais às do spike
- Remover tags HTML, decodificar entidades e juntar espaços. A chamada fica com até 300 caracteres.
- Google News: o veículo vem do elemento `<source>`, o sufixo " - Veículo" sai do título e a chamada fica vazia.
- O nome do veículo passa pelos aliases.
- Itens com data de mais de 24h saem. Itens sem data ficam, como no spike.
- Título repetido (sem diferenciar maiúsculas) entra só uma vez: fica o primeiro, na ordem dos feeds da configuração.
- O item guarda só `title`, `summary`, `source`, `link`, `publishedAt` e `feed`. Nunca o corpo da matéria.

### D4. Retry por feed e limite de falhas
Cada feed tem até 3 tentativas, com espera de 2 s e depois 4 s, em erro de rede, HTTP diferente de 2xx ou XML inválido. Depois disso, o feed é registrado no log e pulado. Se menos da metade dos feeds responder, a coleta lança erro e o job fica vermelho, porque um dia com metade das fontes daria um ranking enganoso.
- Alternativa: falhar com qualquer feed quebrado. O spike mostrou que um feed falha de vez em quando e volta, então isso deixaria o job vermelho sem motivo.

### D5. Coleta no `DailyRun`, antes da notícia fixa
O `DailyRun` chama a coleta, registra no log a contagem por feed e o total e segue com a notícia fixa. A coleta já roda todo dia em produção antes de existir o agrupamento.

## Risks / Trade-offs

- [O Google News pode bloquear ou limitar os IPs do GitHub Actions] → A tarefa 3.1 mede isso no job. Se acontecer, a regra da metade dos feeds evita um dia vermelho por causa só dele, e a decisão sobre o Google News vira um ADR.
- [Os termos de uso do RSS do Google News ainda não foram conferidos] → A coleta guarda só título e link, nunca a matéria, e o feed sai da configuração se os termos não permitirem.
- [Um feed muda de formato] → O Rome e o retry absorvem o comum. O resto aparece no log como feed com falha.

## Migration Plan

Não há estado para migrar. Rollback: reverter o commit.

## Open Questions

Nenhuma.
