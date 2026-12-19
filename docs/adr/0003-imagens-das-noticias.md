# ADR 0003: Imagens das notícias com licença aberta e checagem por visão

- Status: aceito (2026-12-19). O spike 04 (`spikes/04-imagens`) mediu 7 de 12 notícias com foto adequada, todas ilustrativas.

## Contexto

Cada notícia deve ter uma foto que mostre o assunto dela, não uma imagem genérica. O projeto tem custo zero e já não copia o texto das matérias. Pelo mesmo motivo, também não pode copiar a foto delas. Notícia exige confiança: uma imagem que parece registro do fato e não é engana o leitor.

## Decisão

1. **Só entram fotos com licença ou permissão de reuso, nesta ordem de fontes:**
   - **Agência Brasil (EBC):** a [política de reprodução](https://agenciabrasil.ebc.com.br/sobre) autoriza o uso por veículos com fins jornalísticos, citando a fonte. Fotos de agências parceiras ("direitos reservados") ficam de fora, então o pipeline confere o crédito de cada foto.
   - **Wikimedia Commons:** licença lida do próprio arquivo (CC BY, CC BY-SA, CC0, domínio público).
   - **Flickr:** só fotos com Creative Commons que permite uso comercial ou com domínio público, filtradas pela API.
2. **Nunca entram:** a foto da matéria original (`og:image` do veículo), imagem gerada por IA e foto de pessoas em notícias de acidentes, crimes ou mortes.
3. **A IA escolhe e confere:**
   - Um LLM tira dos fatos as entidades (lugar, órgão, espécie, pessoa pública) e monta as buscas.
   - Um modelo com visão recebe os fatos e cada candidata e responde se a foto mostra o assunto e se é do próprio evento ou só ilustrativa.
   - Só entra a foto aprovada.
4. **Sem foto aprovada:** a notícia usa a capa colorida da categoria, que já existe no design.
5. **Legenda honesta na tela:** "Foto: autor / fonte (licença)" quando a foto é do evento. Quando só mostra o assunto, a legenda acrescenta "imagem ilustrativa".
6. **Contrato do conteúdo:** `content/news/{slug}.json` ganha o campo opcional `image`:
   `{ "url", "alt", "author", "source", "license", "license_url", "page_url", "kind": "event" | "illustrative" }`. Ele entra na change `content-contract`.
7. **Passo novo no fluxo:** `image`, depois de `extract-facts`. Ele roda no `ai-service`, porque é IA. A imagem fica no servidor de origem (link direto) e não vai para a branch `site`.

## Alternativas descartadas

- **Foto da matéria original:** tem direito autoral da agência ou do veículo. É o mesmo problema de copiar o texto.
- **Imagem gerada por IA:** parece registro real de algo que não aconteceu. Isso contradiz a nota de transparência do site.
- **Bancos de foto (Unsplash, Pexels) como fonte principal:** raramente têm o fato do dia e dão imagem genérica. O Unsplash pode voltar só como fonte de foto ilustrativa. O Pexels pausou a emissão de chaves novas.
- **Sem foto:** o design fica pobre, e o usuário pediu imagem.

## Consequências

- Nem toda notícia vai ter foto. O pipeline registra a taxa de cobertura em cada execução, no `pipeline_run`.
- Notícias do Brasil e de política devem ter boa cobertura (Agência Brasil). Notícias do mundo dependem do Commons e do Flickr.
- O juiz de visão é mais uma chamada de LLM por candidata. Ele entra na conta da cota grátis, então vale limitar a 3 candidatas por notícia.
- A proibição de foto de pessoas em tema sensível é aplicada no código, não pelo juiz: no spike, o juiz aprovou a foto de um suspeito e a de um detido. O tema é sensível se a regex ou o LLM disserem que é, e o juiz só informa se aparece alguma pessoa na foto.
- "Do evento" só vale quando a data da foto e o juiz concordam.
- Cada imagem guarda autor, licença e link. Atribuição é obrigação das licenças CC BY e CC BY-SA.
