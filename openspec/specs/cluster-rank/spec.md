# cluster-rank Specification

## Purpose
Transformar os itens coletados no dia em notícias (grupos de itens sobre o mesmo fato), dar uma categoria a cada notícia e escolher as notícias do dia pelo número de veículos, com cotas por categoria.

## Requirements

### Requirement: Filtro de opinião e loteria
O pipeline SHALL descartar, antes do agrupamento, os itens cujo link tem um trecho de coluna ou blog da configuração e os itens cujo título tem uma palavra de loteria da configuração, sem diferenciar maiúsculas.

#### Scenario: Coluna de opinião
- **WHEN** um item tem o link `https://www1.folha.uol.com.br/colunas/fulano/2026/12/texto.shtml`
- **THEN** o item não entra no agrupamento

#### Scenario: Resultado de loteria
- **WHEN** um item tem o título "Resultado da Mega-Sena concurso 2900"
- **THEN** o item não entra no agrupamento

### Requirement: Agrupamento por similaridade
O serviço de IA SHALL agrupar os itens pela similaridade de cosseno dos embeddings de `paraphrase-multilingual-MiniLM-L12-v2`, com o corte de similaridade recebido no pedido (padrão 0.6), e SHALL devolver cada item em exatamente um grupo.

#### Scenario: Mesmo fato em línguas diferentes
- **WHEN** o pedido traz "Explosion in Serbian factory kills 11" e "Explosão em fábrica na Sérvia deixa 11 mortos"
- **THEN** os dois itens saem no mesmo grupo

#### Scenario: Fatos diferentes
- **WHEN** o pedido traz um item sobre a explosão na Sérvia e outro sobre um time de futebol
- **THEN** os dois itens saem em grupos diferentes

#### Scenario: Pedido sem itens
- **WHEN** o pedido traz a lista de itens vazia
- **THEN** o serviço responde 422

### Requirement: Categoria de cada notícia
O serviço de IA SHALL dar a cada grupo uma categoria entre `world`, `brazil`, `politics`, `curiosities` e `accidents`, pela descrição de categoria mais próxima da média dos embeddings do grupo.

#### Scenario: Acidente
- **WHEN** um grupo fala de um ônibus que caiu numa ribanceira e deixou feridos
- **THEN** a categoria do grupo é `accidents`

### Requirement: Mínimo de veículos
O ranking SHALL considerar só notícias com 2 ou mais veículos distintos, exceto as da categoria `curiosities`, que entram com 1.

#### Scenario: Notícia de um veículo só
- **WHEN** um grupo `world` tem 3 itens, todos do G1
- **THEN** a notícia fica fora do ranking

#### Scenario: Curiosidade de um veículo só
- **WHEN** um grupo `curiosities` tem 1 item
- **THEN** a notícia pode entrar no ranking

### Requirement: Ordem do ranking
O ranking SHALL ordenar as notícias por número de veículos distintos, depois por número de itens e depois pela data do item mais recente.

#### Scenario: Empate em veículos
- **WHEN** duas notícias têm 4 veículos e uma delas tem 6 itens e a outra 5
- **THEN** a de 6 itens vem primeiro

### Requirement: Cotas por categoria
O ranking SHALL escolher no máximo `englinow.rank.size` notícias, respeitando o máximo por categoria de `englinow.rank.quota`, e SHALL completar as vagas que sobrarem com as melhores notícias restantes de qualquer categoria.

#### Scenario: Categoria cheia
- **WHEN** a cota de `politics` é 2 e as 4 notícias com mais veículos são de política
- **THEN** só as 2 primeiras de política entram enquanto houver notícias de outras categorias para as vagas

#### Scenario: Categoria vazia
- **WHEN** não há nenhuma notícia de `accidents` no dia
- **THEN** a vaga de `accidents` vai para a melhor notícia que sobrou

### Requirement: Notícias do dia no log
A execução diária SHALL registrar no log as notícias escolhidas, com a posição, a categoria, os veículos e os títulos dos itens.

#### Scenario: Execução no GitHub Actions
- **WHEN** o job diário roda
- **THEN** o log mostra as notícias escolhidas do dia, na ordem do ranking
