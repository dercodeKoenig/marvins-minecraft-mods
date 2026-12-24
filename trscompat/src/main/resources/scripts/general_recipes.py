from gen_recipes import addshapeless, addshaped, add_to_tag

# Gear + gear bushing -> gear (shapeless).
addshapeless("bushed_iron_gear", ["#c:gears/iron", "railcraft:bushing_gear"], "railcraft:iron_gear")
addshapeless("bushed_steel_gear", ["#c:gears/steel", "railcraft:bushing_gear"], "railcraft:steel_gear")

# clay plate to make plate cast
addshapeless("clay_plate", ["immersiveengineering:hammer", "#c:clay"], "trscompat:clay_plate")
add_to_tag("c:plates", "trscompat:clay_plate")


# AOS high pressure steam pipe: bronze plates + glass
addshaped("steam_pipe", ["PPP", "GGG", "PPP"],
          {"P": "#c:plates/bronze", "G": "minecraft:glass"},
          "aos_steam_engine:steam_pipe", count=6, namespace="aos_steam_engine")

# AOS boiler valves: iron ingot + dye.
addshapeless("valve_input", ["minecraft:iron_ingot", "minecraft:green_dye"],
             "aos_steam_engine:valve_input", namespace="aos_steam_engine")
addshapeless("valve_output", ["minecraft:iron_ingot", "minecraft:red_dye"],
             "aos_steam_engine:valve_output", namespace="aos_steam_engine")