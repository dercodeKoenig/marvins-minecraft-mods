"""Overrides for Immersive Engineering crafting recipes.

Re-shapes three IE recipes so the AOS (Age of Steam) power components gate
IE kinetic power:
  - windmill: centre slot is the AOS windmill generator
  - watermill: the steel slots are the AOS waterwheel generator
  - dynamo:   the IE coil slot is replaced by an AOS electric motor
"""
from gen_recipes import addshaped

# IE Kinetic Dynamo: AOS electric motor replaces the IE coil as the core;
# remaining ingredients are the dynamo's own (redstone, iron components, iron).
addshaped("crafting/dynamo", ["rcr", "imi"],
          {"r": "#c:dusts/redstone", "c": "immersiveengineering:component_iron",
           "i": "#c:ingots/iron",
           "m": "age_of_steam:motor"},
          "immersiveengineering:dynamo", namespace="immersiveengineering")

# IE windmill: centre is now the AOS windmill generator instead of an iron ingot.
addshaped("crafting/windmill", ["ppp", "pip", "ppp"],
          {"p": "immersiveengineering:windmill_blade",
           "i": "aw_generators:windmill_generator"},
          "immersiveengineering:windmill", namespace="immersiveengineering")

# IE watermill (water wheel): steel slots are now AOS waterwheel generators.
addshaped("crafting/watermill", [" p ", "pip", " p "],
          {"p": "immersiveengineering:waterwheel_segment",
           "i": "aw_generators:waterwheel_generator"},
          "immersiveengineering:watermill", namespace="immersiveengineering")