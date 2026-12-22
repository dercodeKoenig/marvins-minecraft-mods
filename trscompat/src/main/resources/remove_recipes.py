import os

OUT = "datapack/data"

# Recipes to disable, as "modid:recipe_id".
# Each entry writes an override that makes the recipe never load (neoforge:false),
# so it disappears from crafting and recipe viewers entirely.
RECIPES = [
    # railcraft gears
    "railcraft:brass_gear",
    "railcraft:bronze_gear",
    "railcraft:copper_gear",
    "railcraft:gold_gear",
    "railcraft:invar_gear",
    "railcraft:iron_gear",
    "railcraft:lead_gear",
    "railcraft:nickel_gear",
    "railcraft:silver_gear",
    "railcraft:steel_gear",
    "railcraft:tin_gear",
    "railcraft:zinc_gear",
    # railcraft plates
    "railcraft:rolling/brass_plate",
    "railcraft:rolling/bronze_plate",
    "railcraft:rolling/copper_plate",
    "railcraft:rolling/gold_plate",
    "railcraft:rolling/invar_plate",
    "railcraft:rolling/iron_plate",
    "railcraft:rolling/lead_plate",
    "railcraft:rolling/nickel_plate",
    "railcraft:rolling/silver_plate",
    "railcraft:rolling/steel_plate",
    "railcraft:rolling/tin_plate",
    "railcraft:rolling/zinc_plate",
    # gear bushing: brass variants removed, bronze bushing is KEPT (craftable).
    "railcraft:bushing_gear_brass",
    "railcraft:rolling/bushing_gear_brass",
]

OVERRIDE = '{\n  "neoforge:conditions": [\n    { "type": "neoforge:false" }\n  ]\n}\n'

for entry in RECIPES:
    modid, recipe_id = entry.split(":", 1)
    path = f"{OUT}/{modid}/recipe/{recipe_id}.json"
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        f.write(OVERRIDE)
    print(f"disabled {entry}")