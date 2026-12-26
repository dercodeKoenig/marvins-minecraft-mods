import json, os

OUT = "datapack/data"

def write(ns, name, data):
    path = f"{OUT}/{ns}/recipes/aos_woodmill"
    os.makedirs(path, exist_ok=True)
    with open(f"{path}/{name}.json", "w") as f:
        json.dump(data, f, indent=2)

# AOS Wood Mill: 1 plank -> 2 slabs (vanilla woods).
woods = [
    "oak", "spruce", "birch", "jungle", "acacia",
    "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped",
]
for wood in woods:
    write("trscompat", wood, {
        "inputItemId": f"minecraft:{wood}_planks",
        "outputItems": [{"id": f"minecraft:{wood}_slab", "amount": 2}],
        "additionalResistance": 20.0,
    })

# AOS Wood Mill: log -> planks. The AOS mod ships these for 8 vanilla woods in its
# own namespace; we override those (same ids) and add the missing ones (bamboo,
# crimson, warped). Every log also drops 1 sawdust with 50% chance.
SAWDUST = {"id": "immersiveengineering:dust_wood", "amount": 1, "p": 0.5}

vanilla_logs = [
    ("oak", "minecraft:oak_log", 30.0),
    ("spruce", "minecraft:spruce_log", 20.0),
    ("birch", "minecraft:birch_log", 20.0),
    ("jungle", "minecraft:jungle_log", 20.0),
    ("acacia", "minecraft:acacia_log", 20.0),
    ("dark_oak", "minecraft:dark_oak_log", 30.0),
    ("mangrove", "minecraft:mangrove_log", 20.0),
    ("cherry", "minecraft:cherry_log", 20.0),
    ("bamboo", "minecraft:bamboo_block", 20.0),
    ("crimson", "minecraft:crimson_stems", 20.0),
    ("warped", "minecraft:warped_stems", 20.0),
]
for wood, log, resistance in vanilla_logs:
    write("aos_workshop_expansion", wood, {
        "inputItemId": log,
        "outputItems": [{"id": f"minecraft:{wood}_planks", "amount": 6}, dict(SAWDUST)],
        "additionalResistance": resistance,
    })

# Biomes O' Plenty: log -> planks (+ sawdust) and planks -> slabs.
bop_woods = [
    "fir", "pine", "maple", "redwood", "mahogany", "jacaranda", "palm",
    "willow", "dead", "magic", "umbran", "hellbark", "empyreal",
]
for wood in bop_woods:
    write("biomesoplenty", wood, {
        "inputItemId": f"biomesoplenty:{wood}_log",
        "outputItems": [{"id": f"biomesoplenty:{wood}_planks", "amount": 6}, dict(SAWDUST)],
        "additionalResistance": 20.0,
    })
    write("biomesoplenty", f"{wood}_slab", {
        "inputItemId": f"biomesoplenty:{wood}_planks",
        "outputItems": [{"id": f"biomesoplenty:{wood}_slab", "amount": 2}],
        "additionalResistance": 20.0,
    })

# Twilight Forest: log -> planks (+ sawdust) and planks -> slabs.
tf_woods = ["canopy", "dark", "mangrove", "mining", "sorting", "time", "transformation", "twilight_oak"]
for wood in tf_woods:
    write("twilightforest", wood, {
        "inputItemId": f"twilightforest:{wood}_log",
        "outputItems": [{"id": f"twilightforest:{wood}_planks", "amount": 6}, dict(SAWDUST)],
        "additionalResistance": 20.0,
    })
    write("twilightforest", f"{wood}_slab", {
        "inputItemId": f"twilightforest:{wood}_planks",
        "outputItems": [{"id": f"twilightforest:{wood}_slab", "amount": 2}],
        "additionalResistance": 20.0,
    })