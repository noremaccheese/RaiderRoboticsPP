#!/usr/bin/env python3
"""Generate a controller-map HTML page for every OpMode that reads a gamepad.

Output: docs/controls/<opmode>.html, plus docs/controls/index.html linking them all.

Two sources are combined for each OpMode:

  * The class's javadoc <pre> table gives the wording, one row per input:
        right / left bumper          intake in / out (hold)
        gamepad 2 x / y / a          flower push / up / down
    A row may start with "gamepad N"; otherwise the gamepad is the one the javadoc
    prose names ("Controls (gamepad1)"), or gamepad 1.
  * The code gives the truth: every gamepadN.<input> it reads, including reads made
    by a helper it hands the gamepad to (aim.update(gamepad2)). The way an input is
    read says how it is used: xWasPressed() is a tap, right_bumper is a hold,
    left_stick_y and right_trigger are analog.

Where the two disagree the page says so, and so does this script's output:
an input the code reads but the table leaves out, or one the table lists but the
code never reads.

    python3 tools/generate_controls_docs.py            # write the pages
    python3 tools/generate_controls_docs.py --check    # exit 1 if a page is stale
"""

import html
import re
import sys
from pathlib import Path

from lintcommon import REPO_ROOT, strip_comments

JAVA_DIR = REPO_ROOT / "TeamCode" / "src" / "main" / "java"
OPMODE_DIR = JAVA_DIR / "org" / "firstinspires" / "ftc" / "teamcode"
OUT_DIR = REPO_ROOT / "docs" / "controls"

OPMODE_ANNOTATION = re.compile(r'@(TeleOp|Autonomous|Utility)\b(?:\s*\(([^)]*)\))?')
NAME_ARG = re.compile(r'\bname\s*=\s*"((?:[^"\\]|\\.)*)"')
GROUP_ARG = re.compile(r'\bgroup\s*=\s*"((?:[^"\\]|\\.)*)"')

# ---------------------------------------------------------------------------
# Buttons
# ---------------------------------------------------------------------------

# Canonical id -> (chip text, long name). FTC names first, PlayStation second where
# they differ, because the code says "a" and the controller in hand says a cross.
BUTTONS = {
    "a": ("✕ A", "A / cross"),
    "b": ("○ B", "B / circle"),
    "x": ("□ X", "X / square"),
    "y": ("△ Y", "Y / triangle"),
    "dpad_up": ("D-pad ↑", "D-pad up"),
    "dpad_down": ("D-pad ↓", "D-pad down"),
    "dpad_left": ("D-pad ←", "D-pad left"),
    "dpad_right": ("D-pad →", "D-pad right"),
    "left_bumper": ("LB", "Left bumper (L1)"),
    "right_bumper": ("RB", "Right bumper (R1)"),
    "left_trigger": ("LT", "Left trigger (L2)"),
    "right_trigger": ("RT", "Right trigger (R2)"),
    "left_stick": ("Left stick", "Left stick"),
    "right_stick": ("Right stick", "Right stick"),
    "left_stick_button": ("L3 click", "Left stick click (L3)"),
    "right_stick_button": ("R3 click", "Right stick click (R3)"),
    "back": ("Share", "Share / back"),
    "start": ("Options", "Options / start"),
    "guide": ("PS", "PS / guide"),
    "touchpad": ("Touchpad", "Touchpad"),
}

# Gamepad field and method names in the SDK that are aliases of a canonical button.
ALIASES = {
    "share": "back",
    "options": "start",
    "ps": "guide",
    "cross": "a",
    "circle": "b",
    "square": "x",
    "triangle": "y",
    "left_stick_x": "left_stick",
    "left_stick_y": "left_stick",
    "right_stick_x": "right_stick",
    "right_stick_y": "right_stick",
}

# Gamepad members that are not inputs.
NOT_INPUTS = {"setTriggerThreshold", "rumble", "rumbleBlips", "setLedColor", "runLedEffect",
              "runRumbleEffect", "stopRumble", "isRumbling", "id", "type", "getGamepadId",
              "copy", "fromByteArray", "toByteArray", "reset", "getUser", "atRest"}

TAP, HOLD, ANALOG = "tap", "hold", "analog"
KIND_LABEL = {TAP: "Tap", HOLD: "Hold", ANALOG: "Analog"}


def camel_to_snake(name):
    return re.sub(r"(?<=[a-z0-9])([A-Z])", r"_\1", name).lower()


def classify_member(member):
    """(canonical button, kind) for one gamepad member, or None if it is not an input."""
    if member in NOT_INPUTS:
        return None
    kind = HOLD
    m = re.fullmatch(r"(\w+?)Was(Pressed|Released)", member)
    if m:
        member, kind = m.group(1), TAP
    name = camel_to_snake(member)
    if name.endswith("_pressed") and "trigger" in name:
        name = name[: -len("_pressed")]
    elif name in ("left_trigger", "right_trigger") or name.endswith(("_stick_x", "_stick_y")):
        kind = ANALOG
    if name.startswith("touchpad"):
        name = "touchpad"
    name = ALIASES.get(name, name)
    if name not in BUTTONS:
        return None
    return name, kind


# ---------------------------------------------------------------------------
# Code scan
# ---------------------------------------------------------------------------

def class_index():
    """Simple class name -> path, for following a gamepad into a helper class."""
    return {p.stem: p for p in JAVA_DIR.rglob("*.java")}


def reads_in(code, var):
    """{button: set(kinds)} for every <var>.<member> read in code."""
    out = {}
    for m in re.finditer(r"\b" + re.escape(var) + r"\s*\.\s*(\w+)", code):
        hit = classify_member(m.group(1))
        if hit:
            out.setdefault(hit[0], set()).add(hit[1])
    return out


def merge(into, more):
    for button, kinds in more.items():
        into.setdefault(button, set()).update(kinds)


def helper_reads(code, pad_var, classes):
    """Reads made by helpers this code hands the gamepad to, as in aim.update(gamepad2)
    or shooter.update(gamepad1, x, y)."""
    out = {}
    for m in re.finditer(r"\b(\w+)\s*\.\s*\w+\s*\((?:[^()]*,)?\s*" + pad_var + r"\s*[,)]", code):
        var = m.group(1)
        decl = re.search(r"\b([A-Z]\w*)\s+" + re.escape(var) + r"\s*[;=]", code)
        if not decl or decl.group(1) not in classes:
            continue
        helper = strip_comments(classes[decl.group(1)].read_text())
        for param in set(re.findall(r"\bGamepad\s+(\w+)", helper)):
            merge(out, reads_in(helper, param))
    return out


def scan_code(code, classes):
    """{pad number: {button: set(kinds)}}."""
    pads = {}
    for n in (1, 2):
        reads = reads_in(code, f"gamepad{n}")
        merge(reads, helper_reads(code, f"gamepad{n}", classes))
        if reads:
            pads[n] = reads
    return pads


# ---------------------------------------------------------------------------
# Javadoc table
# ---------------------------------------------------------------------------

def class_javadoc(src, class_offset):
    """The last /** ... */ before the class declaration, with the leading stars removed."""
    start = src.rfind("/**", 0, class_offset)
    if start < 0:
        return ""
    end = src.find("*/", start)
    if end < 0 or end > class_offset:
        return ""
    body = src[start + 3 : end]
    return "\n".join(re.sub(r"^\s*\* ?", "", line) for line in body.splitlines())


def parse_inputs(phrase):
    """The buttons named by a table row's left column, or None if it can't be read."""
    p = phrase.lower().strip()
    if "dpad" in p or "d-pad" in p:
        return ["dpad_" + d for d in re.findall(r"\b(up|down|left|right)\b", p)] or None
    for noun, suffix in (("trigger", "_trigger"), ("bumper", "_bumper"),
                         ("stick click", "_stick_button"), ("stick button", "_stick_button")):
        if noun in p:
            return [side + suffix for side in re.findall(r"\b(left|right)\b", p)] or None
    if p == "sticks":
        return ["left_stick", "right_stick"]
    if "stick" in p:
        out = []
        for part in p.split("/"):
            side = re.search(r"\b(left|right)\b", part)
            if not side:
                return None
            out.append(side.group(1) + "_stick")
        return out
    out = []
    for part in p.split("/"):
        token = part.strip()
        token = ALIASES.get(token, token)
        if token not in BUTTONS:
            return None
        out.append(token)
    return out


def split_action(action, count):
    """One label per button for a row like "intake in / out" over two buttons."""
    if count == 1:
        return [action]
    pm = re.search(r"\+\s*/\s*-\s*(\S+)", action)
    if pm and count == 2:
        head = action[: pm.start()].rstrip()
        return [f"{head} +{pm.group(1)}", f"{head} −{pm.group(1)}"]
    chunks = [c.strip() for c in action.split(" / ")]
    if len(chunks) != count:
        return [action] * count
    # "select BLOCK / LAUNCH / DOWN and move the gate there": the words after the last
    # option belong to every option, when the options in between are single words.
    suffix = ""
    last = chunks[-1].split()
    if len(last) > 1 and all(len(c.split()) == 1 for c in chunks[1:-1]) and len(chunks[0].split()) <= 2:
        suffix, chunks[-1] = " ".join(last[1:]), last[0]
    words = chunks[0].split()
    prefix = " ".join(words[:-1])
    if prefix.endswith(","):  # "drive, strafe / turn" lists two things, no shared head
        prefix = ""
    out = [chunks[0]]
    for chunk in chunks[1:]:
        out.append(f"{prefix} {chunk}".strip() if prefix and len(chunk.split()) <= 2 else chunk)
    return [f"{o} {suffix}".strip() for o in out]


def tidy(text):
    """Typographic touch-ups for display only."""
    text = text.replace("->", "→")
    return re.sub(r"(?<=\s)-(?=\s|$)", "−", text)


def parse_table(doc):
    """[(pad, [buttons] or None, input text, action, note, hold)] from the javadoc's <pre> blocks."""
    default_pad = 1
    pm = re.search(r"\(\s*gamepad\s*([12])\s*\)", doc)
    if pm:
        default_pad = int(pm.group(1))
    rows = []
    for block in re.findall(r"<pre>(.*?)</pre>", doc, re.S):
        lines = [l for l in block.splitlines() if l.strip()]
        if not lines:
            continue
        indent = min(len(l) - len(l.lstrip()) for l in lines)
        for line in lines:
            if len(line) - len(line.lstrip()) > indent + 2 and rows:
                pad, buttons, text, action, note, hold = rows[-1]
                extra = re.sub(r"^\((.*)\)$", r"\1", line.strip())
                rows[-1] = (pad, buttons, text, action, f"{note} {extra}".strip(), hold)
                continue
            parts = re.split(r"\s{2,}", line.strip(), maxsplit=1)
            if len(parts) < 2:
                continue
            text, action = parts
            pad = default_pad
            gm = re.match(r"gamepad\s*([12])\s+", text, re.I)
            if gm:
                pad, text = int(gm.group(1)), text[gm.end():]
            # "(hold)" may sit on either column, or the input may read "hold right stick click".
            hold = bool(re.search(r"\(hold\)", text + action, re.I) or re.match(r"hold\s", text, re.I))
            text = re.sub(r"^hold\s+|\s*\(hold\)", "", text, flags=re.I)
            action = re.sub(r"\s*\(hold\)", "", action, flags=re.I)
            note = ""
            nm = re.search(r"\s*\(([^()]*)\)\s*$", action)
            if nm:
                note, action = nm.group(1), action[: nm.start()]
            rows.append((pad, parse_inputs(text), text, action.strip(), note, hold))
    return rows


def prose(doc):
    """The javadoc's description, minus the tables, as short plain paragraphs."""
    text = re.sub(r"<pre>.*?</pre>", "", doc, flags=re.S)
    text = re.sub(r"\{@(?:link|code|linkplain)\s+([^}]*)\}",
                  lambda m: m.group(1).split()[-1].split("#")[-1].lstrip("#"), text)
    text = re.sub(r"(?im)^\s*@\w+.*$", "", text)
    paras = []
    for chunk in re.split(r"<p>|\n\s*\n", text):
        chunk = re.sub(r"<[^>]+>", "", chunk)
        chunk = re.sub(r"\s*Map: docs/\S+", "", chunk)
        chunk = " ".join(chunk.split())
        if chunk and not re.fullmatch(r"Controls.*:", chunk):
            paras.append(chunk)
    return paras


# ---------------------------------------------------------------------------
# OpModes
# ---------------------------------------------------------------------------

class Control:
    def __init__(self, button, label, note, kinds, source):
        self.button = button
        self.label = label
        self.note = note
        self.kinds = kinds          # set of TAP / HOLD / ANALOG
        self.source = source        # "both", "code" (undocumented) or "doc" (code never reads it)


class OpMode:
    def __init__(self, path, kind, name, group, doc, pads, unparsed):
        self.path = path
        self.kind = kind
        self.name = name
        self.group = group
        self.doc = doc
        self.pads = pads            # {pad: [Control]}
        self.unparsed = unparsed    # table rows whose inputs could not be read

    @property
    def slug(self):
        return re.sub(r"[^a-z0-9]+", "-", self.name.lower()).strip("-")

    def problems(self):
        out = []
        for pad, controls in sorted(self.pads.items()):
            for c in controls:
                if c.source == "code":
                    out.append(f"gamepad {pad} {BUTTONS[c.button][1]}: read by the code, missing from the javadoc table")
                elif c.source == "doc":
                    out.append(f"gamepad {pad} {BUTTONS[c.button][1]}: in the javadoc table, never read by the code")
        for text in self.unparsed:
            out.append(f"could not read the input in table row \"{text}\"")
        return out


def load_opmode(path, classes):
    raw = path.read_text()
    code = strip_comments(raw)
    ann = OPMODE_ANNOTATION.search(code)
    if not ann or re.search(r"@Disabled\b", code[: code.find("class ", ann.end())]):
        return None
    cls = re.search(r"\bclass\s+(\w+)", code[ann.end():])
    args = ann.group(2) or ""
    name = (NAME_ARG.search(args) or [None, None])[1] or (cls.group(1) if cls else path.stem)
    group = (GROUP_ARG.search(args) or [None, None])[1] or ann.group(1)
    doc = class_javadoc(raw, ann.start())

    code_pads = scan_code(code, classes)
    rows = parse_table(doc)
    if not code_pads and not rows:
        return None

    pads = {}
    seen = set()
    unparsed = []
    for pad, buttons, text, action, note, hold in rows:
        if buttons is None:
            unparsed.append(text)
            continue
        for button, label in zip(buttons, split_action(action, len(buttons))):
            if (pad, button) in seen:
                continue
            seen.add((pad, button))
            kinds = set(code_pads.get(pad, {}).get(button, set()))
            source = "both" if kinds else "doc"
            if not kinds:
                kinds = {HOLD if hold else TAP}
            pads.setdefault(pad, []).append(Control(button, label, note, kinds, source))
    for pad, reads in code_pads.items():
        for button, kinds in reads.items():
            if (pad, button) not in seen:
                pads.setdefault(pad, []).append(Control(button, "", "", set(kinds), "code"))
    return OpMode(path, ann.group(1), name, group, doc, pads, unparsed)


def load_all():
    classes = class_index()
    out = []
    for path in sorted(OPMODE_DIR.rglob("*.java")):
        op = load_opmode(path, classes)
        if op:
            out.append(op)
    return out


# ---------------------------------------------------------------------------
# Controller drawing
# ---------------------------------------------------------------------------

# Anchor point of each button in the controller's 520 x 330 viewBox, and the side of
# the page its callout sits on.
ANCHOR = {
    "left_trigger": (112, 22, "L"), "right_trigger": (408, 22, "R"),
    "left_bumper": (112, 50, "L"), "right_bumper": (408, 50, "R"),
    "back": (166, 92, "L"), "start": (354, 92, "R"),
    "touchpad": (260, 100, None), "guide": (260, 196, None),
    "dpad_up": (112, 112, "L"), "dpad_left": (84, 140, "L"),
    "dpad_right": (140, 140, "L"), "dpad_down": (112, 168, "L"),
    "y": (408, 110, "R"), "x": (378, 140, "R"), "b": (438, 140, "R"), "a": (408, 170, "R"),
    "left_stick": (186, 214, "L"), "left_stick_button": (186, 214, "L"),
    "right_stick": (334, 214, "R"), "right_stick_button": (334, 214, "R"),
}

BODY = ("M 130 66 L 390 66 C 452 66 486 92 498 146 C 514 214 516 268 498 304 "
        "C 484 330 448 332 430 308 L 396 264 C 386 252 374 248 358 248 L 162 248 "
        "C 146 248 134 252 124 264 L 90 308 C 72 332 36 330 22 304 C 4 268 6 214 22 146 "
        "C 34 92 68 66 130 66 Z")


def svg_controller(pad, used):
    """Inline SVG of a PlayStation-style pad; each used button gets data-btn and a kind class."""

    def cls(button):
        c = used.get(button)
        if not c:
            return "btn off"
        return f"btn on k-{primary_kind(c.kinds)} src-{c.source}"

    def attrs(button):
        c = used.get(button)
        base = f'class="{cls(button)}"'
        if c:
            base += f' data-btn="p{pad}-{button}"'
        return base

    def stick(button, cx, cy):
        click = f"{button}_button"
        c_stick, c_click = used.get(button), used.get(click)
        ring = f'<circle {attrs(button)} cx="{cx}" cy="{cy}" r="30"/>'
        cap_attrs = attrs(click) if c_click else 'class="btn off cap"'
        cap = f'<circle {cap_attrs} cx="{cx}" cy="{cy}" r="17"/>'
        cap_label = f'<text class="glyph" x="{cx}" y="{cy + 4}">{"L3" if "left" in button else "R3"}</text>'
        return ring + cap + cap_label

    parts = [f'<svg class="pad" viewBox="0 0 520 336" role="img" aria-label="Gamepad {pad} layout">',
             f'<path class="body" d="{BODY}"/>']
    for side, x in (("left", 70), ("right", 366)):
        parts.append(f'<rect {attrs(side + "_trigger")} x="{x}" y="8" width="84" height="28" rx="9"/>')
        parts.append(f'<text class="glyph" x="{x + 42}" y="27">{"L2" if side == "left" else "R2"}</text>')
        parts.append(f'<rect {attrs(side + "_bumper")} x="{x}" y="41" width="84" height="18" rx="8"/>')
        parts.append(f'<text class="glyph sm" x="{x + 42}" y="54">{"L1" if side == "left" else "R1"}</text>')
    parts.append(f'<rect {attrs("touchpad")} x="196" y="76" width="128" height="62" rx="10"/>')
    parts.append(f'<rect {attrs("back")} x="158" y="82" width="16" height="22" rx="6"/>')
    parts.append(f'<rect {attrs("start")} x="346" y="82" width="16" height="22" rx="6"/>')
    parts.append(f'<circle {attrs("guide")} cx="260" cy="196" r="11"/>')
    dpad = {"up": (99, 99, "▲"), "down": (99, 155, "▼"), "left": (71, 127, "◀"), "right": (127, 127, "▶")}
    for d, (x, y, ch) in dpad.items():
        # Glyph right after its button, so the CSS can fade both when the button is unused.
        parts.append(f'<rect {attrs("dpad_" + d)} x="{x}" y="{y}" width="26" height="26" rx="5"/>')
        parts.append(f'<text class="glyph sm" x="{x + 13}" y="{y + 18}">{ch}</text>')
    face = {"y": ("△", 408, 110), "x": ("□", 378, 140), "b": ("○", 438, 140), "a": ("✕", 408, 170)}
    for button, (glyph, cx, cy) in face.items():
        parts.append(f'<circle {attrs(button)} cx="{cx}" cy="{cy}" r="15"/>')
        parts.append(f'<text class="glyph" x="{cx}" y="{cy + 5}">{glyph}</text>')
    parts.append(stick("left_stick", 186, 214))
    parts.append(stick("right_stick", 334, 214))
    parts.append("</svg>")
    return "".join(parts)


def primary_kind(kinds):
    for k in (ANALOG, HOLD, TAP):
        if k in kinds:
            return k
    return TAP


# ---------------------------------------------------------------------------
# HTML
# ---------------------------------------------------------------------------

CSS = """
:root{--bg:#f6f5f1;--card:#fff;--ink:#1d1d1b;--mute:#6b6a64;--line:#dcd9d0;--body:#e9e7e0;--off:#d4d1c8;
--tap:#2563c9;--tap-bg:#dbe6fa;--hold:#1d8a4e;--hold-bg:#d6f0e0;--analog:#7a3fc4;--analog-bg:#e9ddfa;
--warn:#b45309;--warn-bg:#fdf0d8;--err:#b42318;--err-bg:#fde3e0}
@media (prefers-color-scheme:dark){:root{--bg:#16171a;--card:#1f2125;--ink:#ecebe6;--mute:#9a9992;--line:#34363b;
--body:#2a2c31;--off:#3b3e44;--tap:#7aa7ff;--tap-bg:#20304f;--hold:#5fd08f;--hold-bg:#183526;--analog:#b98cff;
--analog-bg:#2f2346;--warn:#f0b35a;--warn-bg:#3a2c14;--err:#ff8a7a;--err-bg:#3d1d1a}}
*{box-sizing:border-box}
body{margin:0;background:var(--bg);color:var(--ink);font:15px/1.45 ui-sans-serif,system-ui,-apple-system,"Segoe UI",sans-serif}
main{max-width:1180px;margin:0 auto;padding:28px 24px 60px}
a{color:var(--tap)}
header.top{display:flex;flex-wrap:wrap;align-items:baseline;gap:6px 14px;margin-bottom:6px}
header.top h1{font-size:28px;margin:0;letter-spacing:-.01em}
.crumb{font-size:13px;color:var(--mute);margin-bottom:10px}
.pill{font-size:12px;font-weight:600;padding:2px 9px;border-radius:99px;background:var(--body);color:var(--mute)}
.about{color:var(--mute);max-width:78ch;margin:8px 0 0}
.about p{margin:0 0 6px}
details.about summary{cursor:pointer;font-size:13px}
.legend{display:flex;flex-wrap:wrap;gap:8px 18px;font-size:13px;color:var(--mute);margin:18px 0 0}
.legend span{display:inline-flex;align-items:center;gap:6px}
.sw{width:14px;height:14px;border-radius:4px;border:2px solid}
.sw.tap{background:var(--tap-bg);border-color:var(--tap)}.sw.hold{background:var(--hold-bg);border-color:var(--hold)}
.sw.analog{background:var(--analog-bg);border-color:var(--analog)}.sw.warn{background:var(--warn-bg);border-color:var(--warn);border-style:dashed}
.problems{margin:18px 0 0;padding:12px 16px;border-radius:10px;background:var(--warn-bg);color:var(--warn);font-size:14px}
.problems b{display:block;margin-bottom:4px}
.problems ul{margin:0;padding-left:18px}
section.gp{background:var(--card);border:1px solid var(--line);border-radius:16px;margin-top:22px;padding:18px 20px 22px}
section.gp h2{margin:0 0 4px;font-size:19px}
section.gp h2 small{font-weight:500;color:var(--mute);font-size:14px;margin-left:8px}
.map{position:relative;display:grid;grid-template-columns:minmax(260px,1fr) minmax(340px,500px) minmax(260px,1fr);gap:0 28px;align-items:center;margin-top:6px}
.map svg.leaders{position:absolute;inset:0;width:100%;height:100%;pointer-events:none;overflow:visible}
.leaders path{fill:none;stroke:var(--line);stroke-width:1.5}
.leaders circle{fill:var(--mute)}
.leaders .hot path{stroke:var(--ink);stroke-width:2.5}.leaders .hot circle{fill:var(--ink)}
ul.co{list-style:none;margin:0;padding:0;display:flex;flex-direction:column;gap:2px}
ul.co.L{text-align:right}
ul.co li{position:relative;padding:5px 10px;border-radius:8px;border:1px solid transparent;cursor:default;transition:background .12s}
ul.co li.hot{background:var(--body)}
.chip{display:inline-block;font-size:12px;font-weight:700;padding:1px 7px;border-radius:6px;white-space:nowrap;vertical-align:1px}
.k-tap .chip,li.k-tap .chip{background:var(--tap-bg);color:var(--tap)}
li.k-hold .chip{background:var(--hold-bg);color:var(--hold)}
li.k-analog .chip{background:var(--analog-bg);color:var(--analog)}
.kind{font-size:10px;text-transform:uppercase;letter-spacing:.06em;color:var(--mute);margin:0 5px}
.lbl{font-weight:600}
.note{display:block;font-size:13px;color:var(--mute)}
li.src-code{border-style:dashed;border-color:var(--warn);background:var(--warn-bg)}
li.src-doc{border-style:dashed;border-color:var(--err);background:var(--err-bg)}
li.src-doc .lbl{text-decoration:line-through}
.flag{display:block;font-size:12px;font-weight:600;margin-top:2px}
li.src-code .flag{color:var(--warn)}li.src-doc .flag{color:var(--err)}
svg.pad{width:100%;height:auto;display:block}
svg.pad .body{fill:var(--body);stroke:var(--off);stroke-width:2}
svg.pad .btn{stroke-width:2.5;transition:stroke-width .12s}
svg.pad .btn.off{fill:var(--body);stroke:var(--off);stroke-width:1.5;opacity:.55}
svg.pad .btn.on{filter:drop-shadow(0 1px 1.5px rgba(0,0,0,.25))}
svg.pad .k-tap{fill:var(--tap-bg);stroke:var(--tap)}
svg.pad .k-hold{fill:var(--hold-bg);stroke:var(--hold)}
svg.pad .k-analog{fill:var(--analog-bg);stroke:var(--analog)}
svg.pad .src-code{stroke:var(--warn);fill:var(--warn-bg);stroke-dasharray:5 3}
svg.pad .src-doc{stroke:var(--err);fill:var(--err-bg);stroke-dasharray:5 3}
svg.pad .btn.hot{stroke-width:5}
svg.pad .glyph{font-size:13px;font-weight:700;text-anchor:middle;fill:var(--mute);pointer-events:none}
svg.pad .glyph.sm{font-size:10px}
svg.pad .off + .glyph{opacity:.45}
footer{margin-top:30px;font-size:12px;color:var(--mute)}
code{font:12px ui-monospace,SFMono-Regular,Menlo,monospace}
@media (max-width:860px){.map{grid-template-columns:1fr;gap:12px}.map svg.leaders{display:none}
ul.co.L{text-align:left}.map .padwrap{order:-1;max-width:420px;margin:0 auto}}
@media print{:root{--bg:#fff;--card:#fff;--ink:#000;--mute:#444;--line:#bbb;--body:#eee;--off:#bbb}
main{padding:0;max-width:none}section.gp{break-inside:avoid;border:none;padding:0;margin-top:14px}
.problems,details.about,footer{display:none}}
/* index */
.grp h2{font-size:15px;text-transform:uppercase;letter-spacing:.08em;color:var(--mute);margin:28px 0 10px}
.cards{display:grid;grid-template-columns:repeat(auto-fill,minmax(250px,1fr));gap:12px}
.card{display:block;text-decoration:none;color:inherit;background:var(--card);border:1px solid var(--line);border-radius:12px;padding:14px 16px}
.card:hover{border-color:var(--ink)}
.card b{display:block;font-size:16px}
.card span{font-size:13px;color:var(--mute)}
.card .w{color:var(--warn);font-weight:600}
"""

# RaiderRoboticsPP look, so these maps can't be mistaken for another team's.
# Tap / hold / analog colors are left alone: they mean the same thing everywhere.
TEAM = "Raider Robotics"
CSS += """
:root{--brand:#0891b2;--brand-ink:#fff;--band-1:#0e7490;--band-2:#06b6d4;--bg:#eef7f9;--body:#d8e9ee;
--off:#b7d0d8;--line:#cde3e9}
@media (prefers-color-scheme:dark){:root{--brand:#22d3ee;--brand-ink:#062a33;--bg:#0f1719;--card:#162125;
--body:#1f3036;--off:#2f474f;--line:#263a40}}
a{color:var(--brand)}
.brand{background:linear-gradient(90deg,var(--band-1),var(--band-2));color:#fff;font-weight:700;
letter-spacing:.08em;text-transform:uppercase;font-size:12px;padding:8px 24px}
.brand span{opacity:.75;font-weight:500;margin-left:10px;letter-spacing:.04em;text-transform:none}
header.top h1{color:var(--brand)}
.pill{background:var(--brand);color:var(--brand-ink)}
section.gp{border-top:4px solid var(--brand)}
.card{border-left:4px solid var(--brand)}
.card:hover{border-color:var(--brand)}
@media print{.brand{background:none;color:#000;padding:0 0 8px}}
"""

BRAND = f'<div class="brand">{TEAM}<span>RaiderRoboticsPP controller maps</span></div>'

JS = """
(function(){
  function draw(){
    document.querySelectorAll('.map').forEach(function(map){
      var svg = map.querySelector('svg.leaders');
      svg.innerHTML = '';
      if (getComputedStyle(svg).display === 'none') return;
      var box = map.getBoundingClientRect();
      map.querySelectorAll('ul.co li').forEach(function(li){
        var target = map.querySelector('svg.pad [data-btn="' + li.dataset.btn + '"]');
        if (!target) return;
        var a = li.getBoundingClientRect(), b = target.getBoundingClientRect();
        var left = li.parentNode.classList.contains('L');
        var pad = map.querySelector('.padwrap').getBoundingClientRect();
        var x1 = (left ? a.right : a.left) - box.left, y1 = a.top + a.height / 2 - box.top;
        var x2 = b.left + b.width / 2 - box.left, y2 = b.top + b.height / 2 - box.top;
        // Run flat to the controller's edge, then bend to the button.
        var xm = (left ? pad.left + 8 : pad.right - 8) - box.left;
        // Stop at the button's edge so the glyph stays readable.
        var hw = b.width / 2 + 2, hh = b.height / 2 + 2, dx = xm - x2, dy = y1 - y2;
        var t = Math.min(dx ? hw / Math.abs(dx) : 1e9, dy ? hh / Math.abs(dy) : 1e9, 1);
        x2 += dx * t; y2 += dy * t;
        var g = document.createElementNS('http://www.w3.org/2000/svg', 'g');
        g.dataset.btn = li.dataset.btn;
        g.innerHTML = '<path d="M'+x1+' '+y1+' H'+xm+' L'+x2+' '+y2+'"/><circle cx="'+x2+'" cy="'+y2+'" r="3"/>';
        svg.appendChild(g);
      });
    });
  }
  function hot(btn, on){
    document.querySelectorAll('[data-btn="' + btn + '"]').forEach(function(el){ el.classList.toggle('hot', on); });
  }
  document.addEventListener('mouseover', function(e){
    var el = e.target.closest('[data-btn]'); if (el) hot(el.dataset.btn, true);
  });
  document.addEventListener('mouseout', function(e){
    var el = e.target.closest('[data-btn]'); if (el) hot(el.dataset.btn, false);
  });
  window.addEventListener('resize', draw);
  window.addEventListener('load', draw);
})();
"""

KIND_ORDER = {"L": 0, "R": 1}


def esc(s):
    return html.escape(s, quote=True)


def callout(pad, c):
    chip, long_name = BUTTONS[c.button]
    kind = primary_kind(c.kinds)
    kinds = " + ".join(KIND_LABEL[k] for k in (TAP, HOLD, ANALOG) if k in c.kinds)
    label = tidy(c.label) if c.label else ""
    flag = ""
    if c.source == "doc":
        flag = '<span class="flag">Code never reads this</span>'
    note = f'<span class="note">{esc(c.note)}</span>' if c.note else ""
    return (f'<li class="k-{kind} src-{c.source}" data-btn="p{pad}-{c.button}" title="{esc(long_name)}">'
            f'<span class="chip">{esc(chip)}</span>{" <span class=lbl>" + esc(label) + "</span>" if label else ""}'
            f'<span class="kind">{kinds}</span>{note}{flag}</li>')


def place(controls):
    """Split controls into left and right callout columns, each sorted top to bottom."""
    left, right = [], []
    for c in controls:
        side = ANCHOR[c.button][2]
        if side is None:  # centre buttons go to whichever column is shorter
            side = "L" if len(left) <= len(right) else "R"
        (left if side == "L" else right).append(c)
    key = lambda c: (ANCHOR[c.button][1], ANCHOR[c.button][0])
    return sorted(left, key=key), sorted(right, key=key)


def pad_section(pad, controls, pad_count):
    used = {c.button: c for c in controls}
    left, right = place(controls)
    role = f"{len(controls)} control{'s' if len(controls) != 1 else ''}"
    title = f"Gamepad {pad}" if pad_count > 1 else f"Gamepad {pad} <small>one driver</small>"
    return (f'<section class="gp"><h2>{title} <small>{role}</small></h2><div class="map">'
            f'<ul class="co L">{"".join(callout(pad, c) for c in left)}</ul>'
            f'<div class="padwrap">{svg_controller(pad, used)}</div>'
            f'<ul class="co R">{"".join(callout(pad, c) for c in right)}</ul>'
            f'<svg class="leaders" aria-hidden="true"></svg></div></section>')


def page(op):
    rel = op.path.relative_to(REPO_ROOT).as_posix()
    paras = prose(op.doc)
    about = ""
    if paras:
        body = "".join(f"<p>{esc(p)}</p>" for p in paras)
        about = (f'<div class="about">{body}</div>' if len(" ".join(paras)) < 360 else
                 f'<details class="about"><summary>About this OpMode</summary>{body}</details>')
    problems = op.problems()
    warn = ""
    if problems:
        items = "".join(f"<li>{esc(p)}</li>" for p in problems)
        warn = (f'<div class="problems"><b>The javadoc and the code disagree</b>'
                f'<ul>{items}</ul></div>')
    pads = "".join(pad_section(p, cs, len(op.pads)) for p, cs in sorted(op.pads.items()))
    pads_label = " + ".join(f"gamepad {p}" for p in sorted(op.pads))
    return f"""<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>{esc(op.name)} controls · {TEAM}</title><style>{CSS}</style></head>
<body>{BRAND}<main>
<div class="crumb"><a href="index.html">All OpModes</a></div>
<header class="top"><h1>{esc(op.name)}</h1><span class="pill">{esc(op.kind)} &middot; {esc(op.group)}</span>
<span class="pill">{esc(pads_label)}</span></header>
{about}
<div class="legend"><span><i class="sw tap"></i>Tap (once per press)</span><span><i class="sw hold"></i>Hold (acts while down)</span>
<span><i class="sw analog"></i>Analog (how far you push)</span>{'<span><i class="sw warn"></i>Docs and code disagree</span>' if problems else ''}</div>
{warn}
{pads}
<footer>Generated by <code>tools/generate_controls_docs.py</code> from <code>{esc(rel)}</code>.
Edit the javadoc table there, not this file.</footer>
</main><script>{JS}</script></body></html>
"""


def index(ops):
    groups = {}
    for op in ops:
        groups.setdefault(op.group, []).append(op)
    order = sorted(groups, key=lambda g: (g != "Control", g))
    body = []
    for g in order:
        cards = []
        for op in sorted(groups[g], key=lambda o: o.name):
            n = sum(len(c) for c in op.pads.values())
            pads = " + ".join(f"gamepad {p}" for p in sorted(op.pads))
            w = f' &middot; <span class="w">{len(op.problems())} to check</span>' if op.problems() else ""
            cards.append(f'<a class="card" href="{op.slug}.html"><b>{esc(op.name)}</b>'
                         f'<span>{pads} &middot; {n} controls{w}</span></a>')
        body.append(f'<div class="grp"><h2>{esc(g)}</h2><div class="cards">{"".join(cards)}</div></div>')
    return f"""<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Driver controls · {TEAM}</title><style>{CSS}</style></head>
<body>{BRAND}<main><header class="top"><h1>{TEAM} driver controls</h1></header>
<p class="about">One page per OpMode that reads a gamepad. Pages are generated from each OpMode's javadoc table and checked against its code.</p>
{"".join(body)}
<footer>Generated by <code>tools/generate_controls_docs.py</code>.</footer>
</main></body></html>
"""


def main(argv):
    check = "--check" in argv
    ops = load_all()
    files = {OUT_DIR / f"{op.slug}.html": page(op) for op in ops}
    files[OUT_DIR / "index.html"] = index(ops)

    stale = [p for p, text in files.items() if not p.exists() or p.read_text() != text]
    for op in ops:
        for problem in op.problems():
            print(f"warning: {op.path.relative_to(REPO_ROOT)}: {problem}")
    if check:
        for p in stale:
            print(f"stale: {p.relative_to(REPO_ROOT)}")
        if stale:
            print("Controller docs are out of date. Run: python3 tools/generate_controls_docs.py")
            return 1
        return 0
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    for p, text in files.items():
        if p in stale:
            p.write_text(text)
    print(f"Wrote {len(stale)} of {len(files)} controller pages to {OUT_DIR.relative_to(REPO_ROOT)}/")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
