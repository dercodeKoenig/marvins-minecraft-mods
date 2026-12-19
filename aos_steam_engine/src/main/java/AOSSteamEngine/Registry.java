package AOSSteamEngine;

import AOSSteamEngine.BlockEntities.*;
import AOSSteamEngine.Blocks.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class Registry {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(BuiltInRegistries.BLOCK, Main.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Main.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(BuiltInRegistries.ITEM, Main.MODID);
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, Main.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(BuiltInRegistries.FLUID, Main.MODID);
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.FLUID_TYPES, Main.MODID);

    public static Supplier<Block> BOILER_TANK = BLOCKS.register("boiler_tank", () -> new BoilerTank());
    public static Supplier<Item> ITEM_BOILER_TANK = registerBlockItem("boiler_tank", BOILER_TANK);
    public static Supplier<BlockEntityType<EntityBoilerTank>> ENTITY_BOILER_TANK = BLOCK_ENTITIES.register("boiler_tank", () -> BlockEntityType.Builder.of(EntityBoilerTank::new, BOILER_TANK.get()).build(null));

    public static Supplier<Block> SOLID_FIREBOX = BLOCKS.register("solid_firebox", () -> new SolidFirebox());
    public static Supplier<Item> ITEM_SOLID_FIREBOX = registerBlockItem("solid_firebox", SOLID_FIREBOX);
    public static Supplier<BlockEntityType<EntitySolidFirebox>> ENTITY_SOLID_FIREBOX = BLOCK_ENTITIES.register("solid_firebox", () -> BlockEntityType.Builder.of(EntitySolidFirebox::new, SOLID_FIREBOX.get()).build(null));

    public static Supplier<Block> FLUID_FIREBOX = BLOCKS.register("fluid_firebox", () -> new FluidFirebox());
    public static Supplier<Item> ITEM_FLUID_FIREBOX = registerBlockItem("fluid_firebox", FLUID_FIREBOX);
    public static Supplier<BlockEntityType<EntityFluidFirebox>> ENTITY_FLUID_FIREBOX = BLOCK_ENTITIES.register("fluid_firebox", () -> BlockEntityType.Builder.of(EntityFluidFirebox::new, FLUID_FIREBOX.get()).build(null));

    public static Supplier<Item> ITEM_VALVE_INPUT = ITEMS.register("valve_input", () -> new Item(new Item.Properties()));
    public static Supplier<Item> ITEM_VALVE_OUTPUT = ITEMS.register("valve_output", () -> new Item(new Item.Properties()));

    public static Supplier<Block> STEAM_PIPE = BLOCKS.register("steam_pipe", () -> new SteamPipe());
    public static Supplier<BlockEntityType<EntitySteamPipe>>  ENTITY_STEAM_PIPE = BLOCK_ENTITIES.register("steam_pipe", () -> BlockEntityType.Builder.of(EntitySteamPipe::new, STEAM_PIPE.get()).build(null));
    public static Supplier<Item> ITEM_STEAM_PIPE = registerBlockItem("steam_pipe", STEAM_PIPE);

    public static Supplier<Block> STEAM_ENGINE = BLOCKS.register("steam_engine", () -> new SteamEngine());
    public static Supplier<BlockEntityType<EntitySteamEngine>>  ENTITY_STEAM_ENGINE = BLOCK_ENTITIES.register("steam_engine", () -> BlockEntityType.Builder.of(EntitySteamEngine::new, STEAM_ENGINE.get()).build(null));
    public static Supplier<Item> ITEM_STEAM_ENGINE = registerBlockItem("steam_engine", STEAM_ENGINE);

    public static Supplier<Block> STEAM_ENGINE_CRANKSHAFT = BLOCKS.register("steam_engine_crankshaft", () -> new SteamEngineCrankshaft());
    public static Supplier<BlockEntityType<EntitySteamEngineCrankshaft>>  ENTITY_STEAM_ENGINE_CRANKSHAFT = BLOCK_ENTITIES.register("steam_engine_crankshaft", () -> BlockEntityType.Builder.of(EntitySteamEngineCrankshaft::new, STEAM_ENGINE_CRANKSHAFT.get()).build(null));
    public static Supplier<Item> ITEM_STEAM_ENGINE_CRANKSHAFT = registerBlockItem("steam_engine_crankshaft", STEAM_ENGINE_CRANKSHAFT);

    public static Supplier<Block> STEAM_ENGINE_HEAVY_BEARING = BLOCKS.register("steam_engine_heavy_bearing", () -> new SteamEngineHeavyBearing());
    public static Supplier<BlockEntityType<EntitySteamEngineHeavyBearing>>  ENTITY_STEAM_ENGINE_HEAVY_BEARING = BLOCK_ENTITIES.register("steam_engine_heavy_bearing", () -> BlockEntityType.Builder.of(EntitySteamEngineHeavyBearing::new, STEAM_ENGINE_HEAVY_BEARING.get()).build(null));
    public static Supplier<Item> ITEM_STEAM_ENGINE_HEAVY_BEARING = registerBlockItem("steam_engine_heavy_bearing", STEAM_ENGINE_HEAVY_BEARING);


    public static final Supplier<SoundEvent> SOUND_STEAM_ENGINE = SOUND_EVENTS.register(
            "steam_engine",
            SoundEvent::createVariableRangeEvent
    );



    public static final Supplier<FluidType> STEAM_TYPE = FLUID_TYPES.register("steam_type", () -> new FluidType(FluidType.Properties.create().density(-500).viscosity(100).temperature(400)));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> STEAM = FLUIDS.register("steam",
            () -> new BaseFlowingFluid.Source(Registry.STEAM_PROPERTIES));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> STEAM_FLOWING = FLUIDS.register("steam_flowing",
            () -> new BaseFlowingFluid.Flowing(Registry.STEAM_PROPERTIES));

    public static final BaseFlowingFluid.Properties STEAM_PROPERTIES = new BaseFlowingFluid.Properties(
            STEAM_TYPE,
            STEAM,
            STEAM_FLOWING
    );

    static Supplier<Item> registerBlockItem(String name, Supplier<Block> b) {
        return ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
    }


}
