## Why

O site publicado hoje é uma lista de links sem estilo, que mostra só o nível B1. A marca e o protótipo v2 no Figma ("Protótipo v2 · Marca") já estão fechados, e o conteúdo dos três níveis já chega no contrato. Falta o site que um leitor de verdade usaria: escolher o nível, ler a notícia com o vocabulário e ver de onde ela veio. Dá para fazer agora, sem a chave do LLM, porque o site só lê o `content/` do contrato.

## What Changes

- Tokens da marca em CSS (marinho, azul, amarelo, cores das 5 categorias), fontes Fredoka e Inter, e o `index.html` com título, idioma e descrição certos.
- Topo marinho com o logo e o seletor de nível (A2, B1, B2). O nível escolhido fica no `localStorage` e vale para todas as páginas. No celular, barra de abas flutuante (Hoje, Sobre); no desktop, links no topo e o seletor com os nomes "Beginner", "Intermediate" e "Advanced".
- Home "Notícias de hoje": data do dia, mascote, uma notícia em destaque e as demais em cards com a cor e o ícone da categoria.
- Página da notícia no nível escolhido: categoria e hora, título, player de áudio (só quando o nível tem áudio), parágrafos com as palavras do vocabulário em azul, a lista do vocabulário com a tradução, a nota sobre a IA e a lista de fontes com link. No desktop, vocabulário e fontes vão para uma coluna ao lado.
- Página "Sobre" com o mascote 3D, o "Como funciona" com os ícones 3D (3dicons, CC0) e os links do projeto.
- Rodapé com a nota de que os textos são escritos por IA a partir de vários veículos.

## Capabilities

### New Capabilities
- `web-mvp`: as três páginas do site (Hoje, notícia, Sobre), o seletor de nível lembrado entre visitas e o visual da marca.

### Modified Capabilities
(nenhuma: o contrato não muda)

## Impact

- `/web`: componentes novos, CSS global com os tokens, imagens do mascote e dos ícones em `public/img` (WebP), rota `/sobre` no prerender.
- Sem dependência nova. Fontes pelo Google Fonts, que o build do Angular embute no HTML.
- Fora desta change, e por isso ausentes da tela: o número de fontes e o tempo de leitura nos cards (o índice do contrato não traz), e os botões de ouvir nos cards (não há áudio até a `ai-tts`).
