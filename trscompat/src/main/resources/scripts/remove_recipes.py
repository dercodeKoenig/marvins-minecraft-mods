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
    # sugar & paper get a custom recipe with hammer
    "minecraft:sugar_from_sugar_cane",
    "minecraft:paper",

    # Age of Steam: crafting recipes replaced by research recipes.
    "age_of_steam:clutch",
    "age_of_steam:hand_generator",
    "age_of_steam:motor",
    "age_of_steam:reinforced_axle",
    "age_of_steam:reinforced_distributor_gearbox",
    "age_of_steam:reinforced_flywheel_large",
    "age_of_steam:reinforced_gearbox",
    "age_of_steam:reinforced_tjunction",
    "age_of_steam:wooden_axle",
    "age_of_steam:wooden_crankshaft_big",
    "age_of_steam:wooden_crankshaft_small",
    "age_of_steam:wooden_distributor_gearbox",
    "age_of_steam:wooden_flywheel",
    "age_of_steam:wooden_flywheel_large",
    "age_of_steam:wooden_gearbox",
    "age_of_steam:wooden_tjunction",

    # AOS Fluid Pump
    "aos_fluid_pump:pump",

    # Better Pipes (BRS-gated via machinery)
    "betterpipes:auto_pump_upgrade",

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
    "aos_workshop_expansion:millstone",
    "aos_workshop_expansion:piston",
    "aos_workshop_expansion:piston_extension",
    "aos_workshop_expansion:piston_head",
    "aos_workshop_expansion:sieve",
    "aos_workshop_expansion:sieve_hopper_upgrade",
    "aos_workshop_expansion:spinning_wheel",
    "aos_workshop_expansion:woodmill",

    # AW Generators
    "aw_generators:stirling_generator",
    "aw_generators:waterwheel_generator",
    "aw_generators:windmill_generator",

    # Tinkers Classic Complement (unlocked by the refining research instead)
    "tinkersclassiccomplement:melter",
    "tinkersclassiccomplement:heater",
    "tinkersclassiccomplement:alloy_tank",

    # Coke oven bricks gated behind the refining research
    "immersiveengineering:crafting/cokebrick",

    # IE items gated behind the engineering research (BRS crafting recipes)
    "immersiveengineering:crafting/conveyor_basic",
    "immersiveengineering:crafting/fluid_pipe",
    "immersiveengineering:crafting/blueprint_components",
    "immersiveengineering:crafting/blueprint_bullets",
    "immersiveengineering:crafting/item_batcher",
    "immersiveengineering:crafting/sorter",
    "immersiveengineering:crafting/fluid_sorter",
    "immersiveengineering:crafting/rs_engineering",
    "immersiveengineering:crafting/light_engineering",
    "immersiveengineering:crafting/heavy_engineering",

    # IE molds blueprint gated behind the mass_production research (BRS crafting recipe)
    "immersiveengineering:crafting/blueprint_molds",

    # IE weapons gated behind the armaments research (BRS crafting recipes)
    "immersiveengineering:crafting/revolver",
    "immersiveengineering:crafting/chemthrower",
    "immersiveengineering:crafting/railgun",

    # IE turrets gated behind the defense research (BRS crafting recipes)
    "immersiveengineering:crafting/turret_chem",
    "immersiveengineering:crafting/turret_gun",
    "immersive_mechanical:turret_laser",

    # Geology-gated prospecting (BRS crafting recipes)
    "immersiveengineering:crafting/sample_drill",
    "immersivepetroleum:seismic_survey_tool",

    # IE iron/steel components: crafting-table recipes removed, workbench (blueprint) only
    "immersiveengineering:crafting/component_iron",
    "immersiveengineering:crafting/component_steel",

    # MineColonies / Structurize (unlocked by the leadership research)
    "minecolonies:blockhuttownhall",
    "minecolonies:blockpostbox",
    "minecolonies:blockstash",
    "minecolonies:supplycampdeployer",
    "minecolonies:supplychestdeployer",
    "structurize:sceptergold",

    # Railcraft bronze/brass ingots (to be made in smeltery)
    "railcraft:bronze_ingot",
    "railcraft:bronze_ingot_crafted_with_ingots",
    "railcraft:bronze_ingot_from_bronze_nugget",
    "railcraft:brass_ingot",
    "railcraft:brass_ingot_crafted_with_ingots",
    "railcraft:brass_ingot_from_brass_nugget",

    # IE alloy kiln processing (alloying only via Tinkers smeltery / IE arc furnace later)
    "immersiveengineering:alloysmelter/brass",
    "immersiveengineering:alloysmelter/bronze",
    "immersiveengineering:alloysmelter/constantan",
    "immersiveengineering:alloysmelter/electrum",
    "immersiveengineering:alloysmelter/invar",
    "immersiveengineering:alloysmelter/manyullyn",
    "immersiveengineering:alloysmelter/rose_gold",
    "immersiveengineering:alloysmelter/insulating_glass",

    # Extra Railcraft items to be removed
    "railcraft:rolling/nickel_turbine_blade",
    "railcraft:rolling/steel_turbine_blade",
    "railcraft:turbine_disk",
    "railcraft:steam_turbine",
    "railcraft:fluid_fueled_firebox",
    "railcraft:solid_fueled_firebox",
    "railcraft:high_pressure_steam_boiler_tank",
    "railcraft:low_pressure_steam_boiler_tank",
    "railcraft:commercial_steam_engine",
    "railcraft:hobbyist_steam_engine",
    "railcraft:industrial_steam_engine",
    "railcraft:coke_oven_bricks",
    "railcraft:blast_furnace_bricks",
    "railcraft:water_tank_siding",
    "railcraft:feed_station",

    # Metallurgy unlocks (original recipes removed)
    "tinkersclassic:smeltery_controller",
    "tinkersclassic:seared_furnace_controller",
    "tinkersclassic:tinker_tank_controller",
    "immersiveengineering:crafting/blastbrick",
    
    # Hammered plates removed: plates only via clay plate + Tinkers casting
    "immersiveengineering:crafting/plate_aluminum_hammering",
    "immersiveengineering:crafting/plate_constantan_hammering",
    "immersiveengineering:crafting/plate_copper_hammering",
    "immersiveengineering:crafting/plate_electrum_hammering",
    "immersiveengineering:crafting/plate_gold_hammering",
    "immersiveengineering:crafting/plate_iron_hammering",
    "immersiveengineering:crafting/plate_lead_hammering",
    "immersiveengineering:crafting/plate_nickel_hammering",
    "immersiveengineering:crafting/plate_silver_hammering",
    "immersiveengineering:crafting/plate_steel_hammering",
    "immersiveengineering:crafting/plate_uranium_hammering",
    "immersive_mechanical:plate_chrome",
    "immersive_mechanical:plate_nichrome",

    # ChickenChunks / worldspike (BRS-gated via mathematics)
    "chickenchunks:chunk_loader",
    "railcraft:world_spike",
    "railcraft:personal_world_spike",
]

for entry in RECIPES:
    disable_recipe(entry)
    print(f"disabled {entry}")
