package AOSQuarry;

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

    public static Supplier<Block> STRUCTURE = BLOCKS.register("structure", () -> new StructurePipe());
    public static Supplier<Item> ITEM_STRUCTURE = registerBlockItem("structure", STRUCTURE);

    public static Supplier<Block> QUARRY = BLOCKS.register("quarry", () -> new Quarry());
    public static Supplier<Item> ITEM_QUARRY = registerBlockItem("quarry", QUARRY);

    public static Supplier<BlockEntityType<EntityQuarry>> ENTITY_QUARRY = BLOCK_ENTITIES.register("quarry", () -> BlockEntityType.Builder.of(EntityQuarry::new, QUARRY.get()).build(null));

    public static Supplier<Item> registerBlockItem(String name, Supplier<Block> b) {
        return ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
    }




}
