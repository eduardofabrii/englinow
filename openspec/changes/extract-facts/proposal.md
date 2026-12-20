## Why

O ranking já escolhe as notícias do dia, mas cada uma ainda é só um monte de manchetes. Antes de escrever o texto em três níveis, a IA precisa saber o que cada notícia afirma e quem afirma: a lista de fatos com os veículos de cada um. Isso permite o corte B (decidido no spike 01) e dá à `ai-generate` só o que foi confirmado. É também a primeira chamada de LLM do job, e a medição da `cluster-rank` mostrou que a categoria publicada precisa vir dela (só 6 de 10 categorias certas por similaridade).

## What Changes

- `ai-service` ganha `POST /v1/facts`: recebe os itens de uma notícia (veículo, título, chamada) e devolve os fatos em inglês, cada um com os veículos que o afirmam, a categoria e se o tema é sensível. Usa PydanticAI com saída estruturada, o prompt do spike 01 versionado em arquivo e uma lista de modelos de reserva (o Gemini Flash-Lite primeiro).
- O tema é sensível se o LLM disser que é **ou** se a regex do spike 04 achar palavras de morte, crime ou acidente nos títulos (ADR 0003: no spike, o LLM sozinho deixou passar "condenado").
- `/pipeline` chama o `/v1/facts` para cada notícia do ranking e aplica o corte B: a notícia fica se tiver pelo menos 1 fato afirmado por 2 ou mais veículos da própria notícia e pelo menos 3 fatos com algum veículo da própria notícia. Curiosidades com 1 veículo ficam fora do corte. Veículos que o LLM citar e que não estão na notícia não contam.
- O `DailyRun` registra no log as notícias mantidas e descartadas, com os fatos, a categoria do LLM e o modelo usado. O site continua com a notícia fixa até a `ai-generate`.
- O job passa a precisar do secret `GEMINI_API_KEY` no repositório do GitHub, entregue ao container do ai-service.

## Capabilities

### New Capabilities
- `extract-facts`: extração dos fatos de cada notícia por LLM, categoria e tema sensível, e o corte B que decide quais notícias seguem para a geração do texto.

### Modified Capabilities
(nenhuma: a categoria por similaridade da `cluster-rank` continua servindo às cotas do ranking)

## Impact

- `ai-service`: dependência nova `pydantic-ai-slim[google,groq]`, endpoint novo, `openapi.json` atualizado e a pasta `ai-service/prompts/`.
- `/pipeline`: cliente do endpoint novo, o corte B e o log das notícias mantidas.
- `.github/workflows/daily.yml`: passa os secrets do LLM ao container. **Passo do dono:** criar o secret `GEMINI_API_KEY` em Settings → Secrets and variables → Actions.
- Cota grátis do LLM: até 10 pedidos por dia (um por notícia do ranking), mais as novas tentativas.
