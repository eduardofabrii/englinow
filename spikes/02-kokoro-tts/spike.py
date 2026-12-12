# /// script
# requires-python = ">=3.10,<3.13"
# dependencies = [
#   "kokoro>=0.9.4",
#   "soundfile>=0.12",
#   "numpy",
# ]
# ///
"""Spike 02: Kokoro TTS em CPU — tempo por nível, fator de tempo real e tamanho do MP3 32 kbps mono.

Rodar da raiz do repo:  uv run spikes/02-kokoro-tts/spike.py
Precisa de ffmpeg no PATH (no ubuntu-latest do Actions já vem). VOICE troca a voz.
"""
import json
import os
import platform
import subprocess
import time
from pathlib import Path

import numpy as np
import soundfile as sf

OUT = Path(__file__).parent / "out"
VOICE = os.getenv("VOICE", "af_heart")
RATE = 24_000  # saída do Kokoro
SPEED = {"A2": 0.85, "B1": 0.95, "B2": 1.0}  # mais devagar para iniciante

TEXTS = {
    "A2": (
        "There was a big explosion at a factory in Serbia on Friday. The factory makes explosives. "
        "At least eleven people died. More than one thousand six hundred people were hurt. "
        "Many people lived near the factory. The police asked them to leave their homes. "
        "Firefighters worked all night. Drones showed a large fire after the explosion. "
        "The government is now trying to find out what happened."
    ),
    "B1": (
        "A powerful explosion hit an explosives factory in Serbia on Friday, killing at least eleven people "
        "and injuring more than sixteen hundred, according to local authorities. The blast was so strong that "
        "windows broke in buildings several kilometres away. Residents who lived close to the industrial complex "
        "were evacuated, and many spent the night with relatives or in temporary shelters. Drone images showed "
        "a large fire burning for hours after the first explosion, while firefighters tried to stop it from "
        "spreading to other parts of the site. The government said an investigation has started, but officials "
        "have not yet explained what caused the accident."
    ),
    "B2": (
        "A series of explosions tore through an explosives manufacturing plant in Serbia on Friday, leaving at "
        "least eleven people dead and more than sixteen hundred injured, authorities said. The force of the blast "
        "shattered windows kilometres from the site, and emergency services ordered the evacuation of nearby "
        "neighbourhoods as a precaution. Aerial footage captured by drones showed a fire raging across the "
        "complex long after the initial detonation, complicating the work of rescue teams. Officials have opened "
        "an investigation into the cause, though they have so far declined to speculate on whether safety rules "
        "were breached. The disaster is one of the deadliest industrial accidents in the region in recent years, "
        "and it is likely to renew questions about how hazardous facilities are inspected and how close they are "
        "allowed to be to residential areas."
    ),
}


def to_mp3(wav: Path, mp3: Path) -> None:
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav), "-ac", "1", "-b:a", "32k", str(mp3)], check=True)


def main() -> None:
    from kokoro import KPipeline

    OUT.mkdir(exist_ok=True)
    t0 = time.perf_counter()
    pipe = KPipeline(lang_code="a", repo_id="hexgrad/Kokoro-82M", device="cpu")  # Actions não tem GPU
    load_s = time.perf_counter() - t0
    print(f"Modelo carregado em {load_s:.1f}s ({platform.machine()}, {os.cpu_count()} CPUs)")

    results = []
    for level, text in TEXTS.items():
        t = time.perf_counter()
        audio = np.concatenate([a for _, _, a in pipe(text, voice=VOICE, speed=SPEED[level])])
        synth_s = time.perf_counter() - t
        wav, mp3 = OUT / f"{level}.wav", OUT / f"{level}.mp3"
        sf.write(wav, audio, RATE)
        to_mp3(wav, mp3)
        dur = len(audio) / RATE
        assert dur > len(text.split()) * 0.2, f"áudio curto demais em {level}: {dur:.1f}s"  # pegou texto cortado
        r = {"level": level, "words": len(text.split()), "audio_s": round(dur, 1), "synth_s": round(synth_s, 1),
             "rtf": round(synth_s / dur, 3), "mp3_kb": round(mp3.stat().st_size / 1024, 1)}
        results.append(r)
        print(f"{level}: {r['words']} palavras, {r['audio_s']}s de áudio em {r['synth_s']}s (RTF {r['rtf']}), MP3 {r['mp3_kb']} KB")

    total = sum(r["synth_s"] for r in results)
    summary = {"machine": platform.platform(), "cpus": os.cpu_count(), "voice": VOICE, "load_s": round(load_s, 1),
               "synth_total_s": round(total, 1), "results": results}
    (OUT / "results.json").write_text(json.dumps(summary, indent=2))
    # 1 notícia = 3 níveis; projeta 10 notícias/dia
    print(f"\nTotal 3 níveis: {total:.1f}s -> ~{total * 10 / 60:.1f} min para 10 notícias/dia (sem contar o load)")


if __name__ == "__main__":
    main()
