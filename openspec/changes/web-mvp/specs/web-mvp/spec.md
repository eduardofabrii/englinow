## Purpose

O site do englinow: a lista das notícias do dia, a notícia no nível escolhido pelo leitor, com vocabulário e fontes, e a página sobre o projeto, no visual da marca.

## ADDED Requirements

### Requirement: Nível escolhido pelo leitor
O site SHALL mostrar o seletor de nível (A2, B1, B2) no topo de todas as páginas, SHALL usar B1 quando o leitor ainda não escolheu e SHALL lembrar a escolha entre visitas.

#### Scenario: Primeira visita
- **WHEN** o leitor abre uma notícia pela primeira vez
- **THEN** o texto aparece no nível B1 e o B1 está marcado no seletor

#### Scenario: Troca de nível
- **WHEN** o leitor escolhe A2 numa notícia
- **THEN** o texto, o vocabulário e o áudio passam para os do A2 sem recarregar a página

#### Scenario: Volta ao site
- **WHEN** o leitor escolheu B2 e abre o site de novo outro dia
- **THEN** as notícias aparecem em B2

### Requirement: Notícias de hoje
A página inicial SHALL mostrar a data do conteúdo, a primeira notícia do índice em destaque com a chamada, e as demais em cards com a categoria, a cor e o ícone dela, cada uma com link para a sua página.

#### Scenario: Índice com 4 notícias
- **WHEN** o índice tem 4 notícias
- **THEN** a primeira aparece em destaque e as outras 3 aparecem em cards (embaixo, sob "Mais notícias", no celular; na coluna ao lado no desktop)

#### Scenario: Índice com 1 notícia
- **WHEN** o índice tem só 1 notícia
- **THEN** ela aparece em destaque e a seção "Mais notícias" não aparece

### Requirement: Página da notícia
A página da notícia SHALL mostrar a categoria, o título, os parágrafos do nível escolhido com as palavras do vocabulário destacadas, a lista do vocabulário com a definição e a tradução, a nota sobre a IA e as fontes com link para cada veículo.

#### Scenario: Palavra do vocabulário no texto
- **WHEN** o vocabulário do nível tem `researcher` e o texto diz "The researchers found it"
- **THEN** "researchers" aparece destacado no texto

#### Scenario: Nível sem áudio
- **WHEN** o nível escolhido não tem `audio`
- **THEN** a página não mostra o player

#### Scenario: Título e descrição para compartilhar
- **WHEN** a página da notícia é prerenderizada
- **THEN** o HTML traz o título da notícia no `<title>` e a chamada na meta `description`

### Requirement: Sobre o projeto
O site SHALL ter a página `/sobre` com o mascote, o "Como funciona" e os links para o código no GitHub e para a explicação de como a IA escreve e confere.

#### Scenario: Abrir o Sobre
- **WHEN** o leitor toca em "Sobre" na barra de abas
- **THEN** abre a página `/sobre` e a aba "Sobre" fica marcada

### Requirement: Celular e desktop
O site SHALL usar a barra de abas flutuante embaixo em telas estreitas e os links no topo, com os nomes dos níveis por extenso, em telas largas.

#### Scenario: Tela de celular
- **WHEN** a tela tem 393 px de largura
- **THEN** a navegação é a barra de abas flutuante e o seletor mostra só A2, B1 e B2

#### Scenario: Tela de desktop
- **WHEN** a tela tem 1440 px de largura
- **THEN** a navegação fica no topo e o seletor mostra "A2 · Beginner", "B1 · Intermediate" e "B2 · Advanced"
