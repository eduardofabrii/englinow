## Context

O protótipo v2 tem 9 telas (Home, Notícia A2/B1/B2 e Sobre no celular; as mesmas no desktop) e a página de componentes (seletor de nível, card, player, palavra, barra de abas, navegação desktop, ícones das categorias). O `/web` já tem Angular 22 com prerender estático, os tipos do contrato em `content.ts` e duas páginas sem estilo em `pages.ts`. O conteúdo vem de `/content/index.json` e `/content/news/{slug}.json`, gerados pelo pipeline. Motivação em proposal.md e requisitos em `specs/web-mvp`.

## Goals / Non-Goals

**Goals:**
- As telas do protótipo v2, no celular e no desktop, com o conteúdo real do contrato.
- Trocar de nível sem recarregar e lembrar a escolha.
- Páginas prerenderizadas com título e descrição, para busca e compartilhamento.

**Non-Goals:**
- Mudar o contrato para levar o número de fontes e o tempo de leitura ao índice. Fica para quando a `ai-generate` publicar notícias de verdade.
- Botão de ouvir nos cards. O áudio só existe depois da `ai-tts`; o player da notícia (tocar, pausar, barra, tempos e velocidade) só aparece quando o nível tem `audio`, e foi conferido com um MP3 local.
- Modo escuro, PWA e testes de ponta a ponta.

## Decisions

### D1. Componentes próprios e CSS puro
Sem PrimeNG nem Tailwind: são poucos componentes e o visual é todo da marca. Tokens em variáveis CSS no `styles.css`; cada componente com seu CSS. Os ícones de linha do protótipo (categorias, abas, voltar, compartilhar, link) entram como SVG inline com `currentColor`.

### D2. Nível num serviço com signal e `localStorage`
Um `LevelService` com `level = signal<LevelCode>('B1')`, lido do `localStorage` no navegador e gravado a cada troca. No prerender não existe `localStorage`, então o HTML sai em B1 e a página troca para o nível salvo logo depois de carregar.
- Alternativa: nível na URL (`/news/slug/a2`). Triplicaria as páginas prerenderizadas e o link compartilhado forçaria um nível a quem recebe.

### D3. Destaque é a primeira notícia do índice
O índice vem ordenado do mais novo para o mais antigo. Por enquanto o destaque é o primeiro item. Quando a `ai-generate` publicar o dia inteiro de uma vez, a ordem do ranking pode ir para o índice.

### D4. Palavras do vocabulário marcadas no texto
Cada parágrafo é quebrado em trechos, e a palavra que começa com um termo do vocabulário, sem diferença de maiúsculas, sai em azul: `researcher` marca `researchers`. O custo é marcar também uma palavra mais longa com o mesmo começo, o que é aceitável aqui. A função é pura e tem teste com `node --test`, sem instalar runner.

### D5. Imagens em WebP no `public/img`
O mascote (900×1000, 527 KB) vira dois WebP: um pequeno para o avatar e um médio para o Sobre. Os 4 ícones 3D viram WebP de 160 px.

### D6. Fontes do Google Fonts
`<link>` para Fredoka (500, 600) e Inter (400, 500, 600, 700). O build de produção do Angular embute o CSS das fontes no HTML. Custo zero e nenhum arquivo de fonte no repositório.
