import json, os

MODID = "trscompat"
OUT = "datapack/data/minecraft/recipe"
os.makedirs(OUT, exist_ok=True)

woods = [
    ("oak", "oak_logs"), ("spruce", "spruce_logs"), ("birch", "birch_logs"),
    ("jungle", "jungle_logs"), ("acacia", "acacia_logs"),
    ("dark_oak", "dark_oak_logs"), ("mangrove", "mangrove_logs"),
    ("cherry", "cherry_logs"), ("bamboo", "bamboo_blocks"),
    ("crimson", "crimson_stems"), ("warped", "warped_stems"),
]

def write(name, data):
    with open(f"{OUT}/{name}.json", "w") as f:
        json.dump(data, f, indent=2)

for wood, log_tag in woods:
    # 1 log + any axe -> 3 planks (axe takes 1 damage)
    write(f"{wood}_planks", {
        "type": f"{MODID}:axe_shapeless",
        "category": "building",
        "group": "planks",
        "ingredients": [{"tag": f"minecraft:{log_tag}"}, {"tag": "minecraft:axes"}],
        "result": {"id": f"minecraft:{wood}_planks", "count": 3}
    })
    # 1 plank + any axe -> 2 slabs (axe takes 1 damage)
    write(f"{wood}_slab", {
        "type": f"{MODID}:axe_shapeless",
        "category": "building",
        "group": "wooden_slab",
        "ingredients": [{"item": f"minecraft:{wood}_planks"}, {"tag": "minecraft:axes"}],
        "result": {"id": f"minecraft:{wood}_slab", "count": 2}
    })
    # 6 slabs in stair pattern -> 4 stairs (plain vanilla shaped recipe)
    write(f"{wood}_stairs", {
        "type": "minecraft:crafting_shaped",
        "category": "building",
        "group": "wooden_stairs",
        "pattern": ["S  ", "SS ", "SSS"],
        "key": {"S": {"item": f"minecraft:{wood}_slab"}},
        "result": {"id": f"minecraft:{wood}_stairs", "count": 4}
    })