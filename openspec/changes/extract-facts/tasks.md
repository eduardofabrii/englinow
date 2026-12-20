## 1. Extração (ai-service)

- [x] 1.1 Adicionar `pydantic-ai-slim[google,groq]` e o prompt `ai-service/src/englinow_ai/prompts/extract_facts.v1.md` (dentro do pacote, para ir junto na imagem) (o do spike 01 mais categoria e tema sensível); verificar com `uv run pytest`
- [x] 1.2 Implementar `POST /v1/facts` com `Agent`, `output_type`, `FallbackModel` a partir de `LLM_MODELS` e da presença das chaves, e a resposta com `model` e `prompt_version`; 422 sem itens e 503 sem chave; verificar com pytest usando `FunctionModel` e `agent.override` (sem rede): caso feliz, 422, 503 e reserva depois de um 429
- [x] 1.3 Validador de saída com `ModelRetry` (fatos vazios, veículo de fora e heurística de português) e 502 depois de 3 tentativas; verificar com pytest cada cenário da spec
- [x] 1.4 `sensitive` = LLM ou regex do spike 04 nos títulos; verificar com pytest o caso "condenado" com o LLM dizendo que não
- [x] 1.5 Atualizar o `openapi.json`; verificar com o teste de contrato
- [x] 1.6 Rodar contra o Gemini de verdade com os itens de 3 notícias de um `spikes/01-rss-cluster-facts/out/*.json`; verificar que os fatos saem em inglês, com veículos reais, e que a categoria do STF sai `politics`

## 2. Corte B (pipeline)

- [x] 2.1 Cliente `RestClient` do `/v1/facts` com records do contrato e timeout de 60 s; verificar com `MockRestServiceServer` o sucesso e o erro
- [x] 2.2 Corte B (só veículos reais da notícia, exceção para curiosidades de 1 veículo); verificar com testes cada cenário da spec
- [x] 2.3 Ligar no `DailyRun` (ranking → facts → corte B → log), descartando só a notícia que falhar e falhando se todas falharem; verificar com teste do `DailyRun` com cliente falso e rodando localmente com a chave do `.env`

## 3. Produção

- [ ] 3.1 **Dono:** criar o secret `GEMINI_API_KEY` no repositório (Settings → Secrets and variables → Actions)
- [ ] 3.2 Passar `GEMINI_API_KEY` e `GROQ_API_KEY` ao container no `daily.yml`; verificar rodando o daily pelo `workflow_dispatch`: verde, com as notícias mantidas, as descartadas e o modelo usado no log
- [ ] 3.3 Sem chave de LLM (503) o `FactStage` pula a etapa para o site publicar; voltar a falhar quando a `ai-generate` depender dos fatos
