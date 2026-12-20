## Context

O spike 01 agrupou 372 itens em 295 grupos, 34 com 2 veículos ou mais, e o top 5 saiu coerente, com português e inglês no mesmo grupo. O corte `SIM = 0.6` foi o melhor (0.65 divide notícias, 0.7 sobra pouco). O spike também mostrou três problemas: colunas de opinião e loterias entram como notícia, grupos de acidentes e de tempo misturam eventos de lugares diferentes, e o ranking ainda não tinha cotas por categoria. A coleta já está no pipeline (spec `collect`). Motivação em proposal.md e requisitos em `specs/cluster-rank`.

## Goals / Non-Goals

**Goals:**
- O mesmo agrupamento do spike, rodando no `ai-service` dentro do job diário.
- Uma lista ordenada das notícias do dia, com categoria, pronta para a extração de fatos.

**Non-Goals:**
- A extração de fatos e o corte B (change `extract-facts`, que vem antes da `ai-generate`).
- Separar grupos que misturam eventos (acidentes e tempo em estados diferentes). O corte B e o juiz da `ai-validate` já pegam a maioria. Um corte de SIM mais alto só para essas categorias fica para depois de medir.
- Guardar os grupos entre execuções (change `orchestration`).
- Usar LLM nesta etapa.

## Decisions

### D1. Agrupamento no ai-service, ranking no pipeline
O embedding é IA e fica em Python (`POST /v1/cluster`). O ranking é regra de negócio sobre os grupos (contar veículos e aplicar cotas) e fica no Java, que é o dono do fluxo. O endpoint recebe `items: [{id, title, summary}]` e devolve `groups: [{ids, category}]`, sem repetir o texto. O `id` é a posição do item na lista.
- Alternativa: ranking também no Python. Seria uma chamada só, mas a regra das cotas mudaria em outro módulo que não é o dono do estado.

### D2. Mesmo modelo e mesmo corte do spike
`paraphrase-multilingual-MiniLM-L12-v2`, texto `título. chamada[:200]`, embeddings normalizados e `AgglomerativeClustering` com `metric="cosine"`, `linkage="average"` e `distance_threshold = 1 - SIM`. O `SIM` vem no corpo do pedido, com padrão 0.6, para o pipeline poder mudar sem redeploy.

### D3. Categoria por similaridade, sem LLM
Cada categoria tem 2 ou 3 frases de descrição, em português e em inglês, num arquivo versionado do `ai-service`. A categoria do grupo é a da descrição mais próxima da média dos embeddings do grupo. Custa zero cota de LLM e é determinística, o que facilita testar.
- Alternativa: o LLM dá a categoria. Seria mais preciso, mas gasta cota grátis só para ordenar e traria a chave do LLM para o job antes da hora. A `extract-facts` já vai chamar o LLM por notícia e pode corrigir a categoria depois, se a medição da tarefa 2.4 mostrar que precisa.

### D4. Filtro de opinião e loteria no pipeline, antes do agrupamento
Padrões na configuração: trechos de link (`/colunas/`, `/blogs/`, `/opiniao/`, `/blog/`) e palavras no título (Mega-Sena, Lotofácil, Quina, Lotomania, Timemania, Dupla Sena, loteria), sem diferenciar maiúsculas. O item filtrado nem chega ao embedding.
- Alternativa: filtrar pelo formato "Nome: título" do título. O spike mostrou o padrão, mas ele também pega manchetes normais ("Ucrânia: ataque deixa...").

### D5. Ranking e cotas
- Uma notícia precisa de 2 ou mais veículos distintos. A categoria `curiosities` aceita 1.
- A ordem é: mais veículos, depois mais itens e depois o item mais recente.
- `englinow.rank.size` (padrão 10) é quantas notícias saem. `englinow.rank.quota` define o máximo por categoria (padrão: world 3, brazil 3, politics 2, accidents 1, curiosities 1). Se uma categoria não preencher a cota, a vaga vai para a melhor notícia que sobrou de qualquer categoria, até completar o tamanho.

### D6. PyTorch de CPU e modelo dentro da imagem
O `pyproject.toml` aponta o `torch` para o índice de CPU do PyTorch, pelo `tool.uv.sources`, para a imagem não trazer CUDA. O Dockerfile baixa o modelo numa camada própria. O workflow passa a construir com `docker/build-push-action` e `cache-from/cache-to: type=gha`, então nos dias seguintes só a camada do código muda. O Kokoro (change `ai-tts`) também vai precisar do PyTorch, então essa camada serve às duas.
- Alternativa: ONNX (fastembed) sem PyTorch. A imagem fica menor, mas o Kokoro traz o PyTorch de qualquer jeito.

## Risks / Trade-offs

- [Categoria por similaridade pode errar bastante] → Medido: 8 de 10 num dia do spike 01, mas 6 de 10 no dia da primeira execução real (Judiciário e economia confundem). Pela regra desta change, a categoria publicada passa a vir do LLM na `extract-facts`; a daqui serve só para as cotas do ranking.
- [O build da imagem fica lento sem cache] → O cache do GitHub Actions guarda as camadas por até 7 dias sem uso. O primeiro build e os que vierem depois de mudar as dependências levam alguns minutos, ainda dentro do limite de 30 min do job.
- [Grupos misturados no topo] → É um não-objetivo aqui, e o log do `DailyRun` mostra os títulos de cada grupo, então dá para acompanhar.

## Migration Plan

Não há estado para migrar. Rollback: reverter o commit (o cache da imagem antiga continua válido).

## Open Questions

Nenhuma.
