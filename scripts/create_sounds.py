"""Synthesise the app's short sound effects, so they carry no third-party licence.

    .tools/tts/venv/bin/python scripts/create_sounds.py     # needs numpy and soundfile

Writes Ogg Vorbis (Android 8+) to android/app/src/main/res/raw:
  sound_cheer   finished a lesson: a rising chime, whatever the score
  sound_correct a correct answer on the result screen: two bright notes going up
  sound_retry   an answer to read again: one soft, warm note, never a buzzer
"""
from pathlib import Path

import numpy as np
import soundfile as sf

RATE = 44100
OUT = Path(__file__).resolve().parents[1] / "android/app/src/main/res/raw"


def bell(freq, seconds, decay):
    """A soft bell: a sine with a little octave and fifth, a 5 ms attack and an exponential decay."""
    t = np.arange(int(RATE * seconds)) / RATE
    tone = np.sin(2 * np.pi * freq * t) + .25 * np.sin(2 * np.pi * freq * 2 * t) + .1 * np.sin(2 * np.pi * freq * 3 * t)
    return tone * np.minimum(t / .005, 1) * np.exp(-t / decay)


def sequence(notes):
    """Mix (start seconds, samples) pairs into one clip."""
    end = max(int(start * RATE) + len(clip) for start, clip in notes)
    mix = np.zeros(end)
    for start, clip in notes:
        mix[int(start * RATE):int(start * RATE) + len(clip)] += clip
    return mix


def write(name, audio, peak):
    OUT.mkdir(parents=True, exist_ok=True)
    sf.write(OUT / f"{name}.ogg", (audio / np.abs(audio).max() * peak).astype(np.float32), RATE, format="OGG", subtype="VORBIS")
    print(f"{name}.ogg  {len(audio) / RATE:.2f}s")


C5, E5, G5, C6, E6, G6 = 523.25, 659.25, 783.99, 1046.5, 1318.5, 1568.0
write("sound_cheer", sequence([(0, bell(C5, 1, .3)), (.11, bell(E5, 1, .3)), (.22, bell(G5, 1, .35)),
                               (.33, bell(C6, 1.3, .5)), (.45, .5 * bell(E6, 1.2, .45)), (.57, .4 * bell(G6, 1.1, .4))]), .55)
write("sound_correct", sequence([(0, bell(E6, .5, .12)), (.09, bell(G6, .7, .2))]), .45)
write("sound_retry", .9 * bell(G5 / 2, .6, .18), .35)
