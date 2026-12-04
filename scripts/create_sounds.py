"""Synthesise the app's original short sound effects as mono Ogg Vorbis.

Run with the project's audio environment (numpy and soundfile).
"""
from io import BytesIO
from pathlib import Path

import numpy as np
import soundfile as sf

RATE = 44100
OUT = Path(__file__).resolve().parents[1] / "android/app/src/main/res/raw"
PEAK = 10 ** (-6 / 20)


def bell(freq, seconds, decay):
    """A soft mallet tone with quiet upper harmonics."""
    t = np.arange(round(RATE * seconds)) / RATE
    phase = 2 * np.pi * freq * t
    tone = np.sin(phase) + .22 * np.sin(2 * phase) + .08 * np.sin(3 * phase)
    return tone * np.minimum(t / .006, 1) * np.exp(-t / decay)


def glide(start, end, seconds, decay):
    t = np.arange(round(RATE * seconds)) / RATE
    phase = 2 * np.pi * (end * t + (start - end) * decay * (1 - np.exp(-t / decay)))
    return (np.sin(phase) + .15 * np.sin(2 * phase)) * np.minimum(t / .009, 1) * np.exp(-t / (seconds / 4))


def air(seconds, seed):
    t = np.arange(round(RATE * seconds)) / RATE
    noise = np.random.default_rng(seed).standard_normal(t.size)
    soft = np.convolve(noise, np.hanning(51) / 25, mode="same")
    return soft * np.sin(np.pi * t / seconds) ** 2


def mix(*notes):
    """Mix (start seconds, waveform) pairs."""
    clips = [(round(start * RATE), clip) for start, clip in notes]
    audio = np.zeros(max(start + len(clip) for start, clip in clips))
    for start, clip in clips:
        audio[start:start + len(clip)] += clip
    return audio


def chime(notes, spacing, length, decay):
    return mix(*[(index * spacing, bell(freq, length, decay) * .85 ** index)
                 for index, freq in enumerate(notes)])


def write(name, audio):
    fade = min(round(.035 * RATE), len(audio) // 3)
    audio[-fade:] *= np.linspace(1, 0, fade)
    normalized = audio * (PEAK / np.abs(audio).max())
    # Vorbis can move the peak, so measure the decoded clip.
    best_error = float("inf")
    for offset_db in (0, -.3, .3, -.6, .6, -.9, .9):
        encoded = BytesIO()
        samples = (normalized * 10 ** (offset_db / 20)).astype(np.float32)
        sf.write(encoded, samples, RATE, format="OGG", subtype="VORBIS")
        encoded.seek(0)
        decoded, _ = sf.read(encoded)
        error = abs(20 * np.log10(np.abs(decoded).max() / PEAK))
        if error < best_error:
            best_error = error
            best_encoded = encoded.getvalue()
        if error <= .25:
            break
    (OUT / f"sound_{name}.ogg").write_bytes(best_encoded)
    print(f"sound_{name}.ogg  {len(audio) / RATE:.2f}s")


def main():
    c, d, e, g, a = 523.25, 587.33, 659.25, 783.99, 880
    sounds = {
        "cheer": mix((0, bell(c, .78, .30)), (.11, bell(e, .78, .30)), (.22, bell(g, .85, .35)),
                     (.33, bell(2 * c, 1.10, .50)), (.45, .5 * bell(2 * e, 1.00, .45)),
                     (.57, .4 * bell(2 * g, .90, .40))),
        "correct": mix((0, bell(2 * e, .50, .12)), (.09, bell(2 * g, .51, .20))),
        "retry": bell(g / 2, .60, .18),
        "tap": glide(480, 285, .076, .012),
        "select": chime((c, e), .039, .14, .047),
        "tab": bell(d / 2, .087, .024),
        "sheet_open": air(.23, 1) + .33 * glide(290, 440, .23, .052),
        "sheet_close": air(.20, 2) + .29 * glide(430, 264, .20, .045),
        "star": chime((g, 2 * c, 2 * e), .055, .34, .085),
        "sticker": mix((0, glide(680, 245, .12, .021)), (.068, .73 * chime((e, a, 2 * e), .057, .30, .079))),
        "level_up": chime((c, e, g, 2 * c), .074, .36, .13),
        "streak": mix((0, bell(c / 2, .45, .15)), (.05, .68 * bell(g / 2, .45, .16)), (.13, air(.28, 3))),
        "unlock": chime((d / 2, a / 2, d), .065, .26, .084),
        "lock": chime((e / 2, c / 2), .061, .20, .06),
        "match": chime((d, g, a), .037, .25, .078),
        "drop": glide(610, 230, .19, .03),
        "flip": air(.15, 4) + .33 * glide(350, 520, .15, .029),
        "whoosh": air(.23, 5),
        "may_boing": glide(265, 490, .24, .039),
        "may_puff": air(.28, 6) + .44 * glide(230, 355, .28, .065),
    }
    OUT.mkdir(parents=True, exist_ok=True)
    for name, audio in sounds.items():
        write(name, audio)


if __name__ == "__main__":
    main()
