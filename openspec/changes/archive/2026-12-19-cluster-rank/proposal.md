## Why

A coleta já traz uns 370 itens por dia, mas cada item é a chamada de um veículo, não uma notícia. Para escolher as notícias do dia, o pipeline precisa juntar os itens que falam do mesmo fato (o agrupamento do spike 01) e ordenar as notícias pelo número de veículos, com cotas por categoria para o site não sair só com política. Sem isso, as próximas changes (extract-facts e ai-generate) não têm o que receber.

## What Changes

- `ai-service` ganha `POST /v1/cluster`: recebe os itens (id, título e chamada) e devolve os grupos, usando o modelo `paraphrase-multilingual-MiniLM-L12-v2` com cosseno e o corte `SIM = 0.6` do spike 01. Cada grupo vem com uma categoria (`world`, `brazil`, `politics`, `curiosities` ou `accidents`), escolhida pela similaridade com descrições curtas de cada categoria, sem LLM.
- A imagem Docker do `ai-service` passa a trazer o PyTorch só de CPU e o modelo já baixado. O job usa cache de camadas do Docker para não baixar tudo a cada dia.
- `/pipeline` filtra, antes do agrupamento, colunas de opinião e loterias (padrões de link e de título na configuração), chama o `/v1/cluster` e faz o ranking: número de veículos distintos, depois número de itens e depois o item mais recente. Uma notícia precisa de 2 veículos, menos as curiosidades, que aceitam 1. As cotas por categoria ficam na configuração.
- O `DailyRun` registra no log as notícias escolhidas do dia (categoria, veículos e títulos) e continua publicando a notícia fixa.

## Capabilities

### New Capabilities
- `cluster-rank`: agrupar os itens coletados em notícias, dar uma categoria a cada uma e escolher as notícias do dia por número de veículos, com cotas por categoria.

### Modified Capabilities
(nenhuma)

## Impact

- `ai-service`: dependências novas (`sentence-transformers`, `scikit-learn`, PyTorch de CPU), endpoint novo e `openapi.json` atualizado. A imagem fica bem maior (ordem de 1 a 2 GB).
- `.github/workflows/daily.yml`: o build da imagem passa a usar o cache do GitHub Actions.
- `/pipeline`: cliente do endpoint novo, filtro, ranking e configuração nova no `application.yaml`.
- Nada muda no `/web` nem no contrato do conteúdo.
