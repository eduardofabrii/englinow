# Spike 02: Kokoro TTS em CPU

Pergunta: o Kokoro (Apache 2.0, 82M) gera o áudio dos 3 níveis rápido o bastante em CPU para rodar no Actions todo dia, e qual o tamanho do MP3 32 kbps mono?

```bash
uv run spikes/02-kokoro-tts/spike.py          # precisa de ffmpeg
VOICE=bf_emma uv run spikes/02-kokoro-tts/spike.py
```

No Actions: workflow manual `.github/workflows/spike-kokoro.yml` (envia os MP3 como artifact).

## Resultados

### Mac M4 (10 CPUs, só CPU), voz `af_heart`, 2026-12-12

| Nível | Palavras | Áudio | Geração | RTF | MP3 |
|---|---|---|---|---|---|
| A2 (speed 0.85) | 66 | 26.4 s | 5.5 s | 0.21 | 103 KB |
| B1 (speed 0.95) | 104 | 41.6 s | 4.1 s | 0.10 | 163 KB |
| B2 (speed 1.0) | 135 | 51.3 s | 5.6 s | 0.11 | 201 KB |

- Carga do modelo: 12.5 s (depois do download). 3 níveis em ~15 s, ou seja, ~2.5 min para 10 notícias/dia.
- O A2 saiu mais lento que o B1 mesmo com menos texto: é o aquecimento da primeira chamada, não o speed.
- MP3: ~4 KB por segundo de áudio, ~470 KB por notícia (3 níveis). 10 notícias/dia × 90 dias de retenção ≈ 420 MB no Pages.

### GitHub Actions (ubuntu-latest, 4 vCPU)

Run [48986507886](https://github.com/eduardofabrii/englinow/actions/runs/48986507886), x86_64, 4 CPUs, 2026-12-12:

| Nível | Áudio | Geração | RTF |
|---|---|---|---|
| A2 | 26.4 s | 14.8 s | 0.56 |
| B1 | 41.6 s | 22.3 s | 0.54 |
| B2 | 51.3 s | 27.6 s | 0.54 |

- Carga do modelo: 6.8 s. 3 níveis em ~65 s (cerca de 4x mais lento que o M4), ou seja, ~11 min para 10 notícias/dia.
- Job inteiro em 2.5 min, contando apt (26 s) e as dependências do uv sem cache.
- **Conclusão:** cabe com folga no Actions grátis (repositório público, sem limite de minutos; job limitado a 6 h). Os MP3 têm o mesmo tamanho dos gerados no Mac.

## Achados para as specs

- Na primeira execução o `misaki` baixa `en_core_web_sm` do GitHub. No pipeline, fixar esse download e o modelo do Hugging Face no cache do Actions.
- No Mac funcionou sem `espeak-ng` (é só fallback para palavras fora do dicionário). No workflow ele é instalado.
- Gerar o áudio por nível numa única carga do modelo (o load custa mais que uma notícia).
