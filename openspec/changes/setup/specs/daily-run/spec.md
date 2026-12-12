## Purpose

Rodar o pipeline do englinow uma vez por dia sem servidor ligado: chamar o serviço de IA, exportar o conteúdo no contrato do site e deixar visível quando alguma etapa falha.

## ADDED Requirements

### Requirement: Execução agendada e manual
O job diário SHALL rodar automaticamente uma vez por dia e SHALL poder ser disparado manualmente, sem nenhum servidor ligado fora da execução.

#### Scenario: Disparo pelo agendamento
- **WHEN** chega o horário agendado do dia
- **THEN** o job roda pipeline, build e publicação na ordem, sem intervenção

#### Scenario: Disparo manual
- **WHEN** o dono do repositório dispara o job manualmente
- **THEN** o job roda exatamente as mesmas etapas da execução agendada

### Requirement: Serviço de IA saudável antes do pipeline
O serviço de IA SHALL responder a uma verificação de saúde antes de o pipeline começar, e o job MUST falhar se ele não ficar saudável dentro de um tempo limite.

#### Scenario: Serviço sobe normalmente
- **WHEN** o serviço de IA responde à verificação de saúde
- **THEN** o pipeline começa

#### Scenario: Serviço não sobe
- **WHEN** o serviço de IA não responde dentro do tempo limite
- **THEN** o job falha antes do pipeline e nada é publicado

### Requirement: Reescrita nos três níveis via serviço de IA
O pipeline SHALL obter os textos A2, B1 e B2 de cada notícia chamando o serviço de IA por HTTP, seguindo o contrato OpenAPI publicado pelo serviço.

#### Scenario: Resposta com os três níveis
- **WHEN** o pipeline envia uma notícia para reescrita
- **THEN** o serviço devolve um texto não vazio para cada nível A2, B1 e B2

#### Scenario: Entrada inválida
- **WHEN** o pipeline envia uma notícia sem título ou sem fatos
- **THEN** o serviço responde com erro de validação (HTTP 422) e não devolve textos

### Requirement: Export no contrato de conteúdo
O pipeline SHALL gravar `content/index.json` com a lista de notícias e um `content/news/{slug}.json` por notícia, contendo título, data de publicação, data de atualização, fontes e o texto de cada nível.

#### Scenario: Export de uma execução bem-sucedida
- **WHEN** o pipeline termina sem erro
- **THEN** o `index.json` lista cada notícia exportada pelo slug, e existe um `news/{slug}.json` para cada slug listado

### Requirement: Falha visível
O pipeline MUST terminar com status de erro quando uma chamada ao serviço de IA falhar, e o job MUST parar sem publicar.

#### Scenario: Serviço de IA devolve erro
- **WHEN** a chamada de reescrita falha
- **THEN** o pipeline sai com código diferente de zero, o job fica vermelho no GitHub e o site publicado continua o da última execução boa
