import os

OUT = "datapack/data/trscompat/recipe"

BUSHED_GEARS = [
    ("bushed_iron_gear", "c:gears/iron", "railcraft:iron_gear"),
    ("bushed_steel_gear", "c:gears/steel", "railcraft:steel_gear"),
]

RECIPE = (
    '{\n'
    '  "type": "minecraft:crafting_shapeless",\n'
    '  "ingredients": [\n'
    '    { "tag": "%s" },\n'
    '    { "item": "railcraft:bushing_gear" }\n'
    '  ],\n'
    '  "result": { "count": 1, "id": "%s" }\n'
    '}\n'
)

for recipe_id, gear_tag, result in BUSHED_GEARS:
    path = f"{OUT}/{recipe_id}.json"
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        f.write(RECIPE % (gear_tag, result))
    print(f"trscompat:{recipe_id} = [{gear_tag}] + bushing -> {result}")