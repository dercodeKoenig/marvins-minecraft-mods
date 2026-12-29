from gen_recipes import addshaped
from scripts.gen_recipes import addshapeless

# Railcraft Manual Rolling Machine
addshaped("manual_rolling_machine", ["aba", "bcb", "aba"],
          {"a": "railcraft:iron_gear", "b": "minecraft:piston",
           "c": "minecraft:crafting_table"},
          "railcraft:manual_rolling_machine", namespace="railcraft")

# Railcraft Powered Rolling Machine
addshaped("powered_rolling_machine", ["aba", "bcb", "ada"],
          {"a": "railcraft:steel_gear", "b": "minecraft:piston",
           "c": "minecraft:crafting_table", "d": "railcraft:charge_motor"},
          "railcraft:powered_rolling_machine", namespace="railcraft")

# tank cart -> better pipes tank + minecart (overrides railcraft:tank_minecart)
addshapeless("tank_minecart", ["betterpipes:tank", "minecraft:minecart"], "railcraft:tank_minecart", namespace="railcraft")

# trains removed & gated behind railway transport research after machinery