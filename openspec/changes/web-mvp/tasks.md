## 1. Base

- [x] 1.1 Tokens da marca e das categorias no `styles.css`, fontes Fredoka e Inter, `index.html` com `lang="pt-BR"`, título e descrição; imagens do mascote e dos ícones 3D em WebP no `public/img`; verificar com `ng build`
- [x] 1.2 `LevelService` (signal + `localStorage`, B1 padrão); verificar no navegador que a escolha sobrevive a um recarregamento
- [x] 1.3 Casca: topo com logo e seletor, barra de abas no celular, navegação no desktop, rodapé e rota `/sobre`; verificar em 393 px e 1440 px

## 2. Páginas

- [x] 2.1 Home com data, mascote, destaque e cards por categoria; verificar com um índice local de 5 notícias e com um de 1
- [x] 2.2 Função que marca as palavras do vocabulário no texto; verificar com `node --test` o plural, maiúsculas e o caso sem vocabulário
- [x] 2.3 Página da notícia (meta, título, player quando há áudio, texto marcado, vocabulário, nota da IA, fontes; coluna lateral no desktop); verificar a troca de nível sem recarregar e o `<title>` e a `description` no HTML prerenderizado
- [x] 2.4 Página Sobre com mascote, "Como funciona" e links do projeto; verificar no navegador

## 3. Conferência

- [x] 3.1 Comparar lado a lado com o protótipo v2 no Figma (Home, Notícia B1, Sobre; celular e desktop) e corrigir as diferenças que não forem as listadas em Non-Goals
- [x] 3.2 Rodar o daily pelo `workflow_dispatch`; verificar que o site publicado usa o visual novo (depende do secret `GEMINI_API_KEY`: sem ele o daily falha antes de publicar)
