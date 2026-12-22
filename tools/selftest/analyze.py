#!/usr/bin/env python3
"""Turns one self-test run into a short report, without anyone looking at every picture.

Usage: analyze.py <mc> <out dir>   (out dir holds client.log and screenshots/st-*.png)

What it checks, all plain arithmetic on pixels and log lines:
  * PASS/FAIL lines from the in-game test, and whether it finished at all (a crash names the step)
  * exceptions whose stack trace goes through Pets&Pals code
  * world-<species>.png against world-empty.png: is anything drawn where the pet stands?
  * any picture with missing-texture magenta, or an all-black frame
  * skins that look identical to the previous skin, Menagerie previews identical to the previous species
Writes report.md, flagged.txt and contact sheets (sheets/*.jpg, flagged pictures outlined red).
Exit code 1 when anything FAILs.
"""
import os
import re
import sys

from PIL import Image, ImageChops, ImageDraw

MC, OUT = sys.argv[1], sys.argv[2]
TAG = "[PNP-SELFTEST] "
fails, warns, passes = [], [], []
flagged = {}  # screenshot name -> reason


def flag(name, reason, level):
    flagged.setdefault(name, reason)
    (fails if level == "FAIL" else warns).append(f"{name}: {reason}")


# ---------------------------------------------------------------- log
log_path = os.path.join(OUT, "client.log")
log = open(log_path, errors="replace").read().splitlines() if os.path.exists(log_path) else []
done, last_step, state_info = None, None, None
for line in log:
    i = line.find(TAG)
    if i < 0:
        continue
    msg = line[i + len(TAG):].strip()
    if msg.startswith("PASS "):
        passes.append(msg[5:])
    elif msg.startswith("FAIL "):
        fails.append(msg[5:])
    elif msg.startswith("STEP "):
        last_step = msg[5:]
    elif msg.startswith("block states:"):
        state_info = msg
    elif msg.startswith("DONE "):
        done = msg
if not log:
    fails.append("no client log")
elif done is None:
    crash = ""
    cdir = os.path.join(OUT, "crash-reports")
    if os.path.isdir(cdir):
        for f in sorted(os.listdir(cdir)):
            text = open(os.path.join(cdir, f), errors="replace").read()
            m = re.search(r"Description: (.*)\n\n(.*)\n((?:\s+at .*\n){0,6})", text)
            if m:
                crash = f" - crash: {m.group(1)}: {m.group(2).strip()}\n" + m.group(3)
                # which block / entity it was busy with
                details = re.findall(r"^\t((?:Block|Block location|Block being tesselated|Entity Type|Entity ID|Entity's Exact location)\s*:.*)$", text, re.M)
                if details:
                    crash += "    details: " + " | ".join(d.strip() for d in details[:6]) + "\n"
    tail = [l for l in log if l.strip()][-8:]
    fails.append(f"client stopped before the test finished (last step: {last_step}){crash}"
                 + ("" if crash else "\n    log tail:\n      " + "\n      ".join(tail)))

# exceptions with Pets&Pals frames
seen = set()
for i, line in enumerate(log):
    if not re.search(r"(Exception|Error)(:|$)", line) or "\tat " in line or line.lstrip().startswith("at "):
        continue
    frames = []
    for nxt in log[i + 1:i + 40]:
        s = nxt.strip()
        if s.startswith("at ") or s.startswith("... ") or s.startswith("Caused by"):
            frames.append(s)
        else:
            break
    ours = [f for f in frames if "aaronateataco" in f]
    if not ours or TAG in line:
        continue
    head = re.sub(r"^.*?\]: ", "", line.strip())
    key = re.sub(r"\d+", "#", head)[:160] + ours[0]
    if key in seen:
        continue
    seen.add(key)
    fails.append(f"exception: {head[:240]}\n      {ours[0]}")

# ---------------------------------------------------------------- screenshots
sdir = os.path.join(OUT, "screenshots")
shots = {}
order = []
for f in sorted(os.listdir(sdir)) if os.path.isdir(sdir) else []:
    m = re.match(r"st-\d+-(.*)\.png$", f)
    if m:
        shots[m.group(1)] = os.path.join(sdir, f)
        order.append(m.group(1))


def load(name):
    return Image.open(shots[name]).convert("RGB")


def changed_fraction(a, b, box=(0.0, 0.0, 1.0, 1.0), threshold=40):
    if a.size != b.size:
        b = b.resize(a.size)
    w, h = a.size
    crop = (int(box[0] * w), int(box[1] * h), int(box[2] * w), int(box[3] * h))
    d = ImageChops.difference(a.crop(crop), b.crop(crop)).convert("L")
    hist = d.histogram()
    changed = sum(hist[threshold:])
    return changed / max(1, sum(hist))


PET_BOX = (0.2, 0.3, 0.8, 1.0)  # where the pet stands: centre, below the horizon (no clouds)
# one empty picture per camera: world- (first person), back- and front- (F5 views)
empties = {k: load(f"{k}-empty") for k in ("world", "back", "front") if f"{k}-empty" in shots}
prev_skin, prev_menagerie = {}, None
for name in order:
    img = load(name)
    small = img.resize((img.width // 4, img.height // 4))
    raw = small.tobytes()
    px = list(zip(raw[0::3], raw[1::3], raw[2::3]))
    # daylight and shading darken the missing texture, but red and blue stay equal with no green
    magenta = sum(1 for r, g, b in px if r > 90 and abs(r - b) <= 12 and g < r * 0.12) / len(px)
    lum = sum(r + g + b for r, g, b in px) / (3 * len(px))
    if magenta > 0.002:
        flag(name, f"missing texture (magenta on {magenta:.1%} of the picture)", "FAIL")
    if lum < 8:
        flag(name, "black frame", "FAIL")
    view = name.split("-")[0]
    if view in empties and not name.endswith("-empty"):
        box = PET_BOX if view == "world" else (0.05, 0.3, 0.95, 1.0)
        frac = changed_fraction(img, empties[view], box)
        # a small pet a few blocks away (a cod, a rabbit) is only ~100 pixels at 854x480
        if frac < 0.0002:
            where = {"world": "first person", "back": "F5 from behind", "front": "F5 from the front"}[view]
            flag(name, f"pet not visible ({where}; {frac:.3%} of the picture changed)", "FAIL")
    if name.startswith("skin-"):
        species = name.split("-")[1]
        if species in prev_skin and changed_fraction(img, prev_skin[species], PET_BOX, 25) < 0.0005:
            flag(name, "looks the same as the previous skin", "WARN")
        prev_skin[species] = img
    if name.startswith("menagerie-"):
        if prev_menagerie is not None and changed_fraction(img, prev_menagerie, threshold=25) < 0.0003:
            flag(name, "Menagerie preview looks the same as for the previous species", "WARN")
        prev_menagerie = img

# ---------------------------------------------------------------- contact sheets
os.makedirs(os.path.join(OUT, "sheets"), exist_ok=True)
groups = {}
for name in order:
    groups.setdefault(name.split("-")[0], []).append(name)
sheet_files = []
TW, TH, COLS, PER = 240, 135, 8, 64
for group, names in groups.items():
    for page in range(0, len(names), PER):
        chunk = names[page:page + PER]
        rows = (len(chunk) + COLS - 1) // COLS
        sheet = Image.new("RGB", (COLS * TW, rows * (TH + 14)), (30, 30, 30))
        draw = ImageDraw.Draw(sheet)
        for i, name in enumerate(chunk):
            x, y = (i % COLS) * TW, (i // COLS) * (TH + 14)
            picture = load(name)
            if group == "outfit":  # hats are tiny: show just the middle, where the pet stands
                w, h = picture.size
                picture = picture.crop((w * 3 // 8, h * 3 // 8, w * 5 // 8, h * 5 // 8))
            sheet.paste(picture.resize((TW, TH)), (x, y))
            if name in flagged:
                draw.rectangle([x, y, x + TW - 1, y + TH - 1], outline=(255, 0, 0), width=4)
            draw.text((x + 3, y + TH + 1), name[:38], fill=(255, 80, 80) if name in flagged else (230, 230, 230))
        path = os.path.join(OUT, "sheets", f"{MC}-{group}-{page // PER + 1}.jpg")
        sheet.save(path, quality=70)
        sheet_files.append(path)

# ---------------------------------------------------------------- report
status = "FAILED" if fails else "passed"
lines = [f"## Self-test {MC}: {status}", "",
         f"{len(passes)} checks passed, {len(fails)} failed, {len(warns)} warnings, {len(shots)} screenshots."
         + (f" In-game: `{done}`" if done else "") + (f" ({state_info})" if state_info else ""), ""]
if fails:
    lines += ["### Failures", ""] + [f"- {f}" for f in fails] + [""]
if warns:
    lines += ["### Warnings (worth a look)", ""] + [f"- {w}" for w in warns] + [""]
# the game's own ERROR lines (resource loading, shaders, models...), which often explain a crash
errors = []
for line in log:
    # "No data fixer registered" is expected for a mod's entity types: not worth a line
    if re.search(r"/(ERROR|FATAL)\]", line) and TAG not in line and "No data fixer registered" not in line:
        text = re.sub(r"^\[[^\]]*\] ?", "", line.strip())[:220]
        if text not in errors:
            errors.append(text)
missing = sorted({m.group(1) for line in log for m in [re.search(r"Missing resource (\S+)", line)] if m})
if missing:
    lines += ["### Missing textures and files", ""] + [f"- {m}" for m in missing] + [""]
if errors and (fails or warns):
    lines += [f"### Game errors in the log ({len(errors)}, first 40)", "", "```"] + errors[:40] + ["```", ""]
# the server's side of the connection, when joining went wrong
srv = os.path.join(OUT, "server.log")
if any(f.startswith("join") for f in fails) and os.path.exists(srv):
    keep = [l.strip()[:200] for l in open(srv, errors="replace")
            if re.search(r"Done \(|logged in|lost connection|Disconnect|kick|ERROR|Exception|Starting minecraft", l)]
    lines += ["### Server log (connection lines)", "", "```"] + (keep[-25:] or ["(nothing: did the server start?)"]) + ["```", ""]
report = "\n".join(lines)
open(os.path.join(OUT, "report.md"), "w").write(report)
with open(os.path.join(OUT, "flagged.txt"), "w") as fh:
    for name, why in flagged.items():
        fh.write(f"{shots[name]}\t{why}\n")
print(report)
sys.exit(1 if fails else 0)
