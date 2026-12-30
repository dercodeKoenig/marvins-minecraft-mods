#!/usr/bin/env python3
"""Build an interactive HTML research tree from research and crafting JSON files.

Usage:
    python research_tree.py
"""
import json
import sys
from pathlib import Path

BASE = Path(__file__).resolve().parent
SOURCES = [
    BASE / "data" / "trs_compat" / "better_research_station" / "research_recipes",
    BASE / "data" / "trs_compat" / "better_research_station" / "crafting_recipes",
]
OUTPUT = BASE / "research_tree.html"


def short(rid):
    """'mod:the_wheel' -> 'the_wheel'."""
    return rid.split(":", 1)[-1]


def pretty(path):
    return path.split("/")[-1].replace("_", " ").title()


def parse_stack(entry):
    """'c:ingots/iron:4' -> {'id': 'c:ingots/iron', 'count': 4}."""
    text = entry if isinstance(entry, str) else json.dumps(entry)
    head, sep, tail = text.rpartition(":")
    if sep and tail.isdigit():
        return {"id": head, "count": int(tail)}
    return {"id": text, "count": 1}


def load(paths):
    researches, recipes, warnings, seen = {}, [], [], set()
    for root in map(Path, paths):
        if not root.exists():
            sys.exit(f"Path not found: {root}")
        files = [root] if root.is_file() else sorted(root.rglob("*.json"))
        for file in files:
            if file.resolve() in seen:
                continue
            seen.add(file.resolve())
            try:
                data = json.loads(file.read_text(encoding="utf-8-sig"))
            except (OSError, ValueError) as error:
                warnings.append(f"Could not read {file}: {error}")
                continue
            if not isinstance(data, dict):
                continue
            if "target" in data and "dependency" in data:
                target = parse_stack(data["target"])
                recipes.append({
                    "target": target["id"],
                    "count": target["count"],
                    "researcher": bool(data.get("requires_researcher")),
                    "dependency": data["dependency"],
                    "requirements": [parse_stack(r) for r in data.get("requirements", [])],
                })
            elif "id" in data and ("dependencies" in data or
                                   ("name" in data and "requirements" in data)):
                rid = data["id"]
                if rid in researches:
                    warnings.append(f"Duplicate research id '{rid}' in {file}")
                researches[rid] = {
                    "id": rid,
                    "name": data.get("name") or pretty(rid),
                    "dependencies": data.get("dependencies") or [],
                    "requirements": [parse_stack(r) for r in data.get("requirements", [])],
                    "speed": data.get("speed_factor"),
                    "researcher": bool(data.get("requires_researcher")),
                    "unlocks": [],
                    "missing": False,
                }
    return researches, recipes, warnings


def link(researches, recipes, warnings):
    """Resolve references, attach recipes and assign each research a tree level."""
    by_short = {}
    for rid in researches:
        by_short.setdefault(short(rid), []).append(rid)

    def resolve(ref, source):
        if ref in researches:
            return ref
        matches = by_short.get(short(ref), [])
        # Only ignore the namespace if one side has none and the match is unique.
        if len(matches) == 1 and (":" not in ref or ":" not in matches[0]):
            return matches[0]
        warnings.append(f"{source} depends on unknown research '{ref}'")
        researches[ref] = {"id": ref, "name": pretty(ref), "dependencies": [],
                           "requirements": [], "speed": None, "researcher": False, "unlocks": [],
                           "missing": True}
        by_short.setdefault(short(ref), []).append(ref)
        return ref

    for research in list(researches.values()):
        research["dependencies"] = list(dict.fromkeys(
            resolve(d, f"Research '{research['id']}'") for d in research["dependencies"]))
    for recipe in recipes:
        rid = resolve(recipe["dependency"], f"Recipe '{recipe['target']}'")
        researches[rid]["unlocks"].append(recipe)
    for research in researches.values():
        research["unlocks"].sort(key=lambda r: r["target"])

    # Level = longest chain of dependencies. Edges that close a cycle are ignored.
    levels, active = {}, []

    def level(rid):
        if rid in levels:
            return levels[rid]
        active.append(rid)
        best = 0
        for dep in researches[rid]["dependencies"]:
            if dep in active:
                cycle = active[active.index(dep):] + [dep]
                warnings.append("Dependency cycle: " + " -> ".join(reversed(cycle)))
                continue
            best = max(best, level(dep) + 1)
        active.pop()
        levels[rid] = best
        return best

    for rid in sorted(researches):
        researches[rid]["level"] = level(rid)


TEMPLATE = r"""<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Research Tree</title>
<style>
:root{--bg:#17130f;--card:#2a231b;--line:#6b5b45;--text:#f0e6d6;--dim:#a8997f;--accent:#e0a246;--next:#6fbf9f;--bad:#e0705a}
*{box-sizing:border-box}
body{margin:0;background:var(--bg);color:var(--text);font:14px system-ui,sans-serif;overflow:hidden}
header{position:fixed;inset:0 0 auto 0;z-index:3;display:flex;gap:12px;align-items:center;flex-wrap:wrap;padding:10px 14px;background:#100d0ae6;border-bottom:1px solid var(--line)}
input,button{background:var(--card);color:var(--text);border:1px solid var(--line);border-radius:6px;padding:6px 10px;font:inherit}
input{width:260px}
.dim{color:var(--dim)}
#view{position:fixed;inset:0;cursor:grab;touch-action:none}
#world{position:absolute;transform-origin:0 0}
svg{position:absolute;overflow:visible}
path{fill:none;stroke:var(--line);stroke-width:2}
path.up{stroke:var(--accent);stroke-width:3}
path.down{stroke:var(--next);stroke-width:3}
.node{position:absolute;width:200px;height:62px;padding:10px 12px;background:var(--card);border:2px solid var(--line);border-radius:10px;cursor:pointer;user-select:none}
.node b,.node span{display:block;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.node span{font-size:12px;color:var(--dim)}
.node.researcher{padding-right:32px}
.node.researcher::after{content:"R";position:absolute;top:-9px;right:-9px}
.node.researcher::after,.badge{width:20px;height:20px;border-radius:50%;background:#8db4ff;color:#10151f;font:700 12px/20px system-ui,sans-serif;text-align:center}
.badge{display:inline-block;margin-right:6px;vertical-align:middle}
.need{margin-top:6px;color:#8db4ff}
.node.missing{border-style:dashed;border-color:var(--bad)}
.node.up{border-color:var(--accent)}
.node.down{border-color:var(--next)}
.node.sel{border-color:var(--text);background:#3b3124}
.node.match{box-shadow:0 0 0 3px var(--accent)}
.faded{opacity:.22}
#tip{position:fixed;z-index:4;width:340px;max-height:70vh;overflow:auto;padding:12px 14px;background:#100d0a;border:1px solid var(--accent);border-radius:10px;box-shadow:0 8px 30px #000a}
#tip h2{margin:0;font-size:16px}
#tip h3{margin:12px 0 4px;font-size:11px;letter-spacing:.08em;text-transform:uppercase;color:var(--accent)}
#tip ul{margin:0;padding-left:18px}
#tip .item{margin:8px 0 2px;font-weight:600}
#warn{position:fixed;left:14px;bottom:14px;z-index:3;max-width:520px;max-height:35vh;overflow:auto;background:#2c1712;border:1px solid var(--bad);border-radius:8px;padding:8px 12px}
[hidden]{display:none!important}
</style></head><body>
<header>
  <strong>Research Tree</strong>
  <input id="search" type="search" placeholder="Search research or item">
  <button id="fit">Fit to screen</button>
  <span class="dim" id="stats"></span>
  <span class="dim"><span class="badge">R</span>requires researcher</span>
  <span class="dim">Hover for unlocks, click to pin. Drag to pan, scroll to zoom.</span>
</header>
<div id="view"><div id="world"><svg></svg></div></div>
<div id="tip" hidden></div>
<details id="warn" hidden><summary></summary><ul></ul></details>
<script>
const DATA = __DATA__;
const W = 200, H = 62, GX = 90, GY = 22;
const $ = s => document.querySelector(s);
const el = (tag, text, cls) => { const e = document.createElement(tag); if (text != null) e.textContent = text; if (cls) e.className = cls; return e; };
const pretty = id => id.split(":").pop().split("/").reverse().join(" ").replace(/_/g, " ");

const nodes = new Map(DATA.researches.map(r => [r.id, {...r, children: []}]));
nodes.forEach(n => n.dependencies.forEach(d => nodes.get(d).children.push(n.id)));

// Layout: one column per level, then reorder to reduce line crossings.
const columns = [];
nodes.forEach(n => (columns[n.level] ||= []).push(n));
columns.forEach(c => c.sort((a, b) => a.name.localeCompare(b.name)));
const tallest = Math.max(1, ...columns.map(c => c.length));
const place = () => columns.forEach((c, i) => c.forEach((n, j) => {
  n.x = i * (W + GX); n.y = (j + (tallest - c.length) / 2) * (H + GY);
}));
place();
for (let pass = 0; pass < 8; pass++) {
  const forward = pass % 2 === 0;
  (forward ? columns : [...columns].reverse()).forEach(c => {
    c.forEach(n => {
      const near = forward ? n.dependencies : n.children;
      n.key = near.length ? near.reduce((s, id) => s + nodes.get(id).y, 0) / near.length : n.y;
    });
    c.sort((a, b) => a.key - b.key);
    place();
  });
}

const world = $("#world"), svg = $("svg"), view = $("#view"), tip = $("#tip");
const edges = [];
nodes.forEach(n => n.dependencies.forEach(d => {
  const p = nodes.get(d), path = document.createElementNS("http://www.w3.org/2000/svg", "path");
  const x1 = p.x + W, y1 = p.y + H / 2, x2 = n.x, y2 = n.y + H / 2, bend = Math.max(GX / 2, (x2 - x1) / 2);
  path.setAttribute("d", `M${x1},${y1} C${x1 + bend},${y1} ${x2 - bend},${y2} ${x2},${y2}`);
  svg.append(path);
  edges.push({from: d, to: n.id, path});
}));
nodes.forEach(n => {
  const box = el("div", null, "node" + (n.missing ? " missing" : "") + (n.researcher ? " researcher" : ""));
  box.style.left = n.x + "px"; box.style.top = n.y + "px";
  const count = n.unlocks.length;
  const staffed = n.unlocks.filter(u => u.researcher).length;
  box.append(el("b", n.name), el("span", n.missing ? "missing definition" : `${count} unlock${count === 1 ? "" : "s"}` + (staffed ? ` · ${staffed} need R` : "")));
  box.addEventListener("pointerenter", e => { if (!pinned && e.pointerType === "mouse") show(n, box); });
  box.addEventListener("pointerleave", e => { if (!pinned && e.pointerType === "mouse") clear(); });
  box.addEventListener("click", e => { e.stopPropagation(); pinned = n.id; show(n, box); });
  n.box = box;
  world.append(box);
});

let pinned = null;
function walk(id, key, seen = new Set()) {
  for (const next of nodes.get(id)[key]) if (!seen.has(next)) { seen.add(next); walk(next, key, seen); }
  return seen;
}
function stacks(list) {
  const ul = el("ul");
  list.forEach(s => { const li = el("li", `${s.count}× ${pretty(s.id)}`); li.title = s.id; ul.append(li); });
  return ul;
}
function need(text) {
  const div = el("div", null, "need");
  div.append(el("span", "R", "badge"), text);
  return div;
}
function show(n, box) {
  const up = walk(n.id, "dependencies"), down = walk(n.id, "children");
  nodes.forEach(m => {
    m.box.classList.toggle("sel", m === n);
    m.box.classList.toggle("up", up.has(m.id));
    m.box.classList.toggle("down", down.has(m.id));
    m.box.classList.toggle("faded", m !== n && !up.has(m.id) && !down.has(m.id));
  });
  edges.forEach(e => {
    const isUp = up.has(e.from) && (up.has(e.to) || e.to === n.id);
    const isDown = down.has(e.to) && (down.has(e.from) || e.from === n.id);
    e.path.classList.toggle("up", isUp);
    e.path.classList.toggle("down", isDown);
    e.path.classList.toggle("faded", !isUp && !isDown);
    if (isUp || isDown) svg.append(e.path);
  });
  tip.replaceChildren(el("h2", n.name), el("div", n.id + (n.speed != null ? ` · speed factor ${n.speed}` : ""), "dim"));
  if (n.researcher) tip.append(need("Research requires a researcher"));
  if (n.requirements.length) tip.append(el("h3", "Research cost"), stacks(n.requirements));
  tip.append(el("h3", `Unlocks (${n.unlocks.length})`));
  if (!n.unlocks.length) tip.append(el("div", "No crafting recipes", "dim"));
  n.unlocks.forEach(u => {
    const title = el("div", (u.count > 1 ? `${u.count}× ` : "") + pretty(u.target), "item"); title.title = u.target;
    tip.append(title);
    if (u.researcher) tip.append(need("Crafting requires a researcher"));
    tip.append(stacks(u.requirements));
  });
  tip.hidden = false;
  const r = box.getBoundingClientRect();
  let left = r.right + 12;
  if (left + 340 > innerWidth) left = r.left - 352;
  tip.style.left = Math.max(8, left) + "px";
  tip.style.top = Math.max(60, Math.min(r.top, innerHeight - tip.offsetHeight - 10)) + "px";
}
function clear() {
  pinned = null; tip.hidden = true;
  nodes.forEach(m => m.box.classList.remove("sel", "up", "down", "faded"));
  edges.forEach(e => e.path.classList.remove("up", "down", "faded"));
}

let scale = 1, tx = 0, ty = 0;
const apply = () => world.style.transform = `translate(${tx}px,${ty}px) scale(${scale})`;
function fit() {
  clear();
  const w = columns.length * (W + GX) - GX, h = tallest * (H + GY) - GY, top = $("header").offsetHeight;
  scale = Math.max(.1, Math.min(1, (innerWidth - 60) / w, (innerHeight - top - 60) / h));
  tx = (innerWidth - w * scale) / 2; ty = top + (innerHeight - top - h * scale) / 2;
  apply();
}
view.addEventListener("wheel", e => {
  e.preventDefault();
  const next = Math.min(2.5, Math.max(.1, scale * Math.exp(-e.deltaY * .0012)));
  tx = e.clientX - (e.clientX - tx) * next / scale; ty = e.clientY - (e.clientY - ty) * next / scale;
  scale = next; if (!pinned) tip.hidden = true; apply();
}, {passive: false});
let drag = null;
view.addEventListener("pointerdown", e => { if (!e.target.closest(".node")) drag = {x: e.clientX - tx, y: e.clientY - ty, sx: e.clientX, sy: e.clientY}; });
addEventListener("pointermove", e => { if (drag) { tx = e.clientX - drag.x; ty = e.clientY - drag.y; apply(); } });
addEventListener("pointerup", e => {
  if (drag && Math.hypot(e.clientX - drag.sx, e.clientY - drag.sy) < 4) clear();
  drag = null;
});
addEventListener("keydown", e => { if (e.key === "Escape") clear(); });
$("#fit").addEventListener("click", fit);
$("#search").addEventListener("input", e => {
  const q = e.target.value.trim().toLowerCase();
  nodes.forEach(n => {
    const text = [n.name, n.id, ...n.unlocks.flatMap(u => [u.target, pretty(u.target)])].join(" ").toLowerCase();
    n.box.classList.toggle("match", !!q && text.includes(q));
  });
});
$("#stats").textContent = `${nodes.size} researches · ${DATA.researches.reduce((s, r) => s + r.unlocks.length, 0)} recipes`;
if (DATA.warnings.length) {
  $("#warn").hidden = false;
  $("#warn summary").textContent = `${DATA.warnings.length} warning(s)`;
  DATA.warnings.forEach(w => $("#warn ul").append(el("li", w)));
}
fit();
</script></body></html>
"""


def main():
    researches, recipes, warnings = load(SOURCES)
    if not researches:
        sys.exit("No research files found. " + " ".join(warnings))
    link(researches, recipes, warnings)

    payload = json.dumps({"researches": list(researches.values()), "warnings": warnings})
    OUTPUT.write_text(TEMPLATE.replace("__DATA__", payload.replace("<", "\\u003c")),
                      encoding="utf-8")
    for warning in warnings:
        print("warning:", warning, file=sys.stderr)
    print(f"{len(researches)} researches, {len(recipes)} recipes -> {OUTPUT}")


if __name__ == "__main__":
    main()
