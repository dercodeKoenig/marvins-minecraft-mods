import json, os

MODID = "trscompat"
OUT = "datapack/data"

def write(ns, subdir, name, data):
    path = f"{OUT}/{ns}/recipe" + (f"/{subdir}" if subdir else "")
    os.makedirs(path, exist_ok=True)
    with open(f"{path}/{name}.json", "w") as f:
        json.dump(data, f, indent=2)

def wood_recipes(ns, wood, log_tag, subdir=""):
    # 1 log + any axe -> 3 planks (axe takes 1 damage)
    write(ns, subdir, f"{wood}_planks_axed", {
        "type": f"{MODID}:tool_shapeless",
        "category": "building",
        "group": "planks",
        "ingredients": [{"tag": f"{ns}:{log_tag}"}, {"tag": "minecraft:axes"}],
        "result": {"id": f"{ns}:{wood}_planks", "count": 3}
    })
    # 1 log -> 2 planks (you need to make planks, or you can not progress (unless you have like flint tools))
    write(ns, subdir, f"{wood}_planks", {
        "type": f"{MODID}:tool_shapeless",
        "category": "building",
        "group": "planks",
        "ingredients": [{"tag": f"{ns}:{log_tag}"}],
        "result": {"id": f"{ns}:{wood}_planks", "count": 2}
    })
    # 1 plank + any axe -> 2 slabs (axe takes 1 damage)
    write(ns, subdir, f"{wood}_slab", {
        "type": f"{MODID}:tool_shapeless",
        "category": "building",
        "group": "wooden_slab",
        "ingredients": [{"item": f"{ns}:{wood}_planks"}, {"tag": "minecraft:axes"}],
        "result": {"id": f"{ns}:{wood}_slab", "count": 2}
    })
    # 6 slabs in stair pattern -> 4 stairs (plain vanilla shaped recipe)
    write(ns, subdir, f"{wood}_stairs", {
        "type": "minecraft:crafting_shaped",
        "category": "building",
        "group": "wooden_stairs",
        "pattern": ["S  ", "SS ", "SSS"],
        "key": {"S": {"item": f"{ns}:{wood}_slab"}},
        "result": {"id": f"{ns}:{wood}_stairs", "count": 4}
    })

# vanilla
woods = [
    ("oak", "oak_logs"), ("spruce", "spruce_logs"), ("birch", "birch_logs"),
    ("jungle", "jungle_logs"), ("acacia", "acacia_logs"),
    ("dark_oak", "dark_oak_logs"), ("mangrove", "mangrove_logs"),
    ("cherry", "cherry_logs"), ("bamboo", "bamboo_blocks"),
    ("crimson", "crimson_stems"), ("warped", "warped_stems"),
]
for wood, log_tag in woods:
    wood_recipes("minecraft", wood, log_tag)

# Biomes O' Plenty
bop_woods = [
    ("fir", "fir_logs"), ("pine", "pine_logs"), ("maple", "maple_logs"),
    ("redwood", "redwood_logs"), ("mahogany", "mahogany_logs"),
    ("jacaranda", "jacaranda_logs"), ("palm", "palm_logs"), ("willow", "willow_logs"),
    ("dead", "dead_logs"), ("magic", "magic_logs"), ("umbran", "umbran_logs"),
    ("hellbark", "hellbark_logs"), ("empyreal", "empyreal_logs"),
]
for wood, log_tag in bop_woods:
    wood_recipes("biomesoplenty", wood, log_tag)

# Twilight Forest (log tag names don't match the wood names)
tf_woods = [
    ("canopy", "canopy_logs"), ("dark", "darkwood_logs"), ("mangrove", "mangrove_logs"),
    ("mining", "mining_logs"), ("sorting", "sortwood_logs"), ("time", "timewood_logs"),
    ("transformation", "transwood_logs"), ("twilight_oak", "twilight_oak_logs"),
]
for wood, log_tag in tf_woods:
    wood_recipes("twilightforest", wood, log_tag, "wood")