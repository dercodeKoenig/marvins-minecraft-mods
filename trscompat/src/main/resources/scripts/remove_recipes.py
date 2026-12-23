from gen_recipes import disable_recipe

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

    # Age of Steam: crafting recipes replaced by research recipes.
    "age_of_steam:casing",
    "age_of_steam:casing_slab",
    "age_of_steam:clutch",
    "age_of_steam:hand_generator",
    "age_of_steam:motor",
    "age_of_steam:reinforced_axle",
    "age_of_steam:reinforced_axle_encased",
    "age_of_steam:reinforced_distributor_gearbox",
    "age_of_steam:reinforced_flywheel_large",
    "age_of_steam:reinforced_gearbox",
    "age_of_steam:reinforced_tjunction",
    "age_of_steam:wooden_axle",
    "age_of_steam:wooden_axle_encased",
    "age_of_steam:wooden_crankshaft_big",
    "age_of_steam:wooden_crankshaft_small",
    "age_of_steam:wooden_distributor_gearbox",
    "age_of_steam:wooden_flywheel",
    "age_of_steam:wooden_flywheel_large",
    "age_of_steam:wooden_gear",
    "age_of_steam:wooden_gearbox",
    "age_of_steam:wooden_hammer",
    "age_of_steam:wooden_tjunction",
    # AOS Fluid Pump
    "aos_fluid_pump:pump",
    # Better Quarry (aos_quarry)
    "aos_quarry:capacity_upgrade",
    "aos_quarry:depth_upgrade",
    "aos_quarry:diamond_tools",
    "aos_quarry:iron_tools",
    "aos_quarry:landmark",
    "aos_quarry:quarry",
    # AOS Workshop Expansion
    "aos_workshop_expansion:conveyor_belt",
    "aos_workshop_expansion:conveyor_engine",
    "aos_workshop_expansion:drill",
    "aos_workshop_expansion:iron_mesh",
    "aos_workshop_expansion:millstone",
    "aos_workshop_expansion:piston",
    "aos_workshop_expansion:piston_extension",
    "aos_workshop_expansion:piston_head",
    "aos_workshop_expansion:sieve",
    "aos_workshop_expansion:sieve_hopper_upgrade",
    "aos_workshop_expansion:spinning_wheel",
    "aos_workshop_expansion:string_mesh",
    "aos_workshop_expansion:woodmill",
    # AW Generators
    "aw_generators:stirling_generator",
    "aw_generators:waterwheel_generator",
    "aw_generators:windmill_blade",
    "aw_generators:windmill_generator"
]

for entry in RECIPES:
    disable_recipe(entry)
    print(f"disabled {entry}")
