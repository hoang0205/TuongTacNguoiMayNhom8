"""Generate the offline voice clips for Mây. --check requires no speech model.

Example: python scripts/create_may_voice.py --model v3turbo --voice "Quỳnh Anh"
"""
import argparse
import inspect
import json
import re
from pathlib import Path

from create_audio import PATH_VOICE, QUALITY, RATE, ROOT, slug

OUT = ROOT / "android/app/src/main/assets/voice"


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8"))


def save_manifest(folder, manifest):
    temp = folder / "manifest.json.tmp"
    temp.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    temp.replace(folder / "manifest.json")


def emotion_for(key, model, emotion):
    if model != "standard" or emotion == "none":
        return None
    if emotion == "auto":
        joyful = ("may_hello", "may_tickle", "may_have_fun", "may_wow")
        emotion = "happy" if key in joyful else "warm"
    return emotion


def generate(todo, folder, previous, voice, model):
    import numpy as np
    import soundfile as sf
    import soxr
    from vieneu import Vieneu

    tts = Vieneu(mode=model)
    presets = {label.partition(" — ")[0].lstrip("⭐ ").strip(): vid for label, vid in tts.list_preset_voices()}
    if voice not in presets:
        raise SystemExit(f"Unknown voice {voice!r}. Available: {', '.join(presets)}")
    supports_tag = "emotion_tag" in inspect.signature(tts.infer).parameters or hasattr(tts, "default_emotion")
    folder.mkdir(parents=True, exist_ok=True)
    manifest = dict(previous)
    for index, (key, entry) in enumerate(todo.items(), 1):
        options = {}
        emotion = entry.get("emotion")
        if model == "standard" and supports_tag:
            # Standard exposes a natural tone and a chuckle tag, but no separate warm tag.
            options["emotion_tag"] = {"warm": "<|emotion_0|>", "happy": "<|emotion_1|>"}.get(emotion)
        audio = np.asarray(tts.infer(entry["text"], voice=presets[voice], **options), dtype=np.float32)
        if tts.sample_rate != RATE:
            audio = soxr.resample(audio, tts.sample_rate, RATE).astype(np.float32)
        loud = np.flatnonzero(np.abs(audio) > .01)
        if not loud.size:
            raise SystemExit(f"Silent audio for {key}")
        pad = round(RATE * .08)
        audio = audio[max(loud[0] - pad, 0):loud[-1] + pad + 1]
        temp = folder / f"{key}.ogg.tmp"
        try:
            with sf.SoundFile(temp, "w", RATE, 1, format="OGG", subtype="VORBIS", compression_level=QUALITY) as out:
                for offset in range(0, len(audio), 4096):
                    out.write(audio[offset:offset + 4096])
            temp.replace(folder / f"{key}.ogg")
        finally:
            temp.unlink(missing_ok=True)
        manifest[key] = entry
        save_manifest(folder, manifest)
        print(f"[{index}/{len(todo)}] {key}.ogg  {entry['text']}", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--model", choices=("standard", "v3turbo"), default="v3turbo")
    parser.add_argument("--voice", default=PATH_VOICE, help="preset voice name")
    parser.add_argument("--emotion", choices=("auto", "happy", "warm", "none"), default="auto",
                        help="standard only: auto uses a chuckle for playful lines and a natural tone elsewhere")
    parser.add_argument("--check", action="store_true", help="report missing or stale clips without loading the model")
    args = parser.parse_args()
    folder_name = slug(args.voice)
    if not re.fullmatch(r"[a-z0-9_]+", folder_name):
        parser.error("--voice must map to an ASCII voice folder")

    lines = read_json(OUT / "may_lines.json")
    folder = OUT / folder_name
    path = folder / "manifest.json"
    previous = read_json(path) if path.is_file() else {}
    todo = {}
    for key, text in lines.items():
        if not re.fullmatch(r"may_[a-z0-9_]+", key) or not isinstance(text, str) or not text.strip():
            raise SystemExit(f"Invalid Mây line: {key!r}")
        entry = {"text": text, "model": args.model, "voice": args.voice}
        emotion = emotion_for(key, args.model, args.emotion)
        if emotion is not None:
            entry["emotion"] = emotion
        clip = folder / f"{key}.ogg"
        if previous.get(key) != entry or not clip.is_file() or clip.stat().st_size == 0:
            todo[key] = entry
    print(f"{args.voice}: {len(lines) - len(todo)}/{len(lines)} ready, {len(todo)} missing or out of date")
    if args.check:
        for key in todo:
            print(f"  missing or stale  {key}")
        return int(bool(todo))
    if todo:
        generate(todo, folder, previous, args.voice, args.model)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
