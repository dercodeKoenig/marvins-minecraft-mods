import os

OUT = "datapack/data"

# Item-tag entries to strip, as (tag, item) pairs.
# Each entry writes datapack/data/<ns>/tags/item/<path>.json containing a
# "remove" list, which tells NeoForge to drop `item` from that tag.

TAG_REMOVALS = [
    # Railcraft gears leave c:gears/* -> Age of Steam gears remain as the gear source.
    ("c:gears/brass", "railcraft:brass_gear"),
    ("c:gears/bronze", "railcraft:bronze_gear"),
    ("c:gears/copper", "railcraft:copper_gear"),
    ("c:gears/gold", "railcraft:gold_gear"),
    ("c:gears/invar", "railcraft:invar_gear"),
    ("c:gears/iron", "railcraft:iron_gear"),
    ("c:gears/lead", "railcraft:lead_gear"),
    ("c:gears/nickel", "railcraft:nickel_gear"),
    ("c:gears/silver", "railcraft:silver_gear"),
    ("c:gears/steel", "railcraft:steel_gear"),
    ("c:gears/tin", "railcraft:tin_gear"),
    ("c:gears/zinc", "railcraft:zinc_gear"),

    # Railcraft plates leave c:plates/* -> Immersive Engineering plates remain.
    ("c:plates/brass", "railcraft:brass_plate"),
    ("c:plates/bronze", "railcraft:bronze_plate"),
    ("c:plates/copper", "railcraft:copper_plate"),
    ("c:plates/gold", "railcraft:gold_plate"),
    ("c:plates/invar", "railcraft:invar_plate"),
    ("c:plates/iron", "railcraft:iron_plate"),
    ("c:plates/lead", "railcraft:lead_plate"),
    ("c:plates/nickel", "railcraft:nickel_plate"),
    ("c:plates/silver", "railcraft:silver_plate"),
    ("c:plates/steel", "railcraft:steel_plate"),
    ("c:plates/tin", "railcraft:tin_plate"),
    ("c:plates/zinc", "railcraft:zinc_plate"),
]

TAG_REMOVE = '{\n  "values": [],\n  "remove": [\n    "%s"\n  ]\n}\n'

for tag, item in TAG_REMOVALS:
    namespace, path = tag.split(":", 1)
    file_path = f"{OUT}/{namespace}/tags/item/{path}.json"
    os.makedirs(os.path.dirname(file_path), exist_ok=True)
    with open(file_path, "w") as f:
        f.write(TAG_REMOVE % item)
    print(f"removed {item} from {tag}")