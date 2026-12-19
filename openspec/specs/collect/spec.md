# collect Specification

## Purpose
Coletar, uma vez por dia, os itens de RSS dos veículos configurados e do Google News, e entregar ao agrupamento uma lista limpa, sem repetição e sem o texto das matérias.

## Requirements

### Requirement: Só título, chamada e link
A coleta SHALL guardar de cada item apenas o título, a chamada (até 300 caracteres, sem HTML), o veículo, o link, a data de publicação e o feed de origem.

#### Scenario: Chamada com HTML
- **WHEN** a chamada de um item vem com tags HTML e entidades como `&amp;`
- **THEN** o item guarda o texto sem tags, com as entidades decodificadas e com no máximo 300 caracteres

### Requirement: Veículo do Google News
Para itens do Google News, a coleta SHALL tirar o veículo do elemento `<source>`, remover o sufixo " - Veículo" do título e deixar a chamada vazia.

#### Scenario: Item do Google News
- **WHEN** o Google News traz o título "Explosão na Sérvia - Folha de S.Paulo" com o `<source>` "Folha de S.Paulo"
- **THEN** o item fica com o título "Explosão na Sérvia", o veículo "Folha" (pelo alias) e a chamada vazia

### Requirement: Nome único por veículo
A coleta SHALL trocar o nome do veículo pelo nome canônico da lista de aliases da configuração, sem diferenciar maiúsculas.

#### Scenario: Mesmo veículo com nomes diferentes
- **WHEN** um item vem do feed direto da Folha e outro do Google News com o veículo "Folha de S.Paulo"
- **THEN** os dois itens ficam com o veículo "Folha"

### Requirement: Janela de 24 horas
A coleta SHALL descartar itens publicados há mais de 24 horas e SHALL manter itens sem data.

#### Scenario: Item antigo
- **WHEN** um feed traz um item publicado há 30 horas
- **THEN** o item fica fora da lista

### Requirement: Sem títulos repetidos
A coleta SHALL manter só o primeiro item de cada título, comparado sem diferenciar maiúsculas, na ordem dos feeds da configuração.

#### Scenario: Mesmo título em dois feeds
- **WHEN** dois feeds trazem o mesmo título
- **THEN** a lista tem um item só com esse título, o do feed que vem primeiro na configuração

### Requirement: Feed com falha não para a coleta
A coleta SHALL tentar cada feed até 3 vezes e, se ele continuar falhando, SHALL registrar a falha no log e seguir com os outros feeds.

#### Scenario: Falha passageira
- **WHEN** um feed responde com erro na primeira tentativa e funciona na segunda
- **THEN** os itens dele entram na lista

#### Scenario: XML inválido
- **WHEN** um feed responde com XML inválido nas 3 tentativas
- **THEN** a coleta registra a falha desse feed e devolve os itens dos outros

### Requirement: Falha geral derruba o job
A coleta SHALL falhar quando menos da metade dos feeds configurados responder.

#### Scenario: Maioria dos feeds fora
- **WHEN** 5 de 9 feeds falham nas 3 tentativas
- **THEN** a coleta lança erro, o pipeline sai com código diferente de zero e a branch `site` não muda

### Requirement: Coleta no job diário
A execução diária SHALL rodar a coleta e registrar no log quantos itens vieram de cada feed e o total.

#### Scenario: Execução no GitHub Actions
- **WHEN** o job diário roda
- **THEN** o log mostra a contagem de cada feed e o total de itens coletados
