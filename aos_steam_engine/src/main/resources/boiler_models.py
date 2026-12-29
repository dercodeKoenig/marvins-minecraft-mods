"""
Generates blockstates + models for boiler_tank and boiler_tank_valve (no textures are written).
Expected textures in assets/<modid>/textures/block/:
  boiler_tank_top, boiler_tank_side           (16x16)
  valve_input, valve_output
     layout assumed: 16x16, front plate in the top-left 8x8, 1px-edge strip at u 0..8, v 8..9
"""
import json, os, itertools

MODID = "aos_steam_engine"
EPS   = 0.01            # valve cuboid is inflated by this much per side (in 1/16 units) -> no z-fighting with pipes
CAP_H = 1               # how far the top valve sticks out above y=16 (1/16 units)
VALVE_TEX = {"input": "valve_input", "output": "valve_output"}
FRONT = [0, 0, 8, 8]    # UV of the valve front plate
EDGE  = [0, 8, 8, 9]    # UV of the thin edge faces

A = f"assets/{MODID}"
for d in ("blockstates", "models/block", "models/item"):
    os.makedirs(f"{A}/{d}", exist_ok=True)
def wr(path, obj):
    with open(f"{A}/{path}", "w") as f: json.dump(obj, f, indent=2)
tex = lambda n: f"{MODID}:block/{n}"

# ---------------------------------------------------------------- tank shapes (16)
def shape_model(n, e, s, w):
    x0, x1 = (0 if w else 1), (16 if e else 15)
    z0, z1 = (0 if n else 1), (16 if s else 15)
    faces = {"up":   {"uv": [x0, z0, x1, z1],       "texture": "#top", "cullface": "up"},
             "down": {"uv": [x0, 16-z1, x1, 16-z0], "texture": "#top", "cullface": "down"}}
    for d, uv, conn in (("north", [16-x1, 0, 16-x0, 16], n), ("south", [x0, 0, x1, 16], s),
                        ("west",  [z0, 0, z1, 16],       w), ("east",  [16-z1, 0, 16-z0, 16], e)):
        faces[d] = {"uv": uv, "texture": "#side"}
        if conn: faces[d]["cullface"] = d
    return {"parent": "minecraft:block/block",
            "textures": {"top": tex("boiler_tank_top"), "side": tex("boiler_tank_side"), "particle": tex("boiler_tank_side")},
            "elements": [{"from": [x0, 0, z0], "to": [x1, 16, z1], "faces": faces}]}

parts = []
for n, e, s, w in itertools.product((False, True), repeat=4):
    suf = "".join(l for l, b in zip("nesw", (n, e, s, w)) if b)
    name = "boiler_tank" + ("_" + suf if suf else "")
    wr(f"models/block/{name}.json", shape_model(n, e, s, w))
    st = {"east": e, "north": n, "south": s, "west": w}
    parts.append({"when": {k: str(v).lower() for k, v in st.items()}, "apply": {"model": f"{MODID}:block/{name}"}})

# ---------------------------------------------------------------- valve cuboids
lo, hi = 4 - EPS, 12 + EPS
def edges(t, skip):
    return {d: {"uv": EDGE, "texture": "#valve"} for d in ("up", "down", "north", "south", "east", "west") if d not in skip}

for kind, t in VALVE_TEX.items():
    textures = {"valve": tex(t), "particle": tex(t)}
    # side valve: modelled on the north face, z 0..1 (inside the 1px gap), rotated by the blockstate
    f = edges(t, skip=("north", "south")); f["north"] = {"uv": FRONT, "texture": "#valve", "cullface": "north"}
    wr(f"models/block/boiler_tank_valve_side_{kind}.json",
       {"textures": textures, "elements": [{"from": [lo, lo, 0], "to": [hi, hi, 1], "faces": f}]})
    # top valve: sits on top of the tank, y 16..16+CAP_H
    f = edges(t, skip=("up", "down")); f["up"] = {"uv": FRONT, "texture": "#valve"}
    wr(f"models/block/boiler_tank_valve_top_{kind}.json",
       {"textures": textures, "elements": [{"from": [lo, 16, lo], "to": [hi, 16 + CAP_H, hi], "faces": f}]})

# ---------------------------------------------------------------- valve blockstate (multipart)
for d, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
    for kind in VALVE_TEX:
        apply = {"model": f"{MODID}:block/boiler_tank_valve_side_{kind}"}
        if rot: apply["y"] = rot
        # not rendered when that side is connected to another tank
        parts.append({"when": {f"valve_{d}": kind, d: "false"}, "apply": apply})
for kind in VALVE_TEX:
    parts.append({"when": {"valve_up": kind}, "apply": {"model": f"{MODID}:block/boiler_tank_valve_top_{kind}"}})
wr("blockstates/boiler_tank.json", {"multipart": parts})

# ---------------------------------------------------------------- item models
def box():
    return {"from": [1, 0, 1], "to": [15, 16, 15], "faces": {
        "up": {"uv": [1, 1, 15, 15], "texture": "#top"}, "down": {"uv": [1, 1, 15, 15], "texture": "#top"},
        **{d: {"uv": [1, 0, 15, 16], "texture": "#side"} for d in ("north", "south", "east", "west")}}}
base_tex = {"top": tex("boiler_tank_top"), "side": tex("boiler_tank_side"), "particle": tex("boiler_tank_side")}

# item model: tank with input valve (green) on the north face and output valve (red) on top, for the inventory icon
fn = edges("", skip=("north", "south")); fn["north"] = {"uv": FRONT, "texture": "#v_in"}
ft = edges("", skip=("up", "down"));     ft["up"]    = {"uv": FRONT, "texture": "#v_out"}
for f, key in ((fn, "#v_in"), (ft, "#v_out")):
    for face in f.values():
        if face["texture"] == "#valve": face["texture"] = key
wr("models/item/boiler_tank.json", {"parent": "minecraft:block/block",
   "textures": {**base_tex, "v_in": tex(VALVE_TEX["input"]), "v_out": tex(VALVE_TEX["output"])},
   "elements": [box(),
                {"from": [lo, lo, 0], "to": [hi, hi, 1], "faces": fn},
                {"from": [lo, 16, lo], "to": [hi, 16 + CAP_H, hi], "faces": ft}]})
print("done")