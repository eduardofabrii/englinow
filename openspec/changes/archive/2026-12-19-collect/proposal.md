## Why

O pipeline ainda publica uma notícia fixa. O primeiro passo do fluxo real é a coleta: ler os RSS dos veículos e do Google News e entregar uma lista limpa de itens (título, chamada, veículo, link, data) para o agrupamento. O spike 01 provou a coleta em Python no Mac, mas não no GitHub Actions, onde o Google News pode bloquear ou limitar o IP dos runners. Esta change leva a coleta para o pipeline Java e prova que ela funciona no job diário.

## What Changes

- `/pipeline` ganha a coleta: lê os feeds configurados, normaliza o nome do veículo, limpa o texto, descarta itens com mais de 24h e títulos repetidos e guarda só título, chamada (até 300 caracteres), veículo, link e data. Nunca a matéria inteira.
- Os feeds e os nomes equivalentes de veículo (aliases) ficam na configuração (`application.yaml`), com os 9 feeds do spike 01.
- Cada feed tem até 3 tentativas. Um feed com falha é registrado no log e pulado. O job só falha se menos da metade dos feeds responder.
- O `DailyRun` roda a coleta, registra no log quantos itens vieram de cada feed e continua publicando a notícia fixa: o agrupamento e a geração entram nas próximas changes.

## Capabilities

### New Capabilities
- `collect`: coleta diária dos itens de RSS, com limpeza, normalização do veículo, janela de 24h, deduplicação e tolerância a feed com falha.

### Modified Capabilities
(nenhuma)

## Impact

- Dependência nova no pipeline: Rome (`com.rometools:rome`), para ler RSS e Atom.
- `application.properties` vira `application.yaml`, porque a lista de feeds fica ilegível em properties.
- O job diário passa a acessar os 9 feeds a partir do runner do GitHub. Nenhum segredo novo.
- Nada muda no `ai-service`, no `/web` nem no contrato do conteúdo.
