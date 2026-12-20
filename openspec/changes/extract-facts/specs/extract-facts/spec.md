## Purpose

Extrair por LLM os fatos de cada notícia do ranking, com os veículos que afirmam cada um, a categoria e o tema sensível, e decidir pelo corte B quais notícias seguem para a geração do texto.

## ADDED Requirements

### Requirement: Fatos com os veículos de cada um
O serviço de IA SHALL devolver, para os itens de uma notícia, a lista de fatos em inglês, cada fato com os nomes dos veículos que o afirmam, juntando num fato só a mesma afirmação feita por veículos diferentes.

#### Scenario: Mesma afirmação em dois veículos
- **WHEN** a G1 diz "Medina conquista o tetracampeonato mundial" e a BBC World diz "Medina wins fourth world title"
- **THEN** a resposta tem um fato sobre o quarto título com os veículos `G1` e `BBC World`

#### Scenario: Pedido sem itens
- **WHEN** o pedido traz a lista de itens vazia
- **THEN** o serviço responde 422

### Requirement: Saída validada com nova tentativa
O serviço de IA SHALL pedir uma nova resposta ao modelo quando a lista de fatos vier vazia, quando um fato citar um veículo que não está nos itens ou quando um fato parecer escrito em português, e SHALL responder 502 depois de 3 tentativas sem saída válida.

#### Scenario: Fato em português
- **WHEN** o modelo devolve o fato "O governo adiou a reforma tributária"
- **THEN** o serviço pede uma nova resposta ao modelo

#### Scenario: Veículo inventado
- **WHEN** o modelo cita o veículo `Reuters` e nenhum item é da Reuters
- **THEN** o serviço pede uma nova resposta ao modelo

### Requirement: Reserva de modelos
O serviço de IA SHALL tentar os modelos de `LLM_MODELS` em ordem, passando para o próximo quando um falhar, e SHALL informar na resposta o modelo que respondeu e a versão do prompt.

#### Scenario: Primeiro modelo sem cota
- **WHEN** o primeiro modelo responde 429
- **THEN** o serviço usa o segundo modelo e a resposta traz o nome dele

#### Scenario: Sem chave de LLM
- **WHEN** o serviço não tem nenhuma chave de LLM configurada
- **THEN** o `/v1/facts` responde 503

### Requirement: Categoria da notícia
O serviço de IA SHALL devolver uma categoria entre `world`, `brazil`, `politics`, `curiosities` e `accidents`, escolhida pelo LLM.

#### Scenario: Judiciário brasileiro
- **WHEN** os itens falam de uma condenação no STF
- **THEN** a categoria vem do LLM, e não da similaridade usada no ranking

### Requirement: Tema sensível
O serviço de IA SHALL marcar a notícia como sensível quando o LLM disser que ela envolve morte, crime, acidente, prisão ou julgamento, ou quando a regex de tema sensível encontrar um desses termos nos títulos.

#### Scenario: O LLM deixa passar
- **WHEN** o LLM responde que não é sensível e um título diz "Militar dos EUA é condenado"
- **THEN** a notícia é marcada como sensível

### Requirement: Corte B
O pipeline SHALL manter uma notícia só se ela tiver pelo menos 1 fato afirmado por 2 ou mais veículos da própria notícia e pelo menos 3 fatos com algum veículo da própria notícia. Notícias `curiosities` com 1 veículo SHALL ficar fora do corte. Veículos citados pelo LLM que não estão na notícia SHALL ser ignorados na contagem.

#### Scenario: Notícia mantida
- **WHEN** uma notícia de 3 veículos tem 1 fato com 2 veículos e mais 2 fatos de 1 veículo cada
- **THEN** a notícia é mantida

#### Scenario: Nenhum fato confirmado
- **WHEN** uma notícia tem 4 fatos, cada um de um veículo só
- **THEN** a notícia é descartada

#### Scenario: Veículo de fora não confirma
- **WHEN** um fato cita `G1` e `Reuters`, e a notícia só tem itens de `G1` e `Folha`
- **THEN** esse fato conta como de 1 veículo

#### Scenario: Curiosidade de um veículo
- **WHEN** uma notícia `curiosities` tem 1 veículo e 2 fatos
- **THEN** a notícia é mantida

### Requirement: Falha isolada por notícia
O pipeline SHALL descartar só a notícia cuja extração falhar e seguir com as outras, e SHALL falhar a execução quando a extração falhar para todas as notícias.

#### Scenario: Uma notícia falha
- **WHEN** o `/v1/facts` responde 502 para 1 de 10 notícias
- **THEN** o pipeline registra a falha e segue com as outras 9

#### Scenario: Todas falham
- **WHEN** o `/v1/facts` responde 503 para todas as notícias
- **THEN** o pipeline sai com código diferente de zero e a branch `site` não muda

### Requirement: Notícias mantidas no log
A execução diária SHALL registrar no log cada notícia mantida ou descartada, com a categoria do LLM, se é sensível, o número de fatos e de fatos confirmados e o modelo usado.

#### Scenario: Execução no GitHub Actions
- **WHEN** o job diário roda com o secret do LLM
- **THEN** o log mostra as notícias mantidas e descartadas com os fatos de cada uma
