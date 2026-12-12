# Spike 03: pré-render (SSG) das notícias com Angular

Pergunta: o Angular gera uma página estática por notícia a partir do contrato `content/index.json` + `content/news/{slug}.json`, rápido o bastante e com o conteúdo no HTML (SEO)?

```bash
nvm use                                  # Node 24 (o Angular 22 exige >= 22.22)
cd spikes/03-prerender && npm ci
node scripts/gen-fixtures.mjs 50         # notícias falsas em public/content (no .gitignore)
npx ng build                             # saída estática em dist/03-prerender/browser
```

Como funciona: `outputMode: "static"`, rota `news/:slug` com `RenderMode.Prerender` e `getPrerenderParams` lendo o `index.json` do disco no build. As páginas buscam o JSON com `httpResource` por URL relativa: no pré-render o Angular serve os arquivos de `public/` sozinho, e a resposta vai embutida no HTML (`ng-state`), sem segunda requisição na hidratação.

## Resultados (Mac M4, Angular 22.3, 2026-12-12)

| Notícias | Rotas | Build | Saída |
|---|---|---|---|
| 50 | 51 | 3.0 s | 400 KB só em `news/` |
| 1000 | 1001 | 2.9 s | 12 MB, 2006 arquivos |

- Cada página sai com `<title>`, `<meta name="description">` e o texto da notícia no HTML.
- No navegador: a hidratação funciona, a navegação home ↔ notícia acontece no cliente e o console não mostrou erros.
- **Conclusão:** o pré-render não é gargalo. 90 dias × 10 notícias ≈ 900 rotas em segundos. No Pages, ~900 × (HTML + JSON + 3 MP3) ≈ 4.500 arquivos, abaixo do limite de 20.000 do plano grátis.

## Achados para as specs

- O Angular 22 exige Node >= 22.22.3: o repo tem `.nvmrc` com 24, e o Actions deve usar o mesmo.
- O título da aba não volta ao padrão ao sair da notícia: cada página precisa definir o próprio `<title>`/meta (ou usar `title` nas rotas).
- `src/server.ts` e o Express vieram do `ng new --ssr`, mas não são usados com `outputMode: "static"`: tirar no `web` de verdade.
- As URLs ficam com barra no fim (`/news/{slug}/`), porque cada rota vira `news/{slug}/index.html`.
