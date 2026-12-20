package AOSQuarry;

import AOSQuarry.BlockEntities.EntityLandmark;
import AOSQuarry.BlockEntities.EntityQuarry;
import AOSQuarry.Blocks.Landmark;
import AOSQuarry.Blocks.Quarry;
import AOSQuarry.Blocks.StructurePipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class Registry {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(BuiltInRegistries.BLOCK, Main.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Main.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(BuiltInRegistries.ITEM, Main.MODID);

    public static Supplier<Item> registerBlockItem(String name, Supplier<Block> b) {
        return ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
    }

    public static Supplier<Block> STRUCTURE = BLOCKS.register("structure", () -> new StructurePipe());
    public static Supplier<Item> ITEM_STRUCTURE = registerBlockItem("structure", STRUCTURE);

    public static Supplier<Block> QUARRY = BLOCKS.register("quarry", () -> new Quarry());
    public static Supplier<Item> ITEM_QUARRY = registerBlockItem("quarry", QUARRY);
    public static Supplier<BlockEntityType<EntityQuarry>> ENTITY_QUARRY = BLOCK_ENTITIES.register("quarry", () -> BlockEntityType.Builder.of(EntityQuarry::new, QUARRY.get()).build(null));

    public static Supplier<Block> LANDMARK = BLOCKS.register("landmark", () -> new Landmark());
    public static Supplier<Item> ITEM_LANDMARK = registerBlockItem("landmark", LANDMARK);
    public static Supplier<BlockEntityType<EntityLandmark>> ENTITY_LANDMARK = BLOCK_ENTITIES.register("landmark", () -> BlockEntityType.Builder.of(EntityLandmark::new, LANDMARK.get()).build(null));

    public static Supplier<Item> ITEM_IRON_TOOL_UPGRADE = ITEMS.register("iron_tools", () -> new Item(new Item.Properties()));
    public static Supplier<Item> ITEM_DIAMOND_TOOL_UPGRADE = ITEMS.register("diamond_tools", () -> new Item(new Item.Properties()));
    public static Supplier<Item> ITEM_DEPTH_UPGRADE = ITEMS.register("depth_upgrade", () -> new Item(new Item.Properties()));
    public static Supplier<Item> ITEM_CAPACITY_UPGRADE = ITEMS.register("capacity_upgrade", () -> new Item(new Item.Properties()));






}
