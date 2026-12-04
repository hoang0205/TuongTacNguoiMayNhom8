"""Pre-generate the read-aloud audio for every lesson, so the app does not depend on the phone's Vietnamese voice.

Each lesson is cut into segments the app reads one by one: the story, each question, and each option as "A. <text>".
A segment's file is named after a hash of its displayed text, so editing a lesson only regenerates the changed
segments, and the app can never play audio for text it no longer shows (it falls back to the phone's voice).
The lộ trình audio is packaged with the app. Catalog recordings are kept in .tools for review.

    python scripts/create_audio.py --check                 # what is missing or out of date; exit 1 if anything is
    .tools/tts/venv/bin/python scripts/create_audio.py --voice "Quỳnh Anh" --voice "Hải Đăng"   # add or update voices
    .tools/tts/venv/bin/python scripts/create_audio.py     # update every voice already bundled
    .tools/tts/venv/bin/python scripts/create_audio.py --prune                  # also delete files no lesson uses
    .tools/tts/venv/bin/python scripts/create_audio.py --path  # update the offline Lộ trình voice
    python scripts/create_audio.py --review .tools/audio-review.html          # page to listen lesson by lesson

File names are hashes, so a file never plays for text that has changed. Each voice's manifest.json maps every file
to its text; --review turns that into a page grouped by lesson, with one player per voice.

Generating needs the VieNeu-TTS model (`pip install vieneu`, see docs/PLAN_VOICE_FOCUS.md); --check does not.
The app must build the same segment texts and hash (see segment_key) to find a file.
"""
import argparse, hashlib, json, re, sys, time, unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LESSONS = ROOT / "backend/src/main/resources/lessons.json"
PRONUNCIATION = ROOT / "scripts/pronunciation.json"
OUT = ROOT / ".tools/catalog-audio"
PATH_CONTENT = ROOT / "android/app/src/main/assets/path/demo.json"
ASSESSMENTS = PATH_CONTENT.with_name("assessments.json")
PATH_VOICE = "Quỳnh Anh"
MODEL = "VieNeu-TTS v3 Turbo"
RATE = 24000  # 24 kHz mono is plenty for speech.
# Ogg Vorbis rather than Opus: Android plays Opus in an Ogg file only from Android 10, the app supports Android 8.
# At this level a voice's full set is about 1.3 MB, the same as Opus.
QUALITY = .8
# Played by "Nghe thử" in the profile settings; must match VOICE_SAMPLE in the app.
SAMPLE = "Chào em! Mình cùng đọc truyện nhé."


def normalize(text):
    return re.sub(r"\s+", " ", unicodedata.normalize("NFC", text)).strip()


def segment_key(text):
    """File name stem for a displayed text: first 16 hex chars of SHA-1 over the normalized UTF-8 text."""
    return hashlib.sha1(normalize(text).encode("utf-8")).hexdigest()[:16]


def slug(name):
    """ASCII folder name for a voice: "Thùy Dung" -> "thuy_dung"."""
    plain = unicodedata.normalize("NFD", name.replace("đ", "d").replace("Đ", "D"))
    return re.sub(r"\W+", "_", "".join(c for c in plain if not unicodedata.combining(c))).strip("_").lower()


def segments(lessons):
    """Displayed text of every segment, in reading order, without duplicates; the settings sample comes first."""
    found = {segment_key(SAMPLE): SAMPLE}
    for lesson in lessons:
        texts = [lesson["content"]]
        for question in lesson["questions"]:
            texts.append(question["prompt"])
            texts += [f"{chr(65 + i)}. {option}" for i, option in enumerate(question["options"])]
        for text in texts:
            found.setdefault(segment_key(text), normalize(text))
    return found


def path_segments(package):
    """Text spoken in the Lộ trình exercises, including whole passages and individual sentences."""
    texts = [SAMPLE, "Mình học buổi này sau nhé!", *package["instructions"].values(), *package["praise"].values(),
             *package.get("pet", {}).values()]
    for unit in package["units"]:
        texts += [unit["count"]["sentence"], *unit["chain"]["steps"][1:], *unit["grid"]["real"]]
        for item in unit["samples"]:
            texts += [item["word"], item["spelling"]]
        for item in [*unit["newWords"], unit["spare"]]:
            texts += [item["word"], item["sentence"]]
        for item in unit["boxes"]:
            texts.append(item["word"])
        for item in unit["listenSets"]:
            texts.append(item["options"][item["answer"]])
    for unit in package["fluency"]:
        texts += [*unit["hardWords"], *unit["chunks"], " ".join(unit["chunks"]), unit["fresh"]]
    for story in package["stories"]:
        texts += [*story["sentences"], " ".join(story["sentences"]), *story["dialogic"]]
        for item in story["keyWords"]:
            texts += [item["word"], item["meaning"], item["example"], item["ask"]]
        for item in story["pictures"]:
            texts.append(item["word"])
        for item in story["listenQuestions"] + story["readQuestions"]:
            texts += [item["prompt"], item["explain"]]
    return {segment_key(text): normalize(text) for text in texts if text}


def assessment_segments(assessments):
    # Matches PathItem.listeningSegments. Self-reading passages are never read aloud.
    texts = [assessments["readInstruction"]]
    for item in assessments["placement"] + assessments["followUp"]:
        skill = item["skill"]
        if skill != "READ":
            texts.append(item["prompt"])
        if skill in ("LISTEN", "VOCAB"):
            texts.extend(item["options"])
        if skill == "LISTEN":
            texts.append(item["passage"])
    return {segment_key(text): normalize(text) for text in texts}


def spoken(text, rules):
    """What the voice is asked to say: the displayed text with pronunciation fixes applied (whole words only)."""
    for rule in rules:
        text = re.sub(rf"(?<!\w){re.escape(rule['from'])}(?!\w)", rule["to"], text)
    return text


def load_manifest(folder, voice):
    path = folder / "manifest.json"
    return json.loads(path.read_text(encoding="utf-8")) if path.exists() else {"model": MODEL, "voice": voice, "detail": None, "segments": {}}


def save(folder, manifest):
    manifest["segments"] = dict(sorted(manifest["segments"].items()))
    (folder / "manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")


def bundled(new=()):
    """Voices already generated, from their manifests: in voices.json order, then new ones in the order given.
    The app offers the first one as the default."""
    found = {m["voice"]: m for m in (json.loads(p.read_text(encoding="utf-8")) for p in sorted(OUT.glob("*/manifest.json")))}
    listed = json.loads((OUT / "voices.json").read_text(encoding="utf-8")) if (OUT / "voices.json").exists() else []
    order = [v["name"] for v in listed if v["name"] in found]
    order += [name for name in new if name in found and name not in order]
    order += sorted(set(found) - set(order))
    return [found[name] for name in order]


def save_voices(new):
    voices = [{"id": slug(m["voice"]), "name": m["voice"], "detail": m.get("detail")} for m in bundled(new)]
    (OUT / "voices.json").write_text(json.dumps(voices, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")


def plan(needed, rules, folder, manifest):
    """Split the needed segments into ready and to-do; a segment is stale if its spoken text or the model changed."""
    ready, todo = [], []
    for key, text in needed.items():
        entry = manifest["segments"].get(key)
        ok = (entry is not None and (folder / entry["file"]).exists() and entry["spoken"] == spoken(text, rules)
              and manifest.get("model") == MODEL)
        (ready if ok else todo).append(key)
    return ready, todo


class Voices:
    """The TTS model, loaded on first use so --check runs without it."""
    def __init__(self):
        from vieneu import Vieneu
        self.tts = Vieneu()
        # Labels look like "⭐ Quỳnh Anh — Nữ · Bắc · Phong cách đọc truyện".
        self.presets = {}
        for label, vid in self.tts.list_preset_voices():
            name, _, rest = label.partition(" — ")
            self.presets[name.lstrip("⭐ ").strip()] = (vid, " · ".join(rest.split(" · ")[:2]) or None)

    def generate(self, keys, needed, rules, folder, manifest):
        import numpy as np, soundfile as sf, soxr
        vid, detail = self.presets[manifest["voice"]]
        folder.mkdir(parents=True, exist_ok=True)
        manifest["model"], manifest["detail"] = MODEL, detail
        started = time.time()
        for n, key in enumerate(keys, 1):
            text = needed[key]
            audio = np.asarray(self.tts.infer(spoken(text, rules), voice=vid), dtype=np.float32)
            audio = soxr.resample(audio, 48000, RATE).astype(np.float32)
            # Trim silence at both ends but keep a short lead-in, so segments chain without long gaps.
            loud = np.flatnonzero(np.abs(audio) > 0.01)
            if loud.size:
                pad = int(RATE * 0.08)
                audio = audio[max(loud[0] - pad, 0):loud[-1] + pad]
            file = f"{key}.ogg"
            # Written in blocks: libsndfile's Vorbis encoder can crash on one large write.
            with sf.SoundFile(folder / file, "w", RATE, 1, format="OGG", subtype="VORBIS", compression_level=QUALITY) as out:
                for i in range(0, len(audio), 4096):
                    out.write(audio[i:i + 4096])
            manifest["segments"][key] = {"file": file, "text": text, "spoken": spoken(text, rules), "seconds": round(len(audio) / RATE, 2)}
            save(folder, manifest)  # after every segment, so an interrupted run keeps what it made
            print(f"[{manifest['voice']} {n}/{len(keys)}] {file}  {text[:60]}", flush=True)
        print(f"{manifest['voice']}: generated {len(keys)} segments in {time.time() - started:.0f}s", flush=True)


def review(lessons, path):
    """HTML page with every segment of every lesson and a player per bundled voice, to check the audio by ear."""
    import html, os
    voices = bundled()
    rel = lambda v, key: os.path.relpath(OUT / slug(v["voice"]) / f"{key}.ogg", path.parent)
    rows = []
    for lesson in lessons:
        texts = [("Câu chuyện", lesson["content"])]
        for n, question in enumerate(lesson["questions"], 1):
            texts.append((f"Câu {n}", question["prompt"]))
            texts += [("Lựa chọn", f"{chr(65 + i)}. {o}") for i, o in enumerate(question["options"])]
        rows.append(f"<h2>{html.escape(lesson['title'])} <small>{html.escape(lesson['id'])}</small></h2><table>")
        for kind, text in texts:
            key = segment_key(text)
            players = "".join(f'<td><audio controls preload="none" src="{html.escape(rel(v, key))}"></audio></td>' for v in voices)
            rows.append(f"<tr><td>{kind}</td><td>{html.escape(normalize(text))}<br><code>{key}.ogg</code></td>{players}</tr>")
        rows.append("</table>")
    head = "".join(f"<th>{html.escape(v['voice'])}</th>" for v in voices)
    path.write_text(f"""<!doctype html><meta charset="utf-8"><title>Nghe lại âm thanh</title>
<style>body{{font:15px system-ui;margin:24px}}table{{border-collapse:collapse;width:100%}}td,th{{border-bottom:1px solid #ddd;padding:6px;vertical-align:top;text-align:left}}
audio{{width:150px}}code{{color:#888;font-size:12px}}small{{color:#888;font-weight:normal}}</style>
<h1>Nghe lại âm thanh theo bài</h1><p>Mỗi dòng là một đoạn app đọc; tên file là mã băm của chữ trên màn hình.</p>
<table><tr><th>Loại</th><th>Chữ trên màn hình</th>{head}</tr></table>{"".join(rows)}""", encoding="utf-8")
    print(f"Wrote {path}")


def main():
    global OUT
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="only report missing or stale segments")
    parser.add_argument("--voice", action="append", help="preset voice name, e.g. 'Quỳnh Anh'; repeat for several. "
                        "Defaults to every voice already bundled")
    parser.add_argument("--prune", action="store_true", help="delete audio files no lesson uses any more")
    parser.add_argument("--path", action="store_true", help="build the offline audio for Lộ trình")
    parser.add_argument("--out", type=Path, help="output folder (default: .tools/catalog-audio, or assets/path/audio with --path)")
    parser.add_argument("--only", nargs="+", metavar="LESSON_ID", help="limit to these lessons, e.g. for a trial run")
    parser.add_argument("--review", type=Path, metavar="HTML", help="only write a page to listen to every segment by lesson")
    args = parser.parse_args()
    if args.prune and args.only:
        parser.error("--prune with --only would delete the audio of every other lesson")
    if args.path and (args.only or args.review):
        parser.error("--path cannot be combined with --only or --review")
    OUT = args.out or (PATH_CONTENT.parent / "audio" if args.path else OUT)

    if args.path:
        needed = path_segments(json.loads(PATH_CONTENT.read_text(encoding="utf-8")))
        needed.update(assessment_segments(json.loads(ASSESSMENTS.read_text(encoding="utf-8"))))
        names = args.voice or [PATH_VOICE]
    else:
        lessons = json.loads(LESSONS.read_text(encoding="utf-8"))
        if args.only:
            lessons = [l for l in lessons if l["id"] in args.only]
        if args.review:
            return review(lessons, args.review.resolve())
        needed = segments(lessons)
        names = args.voice or [m["voice"] for m in bundled()] or [PATH_VOICE]
    rules = json.loads(PRONUNCIATION.read_text(encoding="utf-8"))["rules"]
    if not names:
        sys.exit("No voice bundled yet: pass --voice.")

    model, missing = None, False
    for name in names:
        folder = OUT / slug(name)
        manifest = load_manifest(folder, name)
        unused = sorted(set(manifest["segments"]) - set(needed))
        ready, todo = plan(needed, rules, folder, manifest)
        print(f"{name}: {len(needed)} segments, {len(ready)} ready, {len(todo)} missing or out of date, {len(unused)} unused")
        if args.check:
            for key in todo:
                print(f"  missing  {key}  {needed[key][:70]}")
            for key in unused:
                print(f"  unused   {key}  {manifest['segments'][key]['text'][:70]}")
            missing = missing or bool(todo)
            continue
        if todo:
            model = model or Voices()
            if name not in model.presets:
                sys.exit(f"Unknown voice {name!r}. Available: {', '.join(model.presets)}")
            model.generate(todo, needed, rules, folder, manifest)
        if args.prune:
            for key in unused:
                (folder / manifest["segments"].pop(key)["file"]).unlink(missing_ok=True)
            save(folder, manifest)
            print(f"  removed {len(unused)} unused segments")
    if args.check:
        sys.exit(1 if missing else 0)
    if not args.path:
        save_voices(names)


if __name__ == "__main__":
    main()
