package AgeOfSteam;

import AgeOfSteam.Blocks.Mechanics.Clutch.BlockClutch;
import AgeOfSteam.Blocks.Mechanics.Clutch.EntityClutch;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.BlockBigWoodenCrankShaft;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.EntityBigWoodenCrankShaft;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.EntitySmallWoodenCrankShaft;
import AgeOfSteam.Blocks.Mechanics.DistributorGearbox.BlockReinforcedDistributorGearbox;
import AgeOfSteam.Blocks.Mechanics.DistributorGearbox.BlockWoodenDistributorGearbox;
import AgeOfSteam.Blocks.Mechanics.DistributorGearbox.EntityReinforcedDistributorGearbox;
import AgeOfSteam.Blocks.Mechanics.DistributorGearbox.EntityWoodenDistributorGearbox;
import AgeOfSteam.Blocks.Mechanics.FlyWheel.*;
import AgeOfSteam.Blocks.Mechanics.Gearbox.BlockReinforcedGearbox;
import AgeOfSteam.Blocks.Mechanics.Gearbox.BlockWoodenGearbox;
import AgeOfSteam.Blocks.Mechanics.Gearbox.EntityReinforcedGearbox;
import AgeOfSteam.Blocks.Mechanics.Gearbox.EntityWoodenGearbox;
import AgeOfSteam.Blocks.Mechanics.TJunction.BlockReinforcedTJunction;
import AgeOfSteam.Blocks.Mechanics.TJunction.BlockWoodenTJunction;
import AgeOfSteam.Blocks.Mechanics.TJunction.EntityReinforcedTJuntion;
import AgeOfSteam.Blocks.Mechanics.TJunction.EntityWoodenTJuntion;
import AgeOfSteam.Blocks.SimpleBlocks.BlockCasing;
import AgeOfSteam.Blocks.Mechanics.Axle.*;
import AgeOfSteam.Blocks.Mechanics.BlockMotor.BlockMotor;
import AgeOfSteam.Blocks.Mechanics.BlockMotor.EntityMotor;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.BlockSmallWoodenCrankShaft;
import AgeOfSteam.Blocks.Mechanics.HandGenerator.BlockHandGenerator;
import AgeOfSteam.Blocks.Mechanics.HandGenerator.EntityHandGenerator;
import AgeOfSteam.Blocks.SimpleBlocks.BlockCasingSlab;
import AgeOfSteam.Items.ItemHammer;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class Registry {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(BuiltInRegistries.BLOCK, Main.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Main.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(BuiltInRegistries.ITEM, Main.MODID);

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TAB = DeferredRegister.create(BuiltInRegistries.CREATIVE_MODE_TAB, Main.MODID);
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS = DeferredRegister.create(NeoForgeRegistries.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Main.MODID);
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, Main.MODID);

    public static Supplier<Item> registerBlockItem(String name, Supplier<Block> b){
        return ITEMS.register(name,() -> new BlockItem(b.get(), new Item.Properties()));
    }

    public static final Supplier<Block> WOODEN_AXLE = BLOCKS.register("wooden_axle", () -> new BlockWoodenAxle());
    public static final Supplier<BlockEntityType<EntityWoodenAxle>> ENTITY_WOODEN_AXLE = BLOCK_ENTITIES.register("wooden_axle", () -> BlockEntityType.Builder.of(EntityWoodenAxle::new, WOODEN_AXLE.get()).build(null));

    public static final Supplier<Block> WOODEN_AXLE_ENCASED = BLOCKS.register("wooden_axle_encased", () -> new BlockWoodenAxleEncased());
    public static final Supplier<BlockEntityType<EntityWoodenAxleEncased>> ENTITY_WOODEN_AXLE_ENCASED = BLOCK_ENTITIES.register("wooden_axle_encased", () -> BlockEntityType.Builder.of(EntityWoodenAxleEncased::new, WOODEN_AXLE_ENCASED.get()).build(null));

    public static final Supplier<Block> REINFORCED_AXLE = BLOCKS.register("reinforced_axle", () -> new BlockReinforcedAxle());
    public static final Supplier<BlockEntityType<EntityReinforcedAxle>> ENTITY_REINFORCED_AXLE = BLOCK_ENTITIES.register("reinforced_axle", () -> BlockEntityType.Builder.of(EntityReinforcedAxle::new, REINFORCED_AXLE.get()).build(null));

    public static final Supplier<Block> REINFORCED_AXLE_ENCASED = BLOCKS.register("reinforced_axle_encased", () -> new BlockReinforcedAxleEncased());
    public static final Supplier<BlockEntityType<EntityReinforcedAxleEncased>> ENTITY_REINFORCED_AXLE_ENCASED = BLOCK_ENTITIES.register("reinforced_axle_encased", () -> BlockEntityType.Builder.of(EntityReinforcedAxleEncased::new, REINFORCED_AXLE_ENCASED.get()).build(null));

    public static final Supplier<Block> WOODEN_FLYWHEEL = BLOCKS.register("wooden_flywheel", () -> new BlockWoodenFlyWheel());
    public static final Supplier<BlockEntityType<EntityWoodenFlyWheel>> ENTITY_WOODEN_FLYWHEEL = BLOCK_ENTITIES.register("wooden_flywheel", () -> BlockEntityType.Builder.of(EntityWoodenFlyWheel::new, WOODEN_FLYWHEEL.get()).build(null));

    public static final Supplier<Block> WOODEN_FLYWHEEL_LARGE = BLOCKS.register("wooden_flywheel_large", () -> new BlockWoodenFlyWheelLarge());
    public static final Supplier<BlockEntityType<EntityWoodenFlyWheelLarge>> ENTITY_WOODEN_FLYWHEEL_LARGE = BLOCK_ENTITIES.register("wooden_flywheel_large", () -> BlockEntityType.Builder.of(EntityWoodenFlyWheelLarge::new, WOODEN_FLYWHEEL_LARGE.get()).build(null));

    public static final Supplier<Block> REINFORCED_FLYWHEEL_LARGE = BLOCKS.register("reinforced_flywheel_large", () -> new BlockReinforcedFlyWheelLarge());
    public static final Supplier<BlockEntityType<EntityReinforcedFlyWheelLarge>> ENTITY_REINFORCED_FLYWHEEL_LARGE = BLOCK_ENTITIES.register("reinforced_flywheel_large", () -> BlockEntityType.Builder.of(EntityReinforcedFlyWheelLarge::new, REINFORCED_FLYWHEEL_LARGE.get()).build(null));

    public static final Supplier<Block> SMALL_WOODEN_CRANKSHAFT = BLOCKS.register("wooden_crankshaft_small", () -> new BlockSmallWoodenCrankShaft());
    public static final Supplier<BlockEntityType<EntitySmallWoodenCrankShaft>> ENTITY_SMALL_WOODEN_CRANKSHAFT = BLOCK_ENTITIES.register("wooden_crankshaft_small", () -> BlockEntityType.Builder.of(EntitySmallWoodenCrankShaft::new, SMALL_WOODEN_CRANKSHAFT.get()).build(null));

    public static final Supplier<Block> BIG_WOODEN_CRANKSHAFT = BLOCKS.register("wooden_crankshaft_big", () -> new BlockBigWoodenCrankShaft());
    public static final Supplier<BlockEntityType<EntityBigWoodenCrankShaft>> ENTITY_BIG_WOODEN_CRANKSHAFT = BLOCK_ENTITIES.register("wooden_crankshaft_big", () -> BlockEntityType.Builder.of(EntityBigWoodenCrankShaft::new, BIG_WOODEN_CRANKSHAFT.get()).build(null));

    public static final Supplier<Block> WOODEN_GEARBOX = BLOCKS.register("wooden_gearbox", () -> new BlockWoodenGearbox());
    public static final Supplier<BlockEntityType<EntityWoodenGearbox>> ENTITY_WOODEN_GEARBOX = BLOCK_ENTITIES.register("wooden_gearbox", () -> BlockEntityType.Builder.of(EntityWoodenGearbox::new, WOODEN_GEARBOX.get()).build(null));

    public static final Supplier<Block> REINFORCED_GEARBOX = BLOCKS.register("reinforced_gearbox", () -> new BlockReinforcedGearbox());
    public static final Supplier<BlockEntityType<EntityReinforcedGearbox>> ENTITY_REINFORCED_GEARBOX = BLOCK_ENTITIES.register("reinforced_gearbox", () -> BlockEntityType.Builder.of(EntityReinforcedGearbox::new, REINFORCED_GEARBOX.get()).build(null));

    public static final Supplier<Block> WOODEN_DISTRIBUTOR_GEARBOX = BLOCKS.register("wooden_distributor_gearbox", () -> new BlockWoodenDistributorGearbox());
    public static final Supplier<BlockEntityType<EntityWoodenDistributorGearbox>> ENTITY_WOODEN_DISTRIBUTOR_GEARBOX = BLOCK_ENTITIES.register("wooden_distributor_gearbox", () -> BlockEntityType.Builder.of(EntityWoodenDistributorGearbox::new, WOODEN_DISTRIBUTOR_GEARBOX.get()).build(null));

    public static final Supplier<Block> REINFORCED_DISTRIBUTOR_GEARBOX = BLOCKS.register("reinforced_distributor_gearbox", () -> new BlockReinforcedDistributorGearbox());
    public static final Supplier<BlockEntityType<EntityReinforcedDistributorGearbox>> ENTITY_REINFORCED_DISTRIBUTOR_GEARBOX = BLOCK_ENTITIES.register("reinforced_distributor_gearbox", () -> BlockEntityType.Builder.of(EntityReinforcedDistributorGearbox::new, REINFORCED_DISTRIBUTOR_GEARBOX.get()).build(null));

    public static final Supplier<Block> WOODEN_TJUNCTION = BLOCKS.register("wooden_tjunction", () -> new BlockWoodenTJunction());
    public static final Supplier<BlockEntityType<EntityWoodenTJuntion>> ENTITY_WOODEN_TJUNCTION = BLOCK_ENTITIES.register("wooden_tjunction", () -> BlockEntityType.Builder.of(EntityWoodenTJuntion::new, WOODEN_TJUNCTION.get()).build(null));

    public static final Supplier<Block> REINFORCED_TJUNCTION = BLOCKS.register("reinforced_tjunction", () -> new BlockReinforcedTJunction());
    public static final Supplier<BlockEntityType<EntityReinforcedTJuntion>> ENTITY_REINFORCED_TJUNCTION = BLOCK_ENTITIES.register("reinforced_tjunction", () -> BlockEntityType.Builder.of(EntityReinforcedTJuntion::new, REINFORCED_TJUNCTION.get()).build(null));

    public static final Supplier<Block> MOTOR = BLOCKS.register("motor", () -> new BlockMotor());
    public static final Supplier<BlockEntityType<EntityMotor>> ENTITY_MOTOR = BLOCK_ENTITIES.register("motor", () -> BlockEntityType.Builder.of(EntityMotor::new, MOTOR.get()).build(null));

    public static final Supplier<Block> CLUTCH = BLOCKS.register("clutch", () -> new BlockClutch());
    public static final Supplier<BlockEntityType<EntityClutch>> ENTITY_CLUTCH = BLOCK_ENTITIES.register("clutch", () -> BlockEntityType.Builder.of(EntityClutch::new, CLUTCH.get()).build(null));

    public static final Supplier<Block> HAND_GENERATOR = BLOCKS.register("hand_generator", () -> new BlockHandGenerator());
    public static final Supplier<BlockEntityType<EntityHandGenerator>> ENTITY_HAND_GENERATOR = BLOCK_ENTITIES.register("hand_generator", () -> BlockEntityType.Builder.of(EntityHandGenerator::new, HAND_GENERATOR.get()).build(null));

    public static final Supplier<Block> CASING = BLOCKS.register("casing", () -> new BlockCasing());
    public static final Supplier<Block> CASING_SLAB = BLOCKS.register("casing_slab", () -> new BlockCasingSlab());


    public static final Supplier<Item> ITEM_WOODEN_HAMMER = ITEMS.register("wooden_hammer", () ->new ItemHammer(Tiers.WOOD));
    public static final Supplier<Item> ITEM_STONE_HAMMER = ITEMS.register("stone_hammer", () ->new ItemHammer(Tiers.STONE));
    public static final Supplier<Item> ITEM_IRON_HAMMER = ITEMS.register("iron_hammer", () ->new ItemHammer(Tiers.IRON));
    public static final Supplier<Item> ITEM_DIAMOND_HAMMER = ITEMS.register("diamond_hammer", () ->new ItemHammer(Tiers.DIAMOND));

    public static final Supplier<Item> ITEM_WOODEN_GEAR = ITEMS.register("wooden_gear", () ->new Item(new Item.Properties()));
    public static final Supplier<Item> ITEM_IRON_GEAR = ITEMS.register("iron_gear", () ->new Item(new Item.Properties()));
    public static final Supplier<Item> ITEM_STEEL_GEAR = ITEMS.register("steel_gear", () ->new Item(new Item.Properties()));


    public static final Supplier<CreativeModeTab> AOS_CREATIVETAB = CREATIVE_TAB.register(
            "age_of_steam",()->
                    CreativeModeTab.builder()
                            .title(Component.literal("Age Of Steam"))
                            .icon(()->new ItemStack(ITEM_WOODEN_HAMMER.get()))
                            .build()
    );

    static {
        registerBlockItem("wooden_axle", WOODEN_AXLE);
        registerBlockItem("reinforced_axle", REINFORCED_AXLE);
        registerBlockItem("wooden_axle_encased", WOODEN_AXLE_ENCASED);
        registerBlockItem("reinforced_axle_encased", REINFORCED_AXLE_ENCASED);

        registerBlockItem("wooden_flywheel", WOODEN_FLYWHEEL);
        registerBlockItem("wooden_flywheel_large", WOODEN_FLYWHEEL_LARGE);
        registerBlockItem("reinforced_flywheel_large", REINFORCED_FLYWHEEL_LARGE);

        registerBlockItem("wooden_crankshaft_small", SMALL_WOODEN_CRANKSHAFT);
        registerBlockItem("wooden_crankshaft_big", BIG_WOODEN_CRANKSHAFT);

        registerBlockItem("wooden_distributor_gearbox", WOODEN_DISTRIBUTOR_GEARBOX);
        registerBlockItem("reinforced_distributor_gearbox", REINFORCED_DISTRIBUTOR_GEARBOX);

        registerBlockItem("wooden_gearbox", WOODEN_GEARBOX);
        registerBlockItem("reinforced_gearbox", REINFORCED_GEARBOX);

        registerBlockItem("wooden_tjunction", WOODEN_TJUNCTION);
        registerBlockItem("reinforced_tjunction", REINFORCED_TJUNCTION);

        registerBlockItem("motor", MOTOR);

        registerBlockItem("clutch", CLUTCH);

        registerBlockItem("hand_generator", HAND_GENERATOR);

        registerBlockItem("casing", CASING);
        registerBlockItem("casing_slab", CASING_SLAB);
    }


    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<ItemHammer.HammerCrushModifier>> HAMMER_CRUSH_LOOT_MODIFIER = LOOT_MODIFIERS.register("hammer_crush", () -> ItemHammer.HammerCrushModifier.CODEC);

    public static final Supplier<SoundEvent> SOUND_MOTOR = SOUND_EVENTS.register("motor", SoundEvent::createVariableRangeEvent);

    public static final TagKey<Block> TAG_HAMMER_CRUSH_TO_GRAVEL = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(Main.MODID, "hammer_crush_to_gravel"));

    public static void register(IEventBus modBus) {
        SOUND_EVENTS.register(modBus);
        CREATIVE_TAB.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        LOOT_MODIFIERS.register(modBus);
    }

}
