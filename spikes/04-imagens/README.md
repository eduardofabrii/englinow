# Spike 04: foto com licença que mostre o assunto da notícia

Pergunta: as notícias do dia conseguem uma foto com licença aberta ou permissão de reuso que mostre o assunto? Decisão em [ADR 0003](../../docs/adr/0003-imagens-das-noticias.md).

```bash
uv run spikes/01-rss-cluster-facts/spike.py          # notícias de hoje
uv run --env-file .env spikes/04-imagens/spike.py    # fotos para as TOP=12 primeiras
```

- **Fontes, em ordem:** Agência Brasil (RSS de 11 seções, casado pelo título, com o crédito da foto conferido), Wikimedia Commons e Flickr (só com `FLICKR_API_KEY`).
- **Com `GEMINI_API_KEY`:** o LLM monta as buscas e um juiz de visão aprova a foto (no máximo 3 candidatas por notícia).
- **Sem chave:** as buscas saem de uma heurística de nomes próprios e nada é julgado.
- **Saída:** JSON e prancha HTML em `out/` (no .gitignore).

## Resultados (2026-12-19, sem chave, 12 notícias do spike 01)

- 9 de 12 notícias tiveram foto candidata. As outras 3 eram temas sensíveis (mortes no Equador, assassinato, acidente) e ficaram com a capa da categoria, como manda o ADR.
- Julgando a olho, sobre a primeira candidata de cada notícia:

  | Notícia | Foto escolhida | Serve? |
  |---|---|---|
  | Veto de Trump sobre os arquivos de Epstein | Votação do Epstein Files Transparency Act no Senado dos EUA (Commons, domínio público) | **sim, do evento** |
  | Autorização de viagem para menores | Saguão de aeroporto (Agência Brasil, foto de arquivo) | sim, ilustrativa |
  | Defesa Civil e chuvas em SP | Evento do Governo de SP (Commons, CC BY) | aceitável, ilustrativa |
  | Contas públicas e Congresso | Prédio da Receita Federal (Agência Brasil) | em parte: entre as candidatas havia fotos do Congresso, que seriam melhores |
  | Show da Shakira em Balneário Camboriú | Cidade italiana de Como: a busca pegou a palavra "Como" | não |
  | Temporais no Paraná | Navio "Paraná" da Marinha, foto antiga | não |
  | TRE, Dino e Dallagnol | Montanhas: a busca "Dino" | não |
  | Boulos se filia ao PT | Sessão qualquer do Senado | não |
  | Militar condenado por apostas sobre Maduro | Protesto sem relação | não |

  Resultado: **4 de 9 servem** (1 do evento e 3 ilustrativas) e **5 de 9 estão erradas**.

## Achados para as specs

- **O juiz de visão é obrigatório.** Sem ele, mais da metade das fotos publicadas estaria errada. Foto sem aprovação nunca vai para o site.
- **As buscas precisam do LLM.** Todos os erros vieram de buscas ruins ("Como", "Dino", "Paraná"). O LLM deve gerar nomes completos ("Guilherme Boulos", "Balneário Camboriú", "National Congress of Brazil").
- **Escolher entre várias candidatas ajuda.** Em "contas públicas", a primeira foto era fraca, mas a terceira era o Congresso. O juiz deve ver até 3 candidatas, não só a primeira.
- **Foto do evento existe na Commons.** Órgãos públicos (Senado dos EUA, Governo de SP, Agência Senado) sobem fotos do dia com licença aberta.
- **As fotos da Agência Brasil que entraram eram de arquivo** (meses antes da notícia). Elas valem como ilustrativas, e o crédito sempre passou no filtro.
- **A Commons bloqueia pedidos (403) sem contato no User-Agent** e responde "too busy" com frequência. É preciso informar um contato (`CONTACT`), tentar de novo com espera e contar os erros. Nesta rodada, 5 buscas falharam mesmo com 4 tentativas.
- **O filtro de licença precisa ser estrito.** A primeira versão do padrão aceitava "CC BY-NC" (não comercial), e o teste com assert pegou o erro.

## Resultados com chave (2026-12-19, buscas `gemini-3.5-flash-lite`, juiz `gemini-3.5-flash`)

- ~10 min para 12 notícias, quase tudo esperando a Commons.
- O juiz aprovou foto em **9 de 12**. As 3 sem foto foram a enchente no Equador e o acidente (sensíveis) e o alerta de chuva em SP (o juiz recusou as candidatas).
- Julgando a olho as 9 aprovadas:

  | Notícia | Foto aprovada | Serve? |
  |---|---|---|
  | Shakira em Balneário Camboriú | Shakira em 2009 (Commons) | sim, ilustrativa |
  | Veto de Trump (Epstein) | Retrato oficial de Trump | sim, ilustrativa |
  | Boulos se filia ao PT | Boulos em 2017 | sim, ilustrativa (o juiz disse "evento") |
  | TRE, Dino e Dallagnol | Prédio do TRE-PR | sim, ilustrativa |
  | Autorização de viagem para menores | Aeroporto (Agência Brasil) | sim, ilustrativa |
  | Temporais em SP | Rua alagada em Atami, Japão, 2017 | fraca (o juiz disse "evento") |
  | Contas públicas e Congresso | Placa da Receita Federal | em parte |
  | Militar condenado por apostas sobre Maduro | Maduro de olhos vendados, sob custódia | **não**: pessoa detida, em notícia de crime |
  | Mangione condenado | Foto de câmera de segurança do suspeito | **não**: notícia de crime, o ADR proíbe |

- Resultado: **7 de 12 com foto que serve** (5 boas e 2 fracas), **2 que não poderiam sair** e 3 com a capa da categoria. Nenhuma foto era do próprio evento.
- Comparado com a rodada sem chave: os erros de assunto ("Como", "Dino", "Paraná") sumiram. Os erros agora são de contexto sensível.

## Achados para as specs (rodada com chave)

- **As buscas pelo LLM resolvem o assunto.** Todas as fotos aprovadas mostram a pessoa, o lugar ou o órgão certo.
- **A regra "sem foto de pessoa em crime, acidente ou morte" tem de ser código, não opinião do juiz.** O juiz marcou `has_people_at_risk: false` para o suspeito e para o detido, e as duas passaram. Em tema sensível, só entra foto sem pessoas, ou a capa.
- **O detector de tema sensível perdeu "condenado por fraude".** Ele precisa incluir condenação, prisão, julgamento e custódia, ou deixar o LLM marcar junto com a regex (o que der verdadeiro vale).
- **O `is_event` do juiz não é confiável:** ele marcou como "evento" fotos de 2017. A data da foto (`taken`) contra a data da notícia decide, e não o juiz.
- **O thumbnail da EBC devolve 150 bytes fora do navegador.** O juiz viu a imagem, mas o `web` precisa conferir se a foto abre via link direto.

## Rodada 3 (2026-12-19, regra de tema sensível em código, as mesmas 12 notícias)

- O que mudou no código:
  - o detector de tema sensível pega condenação, prisão, julgamento, custódia, réu e suspeito, e vale o que der verdadeiro entre a regex e o LLM;
  - em tema sensível, uma foto com qualquer pessoa reconhecível (`shows_people`) é recusada no código;
  - "do evento" só vale se a data da foto e o juiz concordarem.
- Resultado: **7 de 12 com foto, as 7 servem, e nenhuma foto de pessoa em tema sensível.** Ninguém foi recusado por engano: as fotos do Mangione e do Maduro caíram para a capa da categoria.
  - Fotos aprovadas: Shakira, Trump, Boulos, Dallagnol (melhor que o prédio do TRE da rodada anterior), aeroporto, rua alagada em Rio Claro (RJ, 2011, melhor que a do Japão) e a placa da Receita, que continua fraca.
  - Todas são ilustrativas. Nenhuma foto do próprio evento passou, e o rótulo "imagem ilustrativa" vai ser o caso comum.
- **Falso positivo:** a notícia do mutirão de saúde indígena foi marcada como sensível porque o grupo trazia outra notícia, "Mortes superam nascimentos". É o mesmo problema de grupo misturado do spike 01. O erro é para o lado seguro (sai a capa).
- **74 erros de busca ou de LLM nesta rodada** (Commons ocupada e 503/429 do Gemini). A notícia do militar ficou sem nenhuma candidata por isso. O passo `image` precisa de espera maior entre as buscas, e o `pipeline_run` deve guardar esses erros.
- O `gemini-2.5-flash` foi aposentado em 2026-12-01 e agora redireciona para o `gemini-3.5-flash-lite`. É preciso tirá-lo da lista de reserva.

## Pendente

- Testar o Flickr com uma `FLICKR_API_KEY` grátis.
