# Spike 01: agrupar 1 dia de RSS + extrair fatos

Pergunta: título + chamada de RSS, agrupados com `paraphrase-multilingual-MiniLM-L12-v2` + cosseno, dão notícias com 2+ veículos e fatos confirmados suficientes para o corte (≥ 3 fatos com 2+ fontes)?

```bash
cp .env.example .env   # preencha GEMINI_API_KEY ou GROQ_API_KEY
uv run --env-file .env spikes/01-rss-cluster-facts/spike.py
SIM=0.65 TOP=8 uv run --env-file .env spikes/01-rss-cluster-facts/spike.py
```

Sem chave, roda até o ranking. O relatório JSON fica em `out/` (no .gitignore).

## Resultados (2026-12-12, 9 feeds, últimas 24h)

- 372 itens, 295 grupos, 34 com 2+ veículos. A coleta inteira + embeddings leva ~1 min no Mac (a primeira vez baixa o modelo).
- **Agrupamento entre línguas funciona:** BBC World e Guardian (EN) caíram no mesmo grupo que G1, Folha e CNN Brasil (PT) para a explosão na Sérvia, o shutdown nos EUA e Puigdemont.
- **SIM=0.6** é o melhor corte por enquanto. Com 0.65 o pacote fiscal se divide e perde fontes. Com 0.7 sobram 21 grupos multi-fonte. A 0.6 alguns grupos ainda misturam temas próximos (alertas de tempo em estados diferentes, notícias soltas de agro), mas não no topo do ranking.
- Top 5 de hoje, todos bons candidatos: Sérvia (6 veículos), ajuste fiscal (4), shutdown nos EUA (4), caso Jeff Machado (3), Puigdemont (3).

## Achados para as specs

- **Normalizar o nome do veículo:** o Google News diz "Folha de S.Paulo" e o feed direto diz "Folha". Sem os aliases, o mesmo veículo contava duas vezes e inflava o ranking.
- **Colunas de opinião** ("Nome: título") e loterias entram como notícia. Filtrar por padrão de título/categoria na change `cluster/rank`.
- O Python do python.org no Mac não acha os certificados: `truststore` resolve (usa o Keychain, e no Actions usa o sistema).
- Um feed do Google News falhou uma vez com XML inválido e voltou na execução seguinte: a coleta precisa de retry e não pode falhar inteira por um feed.
- Resumo do Google News só repete títulos relacionados: usar só o título.

## Extração de fatos (2026-12-19, `gemini-3.5-flash-lite`, 5 primeiros grupos)

- Duas rodadas, ~1 min cada. Na 1ª, **0 de 5** passaram no corte (3+ fatos com 2+ veículos). Na 2ª, com o prompt pedindo para juntar a mesma afirmação de veículos diferentes num fato só, **1 de 5** passou (militar dos EUA e as apostas sobre Maduro).
- **Juntar afirmações iguais é obrigatório.** Sem isso, "Mangione condenado a 35 anos" saiu em 2 fatos com fontes divididas. Com o prompt novo, saiu 1 fato com os 4 veículos.
- **O corte de 3 fatos confirmados é rígido demais para RSS.** Cada veículo dá só título e uma frase, então quase nunca 3 afirmações diferentes aparecem em 2 veículos. Exemplo: Mangione tem 4 veículos e 1 fato confirmado por todos, mas foi descartado.
- **Grupos ainda misturam eventos.** "Acidentes" juntou 5 acidentes de estados diferentes, e "enchentes no Equador" puxou Peru e Paraguai. O prompt manda ignorar outro evento, mas o modelo listou mesmo assim.
- **O modelo nem sempre segue o idioma:** no grupo do militar, os fatos saíram em português mesmo com o prompt pedindo inglês.
- **"Sem nome de vítima" não foi respeitado:** o nome da vítima (Brian Thompson) apareceu nos fatos. Precisa de checagem no validate, não só no prompt.

## Corte novo (decidido em 2026-12-19): corte B

- Rodada com `TOP=10` e três cortes simulados sobre os mesmos fatos:
  - **atual** (3+ fatos confirmados): manteve **1 de 10**;
  - **B** (o fato principal com 2+ veículos e 3+ fatos com fonte): manteve **7 de 10**;
  - **C** (2+ fatos confirmados): manteve **5 de 10**. Perdeu Mangione e o militar, que são notícias sólidas.
- Nas 7 que o B manteve, o fato confirmado sempre foi o da manchete. Os fatos com 1 fonte entram no texto atribuídos ("according to BBC…").
- Foram descartadas um grupo misturado (Congresso com limite de Pix), um perfil sem fato do dia (Medina contra Ewing) e um falso negativo (Trump e Taiwan: a mesma afirmação não foi juntada).
- O corte está em `keep()`, com asserts. "Principal" quer dizer por enquanto qualquer fato confirmado. Se um eval mostrar que não basta, o LLM passa a marcar o fato principal.
- Curiosidades com 1 fonte (aceitas no ranking) ficam fora deste corte.

## Categoria por similaridade (2026-12-19, change cluster-rank)

- Os itens dos 30 primeiros grupos de `out/2026-12-19_1249.json` foram agrupados de novo pelo `/v1/cluster` do ai-service, com a categoria dada pela descrição mais próxima (`ai-service/src/englinow_ai/categories.json`).
- **8 de 10 categorias certas no top 10** desse dia.
- **Mas, no dia real da primeira execução do pipeline (2026-12-19 à noite, 376 itens), só 6 de 10 saíram certas**, abaixo do mínimo de 7: STF e Moraes saíram como `world` (o certo é `politics`), deportação de somalis nos EUA como `brazil` e a venda de uma unidade da Raízen como `politics`. Notícias de Judiciário e de economia confundem as descrições.
- **Decisão (regra da change cluster-rank):** a categoria por similaridade fica só para as cotas do ranking, que toleram erro. A categoria publicada passa a vir do LLM na change `extract-facts`, que já lê cada notícia.
- Os 2 erros são lacunas da lista de categorias, não do método. Futebol (Mourinho e Endrick) caiu em `brazil`, porque não existe esporte. Um julgamento nos EUA (Mangione) caiu em `accidents`, porque não existe crime. Se isso se repetir, vale decidir se esporte e crime viram categorias.
- Os grupos misturados continuam (turismo com bilheteria do Brasileirão, e acidentes em estados diferentes). Isso é um não-objetivo da cluster-rank.

## Primeira execução no pipeline (2026-12-19 à noite, change extract-facts)

- O `/v1/facts` (prompt `extract_facts.v1`, `gemini-3.5-flash-lite`) rodou sobre o top 10 do ranking real. O corte B manteve **7 de 10**, a mesma taxa do spike.
- A categoria do LLM acertou as 3 que a similaridade errou (somalis → `world`, STF → `politics`, Raízen → `brazil`).
- O grupo misturado do Natal foi descartado (0 confirmados), como deveria.
- Houve um falso negativo: Medina (5 veículos) foi descartado porque o modelo não juntou "quarto título mundial" de veículos diferentes num fato só. É o mesmo tipo do caso Trump e Taiwan. Se repetir, vale um `extract_facts.v2` com um exemplo de junção.
- Os grupos misturados continuam: Equador trouxe fatos do Peru e do Paraguai. Isso fica com a `ai-validate`.

## Pendente

- Testar o filtro de grupo misturado (ou um corte de SIM mais alto só para acidentes e tempo).
