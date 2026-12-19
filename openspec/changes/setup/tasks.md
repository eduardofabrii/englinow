## 1. ai-service (Python)

- [x] 1.1 Criar `/ai-service` com `uv init` (Python 3.12), FastAPI, uvicorn e pytest; verificar que `uv run pytest` roda (mesmo sem testes)
- [x] 1.2 Implementar `GET /health` e `POST /v1/rewrite` (entrada: título + fatos; saída: textos A2/B1/B2 de exemplo, 422 sem título ou fatos); verificar com testes pytest para o caso feliz e para o 422
- [x] 1.3 Versionar `ai-service/openapi.json` e um teste que falha se ele divergir do gerado pelo app; verificar que o teste quebra ao mudar um campo
- [x] 1.4 Criar o Dockerfile; verificar com `docker build` + `docker run` + `curl localhost:8000/health` respondendo 200

## 2. pipeline (Java)

- [x] 2.1 Gerar `/pipeline` (Spring Boot 4.x, Java 21, Maven wrapper, sem web); verificar que `./mvnw test` passa e que a aplicação encerra sozinha
- [x] 2.2 Implementar o cliente `RestClient` do `/v1/rewrite` com records do contrato; verificar com teste usando um servidor HTTP falso (`MockRestServiceServer`), cobrindo sucesso e erro
- [x] 2.3 Implementar o export de `index.json` e `news/{slug}.json` em `englinow.content-dir`; verificar com teste em pasta temporária que cada slug do índice tem o seu arquivo
- [x] 2.4 Ligar tudo no `CommandLineRunner` com uma notícia fixa e sair com código diferente de zero em falha; verificar rodando contra o container do 1.4 e com o container parado

## 3. web (Angular)

- [x] 3.1 Criar `/web` com Angular 22 (`outputMode: "static"`, sem Express), home e `news/:slug` como no spike 03, com `title` por rota; verificar que `ng build` com o conteúdo do 2.4 gera `news/{slug}/index.html` com o título e o texto no HTML
- [x] 3.2 Colocar `web/public/content/` no `.gitignore`; verificar com `git status` depois do build

## 4. Workflow diário

- [x] 4.1 Criar `.github/workflows/daily.yml` (cron `0 9 * * *` + `workflow_dispatch`): sobe o container, espera o `/health` (60 s), roda o pipeline e o build do web; verificar com uma execução manual verde
- [x] 4.2 Adicionar a publicação por force-push do `dist/web/browser` na branch `site`; verificar que, depois de 2 execuções, a `site` tem exatamente 1 commit
- [x] 4.3 Verificar o caminho de falha: com o ai-service quebrado de propósito numa branch, o job fica vermelho e a `site` não muda

## 5. Documentação

- [x] 5.1 Escrever `docs/adr/0001-arquitetura.md` (monólito modular, Actions + Pages, Java + Python + Angular) e `docs/adr/0002-sem-banco.md`; verificar que os links do README apontam para eles
- [ ] 5.2 Escrever o `README.md` da raiz com o que é o projeto e como rodar cada módulo localmente; verificar seguindo os passos do zero

## 6. Publicação (manual, pelo dono)

- [ ] 6.1 No painel da Cloudflare, criar o projeto Pages ligado à branch `site` do repositório (sem comando de build, saída `/`); verificar abrindo a home e `/news/{slug}/` no endereço `*.pages.dev`
