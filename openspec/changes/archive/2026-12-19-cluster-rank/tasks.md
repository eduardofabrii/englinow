## 1. Imagem do ai-service

- [x] 1.1 Adicionar `sentence-transformers` e `scikit-learn`, com o `torch` vindo do índice de CPU do PyTorch (`tool.uv.sources`); verificar com `uv lock` que não entra nenhum pacote `nvidia-*`
- [x] 1.2 Baixar o modelo numa camada própria do Dockerfile; verificar com `docker build` (ou no Actions) que a imagem sobe e responde ao `/health` sem acesso à internet para o modelo
- [x] 1.3 Trocar o build da imagem no `daily.yml` por `docker/build-push-action` com `cache-from/cache-to: type=gha` e `load: true`; verificar que a segunda execução reaproveita as camadas e leva menos tempo no passo de build

## 2. Agrupamento (ai-service)

- [x] 2.1 Implementar `POST /v1/cluster` (`items: [{id, title, summary}]`, `sim` com padrão 0.6; resposta `groups: [{ids, category}]`; 422 sem itens), com o modelo carregado uma vez na subida; verificar com pytest os cenários da spec (mesmo fato em PT e EN, fatos diferentes, 422, todo item em exatamente um grupo)
- [x] 2.2 Descrições das categorias num arquivo versionado e a categoria pela média dos embeddings do grupo; verificar com pytest o cenário do acidente e um de cada outra categoria
- [x] 2.3 Atualizar o `openapi.json`; verificar com o teste de contrato que já existe
- [x] 2.4 Medir a categoria e o top 10 num dia real, com os itens de um `spikes/01-rss-cluster-facts/out/*.json`; verificar e registrar no README do spike 01 quantas das 10 primeiras têm a categoria certa (abaixo de 7, anotar que a categoria passa para o LLM na `extract-facts`). Feito também com o dia real da tarefa 3.4: 8/10 e 6/10, então a categoria publicada vai para o LLM

## 3. Ranking (pipeline)

- [x] 3.1 Filtro de opinião e loteria com os padrões em `englinow.filter` no `application.yaml`; verificar com teste os dois cenários da spec e que um item normal passa
- [x] 3.2 Cliente `RestClient` do `/v1/cluster` com records do contrato; verificar com `MockRestServiceServer` o sucesso e o erro
- [x] 3.3 Ranking com o mínimo de veículos, a ordem e as cotas de `englinow.rank`; verificar com testes cada cenário da spec
- [x] 3.4 Ligar no `DailyRun` (coleta → filtro → cluster → ranking → log) antes da notícia fixa; verificar rodando localmente contra o ai-service com os feeds reais e conferindo o log

## 4. Produção

- [x] 4.1 Rodar o daily pelo `workflow_dispatch`; verificar que fica verde, que o log mostra as notícias do dia e anotar o tempo do build da imagem e do agrupamento. Medido: build de 4m38s sem cache e 56 s com cache, `/health` em 8 s com o modelo offline, pipeline (coleta + agrupamento) em ~30 s
