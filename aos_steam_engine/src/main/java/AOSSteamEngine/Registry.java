package AOSSteamEngine;

import AOSSteamEngine.BlockEntities.EntityBoilerTank;
import AOSSteamEngine.BlockEntities.EntitySolidFirebox;
import AOSSteamEngine.Blocks.BoilerTank;
import AOSSteamEngine.Blocks.SolidFirebox;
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

    public static Supplier<Block> BOILER_TANK = BLOCKS.register("boiler_tank", () -> new BoilerTank());
    public static Supplier<Item> ITEM_BOILER_TANK = registerBlockItem("boiler_tank", BOILER_TANK);
    public static Supplier<BlockEntityType<EntityBoilerTank>> ENTITY_BOILER_TANK = BLOCK_ENTITIES.register("boiler_tank", () -> BlockEntityType.Builder.of(EntityBoilerTank::new, BOILER_TANK.get()).build(null));

    public static Supplier<Block> SOLID_FIREBOX = BLOCKS.register("solid_firebox", () -> new SolidFirebox());
    public static Supplier<Item> ITEM_SOLID_FIREBOX = registerBlockItem("solid_firebox", SOLID_FIREBOX);
    public static Supplier<BlockEntityType<EntitySolidFirebox>> ENTITY_SOLID_FIREBOX = BLOCK_ENTITIES.register("solid_firebox", () -> BlockEntityType.Builder.of(EntitySolidFirebox::new, SOLID_FIREBOX.get()).build(null));

    static Supplier<Item> registerBlockItem(String name, Supplier<Block> b) {
        return ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
    }


}
