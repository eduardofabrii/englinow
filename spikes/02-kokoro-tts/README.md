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

Pendente: precisa do repositório no GitHub. O esperado é ser 3 a 5 vezes mais lento que o M4, ainda bem abaixo de 30 min.

## Achados para as specs

- Na primeira execução o `misaki` baixa `en_core_web_sm` do GitHub. No pipeline, fixar esse download e o modelo do Hugging Face no cache do Actions.
- No Mac funcionou sem `espeak-ng` (é só fallback para palavras fora do dicionário). No workflow ele é instalado.
- Gerar o áudio por nível numa única carga do modelo (o load custa mais que uma notícia).
