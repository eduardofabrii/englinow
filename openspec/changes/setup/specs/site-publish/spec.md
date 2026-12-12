## Purpose

Transformar o conteúdo exportado pelo pipeline num site estático, com uma página HTML por notícia, e publicá-lo de graça no Cloudflare Pages a cada execução bem-sucedida.

## ADDED Requirements

### Requirement: Página pré-renderizada por notícia
O build do site SHALL gerar uma página HTML estática para cada notícia do `index.json`, com o título, a descrição e o texto da notícia já no HTML, sem depender de JavaScript para o conteúdo aparecer.

#### Scenario: Notícia exportada vira página
- **WHEN** o `index.json` lista o slug `exemplo`
- **THEN** o site publicado tem a página `/news/exemplo/` com o título da notícia no `<title>` e o texto no corpo do HTML

#### Scenario: Home lista as notícias
- **WHEN** o site é gerado
- **THEN** a home tem um link para cada notícia do `index.json`

### Requirement: Publicação na branch do site
A publicação SHALL substituir todo o conteúdo da branch `site` por um único commit com o site gerado, a cada execução bem-sucedida.

#### Scenario: Publicação diária
- **WHEN** o build do site termina sem erro
- **THEN** a branch `site` passa a ter exatamente um commit, com o site novo e nada da execução anterior

#### Scenario: Build quebra
- **WHEN** o build do site falha
- **THEN** a branch `site` não muda

### Requirement: Site servido pelo Cloudflare Pages
O site da branch `site` SHALL ficar acessível publicamente por HTTPS no Cloudflare Pages, sem custo.

#### Scenario: Acesso depois da publicação
- **WHEN** a branch `site` recebe um commit novo
- **THEN** a home e as páginas de notícia ficam acessíveis no endereço do Pages
