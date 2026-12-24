from gen_recipes import addshaped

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
