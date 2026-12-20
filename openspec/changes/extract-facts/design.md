## Context

O spike 01 testou a extração com `gemini-3.5-flash-lite` em 10 notícias reais e chegou a 3 achados: juntar a mesma afirmação de veículos diferentes num fato só é obrigatório (está no prompt), o corte antigo de 3 fatos confirmados mantinha só 1 de 10 e o corte B manteve 7 de 10, e o modelo às vezes escreve os fatos em português e põe nome de vítima mesmo com o prompt proibindo. O spike 04 mostrou que o LLM sozinho não marca bem o tema sensível. A `cluster-rank` mediu que a categoria por similaridade erra demais para ir ao site. Motivação em proposal.md e requisitos em `specs/extract-facts`.

## Goals / Non-Goals

**Goals:**
- A extração do spike rodando no job, com saída estruturada validada e reserva de modelo.
- O corte B no pipeline, com a contagem feita só sobre os veículos reais da notícia.
- A categoria e o tema sensível de cada notícia vindos daqui.

**Non-Goals:**
- Escrever o texto nos níveis (change `ai-generate`).
- Verificar se a vítima foi nomeada e se o texto é fiel aos fatos (change `ai-validate`, que já estava planejada para isso).
- Pedir ao LLM para marcar o fato principal. O spike mostrou que o fato confirmado foi sempre o da manchete. Isso só muda se um eval mostrar o contrário.
- Repor as notícias descartadas pelo corte com as próximas do ranking. Num dia com 7 de 10, o site publica 7.

## Decisions

### D1. Extração no ai-service, corte B no pipeline
O `POST /v1/facts` recebe `items: [{source, title, summary}]` e devolve `facts: [{text, sources}]`, `category`, `sensitive`, `model` e `prompt_version`. O corte B é regra de negócio sobre a resposta e fica no Java, que conhece os veículos reais de cada notícia. É a mesma divisão da `cluster-rank`.

### D2. PydanticAI com saída estruturada e reserva de modelos
Um `Agent` com `output_type` Pydantic (fatos, categoria entre as 5 do contrato e `sensitive`) e até 2 novas tentativas quando a saída não valida. Os modelos vêm de `LLM_MODELS` (lista separada por vírgula), com o padrão `google:gemini-3.5-flash-lite,google:gemini-3.5-flash`. O `groq:llama-3.3-70b-versatile` entra no fim da lista se existir `GROQ_API_KEY`. O `FallbackModel` do PydanticAI passa para o próximo modelo quando um falha (429, 503). A resposta diz qual modelo respondeu.
- Alternativa: chamar o SDK do Gemini direto. Perderia a validação com nova tentativa e a troca de provedor, que são os motivos da escolha do PydanticAI no projeto.

### D3. Prompt versionado em arquivo
O prompt fica em `ai-service/src/englinow_ai/prompts/extract_facts.v1.md` (dentro do pacote, para ir junto na imagem), com o texto do spike 01 mais as instruções de categoria e de tema sensível. Mudar o prompt é criar o `v2`, e a resposta leva o `prompt_version` para o log (e depois para o estado, na `orchestration`).

### D4. Validações que forçam nova tentativa
Um validador de saída do PydanticAI pede nova tentativa (`ModelRetry`) quando:
- a lista de fatos vem vazia;
- um fato cita um veículo que não está entre os itens;
- um fato parece estar em português (palavras comuns como " que ", " não ", " de " e o final "-ção"), já que o modelo às vezes ignora o "in English".

Na terceira falha, o endpoint responde 502 e o pipeline descarta só aquela notícia (D6).

### D5. Tema sensível: LLM ou regex
`sensitive = saída do LLM OU regex do spike 04 nos títulos` (morte, crime, acidente, prisão, julgamento, em português e em inglês). A regex sozinha já pegou o caso que o LLM deixou passar no spike 04 ("condenado"). Errar para o lado sensível só tira a foto de pessoas e mostra "Atualizado em".

### D6. Falha de uma notícia não derruba o job
Se o `/v1/facts` falhar para uma notícia (502, timeout), o pipeline registra a falha e segue com as outras. O job só fica vermelho se todas as notícias falharem, porque isso indica chave errada ou cota esgotada, e não um problema de uma notícia só.

### D7. Secret no workflow
O passo que sobe o container recebe `-e GEMINI_API_KEY -e GROQ_API_KEY` a partir de `secrets.*`. Sem a chave, o `/v1/facts` responde 503 e o job fica vermelho, seguindo D6. Os testes do ai-service não usam chave: o PydanticAI troca o modelo por um `FunctionModel` falso com `agent.override`.

## Risks / Trade-offs

- [Cota grátis do Gemini] → No máximo 10 notícias por dia, com reserva para o Flash e para o Groq. A cota real continua pendente de medir (`CONTEXTO.md`), e o log registra o modelo usado em cada notícia.
- [Heurística de português pode errar] → Um falso positivo só custa uma nova tentativa. As palavras ficam numa lista curta com teste.
- [Grupos misturados] → O prompt manda ignorar outro evento, e o corte B descarta o que sobrar sem confirmação. O spike mostrou que o modelo às vezes lista mesmo assim, e a `ai-validate` é a segunda barreira.
- [Nome de vítima nos fatos] → Fica no prompt, mas a checagem é da `ai-validate`. Os fatos não vão para o site, só o texto gerado a partir deles.

## Migration Plan

Antes do primeiro daily com esta change, o dono cria o secret `GEMINI_API_KEY`. Rollback: reverter o commit. Sem a chave, o job fica vermelho e a branch `site` não muda.

## Open Questions

Nenhuma.
