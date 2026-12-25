"""Overrides for Immersive Aircraft (and other flight) crafting recipes.

Vehicles are gated behind the BRS research tree:
  - gyrodyne ("muscle-powered copter", the manually powered rotarycopter)
        -> "flight" research
  - biplane / quadrocopter / airship / cargo_airship / warship / bamboo_hopper
        -> "advanced_flight" research (flight + engineering)
The vanilla crafting-table recipes for those are disabled here; the BRS
crafting recipes (group_id 5) are the only way to obtain them.

Also:
  - the IE glider is gated behind the "flight" research like the gyrodyne
  - the IA boiler recipe uses copper plates instead of copper ingots
"""
from gen_recipes import addshaped, disable_recipe

# Vehicles: vanilla recipes disabled, obtainable via the research station only.
VEHICLES = [
    # Immersive Aircraft
    "immersive_aircraft:gyrodyne",
    "immersive_aircraft:biplane",
    "immersive_aircraft:quadrocopter",
    "immersive_aircraft:airship",
    "immersive_aircraft:cargo_airship",
    "immersive_aircraft:warship",
    "immersive_aircraft:bamboo_hopper",
    # Immersive Engineering glider: manual flight, gated behind "flight" too
    "immersiveengineering:crafting/glider",
]

for entry in VEHICLES:
    disable_recipe(entry)
    print(f"disabled {entry}")

# IA boiler: copper plates instead of copper ingots.
addshaped("boiler", ["CCC", "C C", "CFC"],
          {"C": "#c:plates/copper", "F": "minecraft:furnace"},
          "immersive_aircraft:boiler", namespace="immersive_aircraft")
print("overrode immersive_aircraft:boiler (copper plates)")