import json, os

OUT = "datapack/data/trscompat/recipes/aos_woodmill"
os.makedirs(OUT, exist_ok=True)

# AOS Wood Mill: 1 plank -> 2 slabs.
woods = [
    "oak", "spruce", "birch", "jungle", "acacia",
    "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped",
]

def write(name, data):
    with open(f"{OUT}/{name}.json", "w") as f:
        json.dump(data, f, indent=2)

for wood in woods:
    write(wood, {
        "inputItemId": f"minecraft:{wood}_planks",
        "outputItems": [{"id": f"minecraft:{wood}_slab", "amount": 2}],
        "additionalResistance": 20.0,
    })
