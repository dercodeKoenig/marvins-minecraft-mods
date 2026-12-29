package BetterResearchStation;

import BetterResearchStation.BlockEntities.EntityEngineeringStation;
import BetterResearchStation.BlockEntities.EntityResearchStation;
import BetterResearchStation.Blocks.BlockPlaceholder;
import BetterResearchStation.Blocks.EngineeringStation;
import BetterResearchStation.Blocks.ResearchStation;
import BetterResearchStation.Items.ItemResearchBook;
import BetterResearchStation.Items.ItemSpawnResearcher;
import BetterResearchStation.Items.ItemStation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PlayerHeadBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class Registry {
    public static Supplier<Item> registerBlockItem(String name, Supplier<Block> b) {
        return ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
    }

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Main.MODID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(BuiltInRegistries.BLOCK, Main.MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(BuiltInRegistries.ITEM, Main.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, Main.MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TAB = DeferredRegister.create(BuiltInRegistries.CREATIVE_MODE_TAB, Main.MODID);

    public static final Supplier<Block> RESEARCH_STATION = BLOCKS.register("research_station", () -> new ResearchStation());
    public static final Supplier<BlockEntityType<EntityResearchStation>> ENTITY_RESEARCH_STATION = BLOCK_ENTITIES.register("research_station", () -> BlockEntityType.Builder.of(BetterResearchStation.BlockEntities.EntityResearchStation::new, RESEARCH_STATION.get()).build(null));
    public static final Supplier<Item> ITEM_RESEARCH_STATION = ITEMS.register("research_station", () -> new ItemStation(RESEARCH_STATION.get(), "Use the Quill to advance Research, or hire a Researcher NPC."));

    public static final Supplier<Block> ENGINEERING_STATION = BLOCKS.register("engineering_station", () -> new EngineeringStation());
    public static final Supplier<BlockEntityType<EntityEngineeringStation>> ENTITY_ENGINEERING_STATION = BLOCK_ENTITIES.register("engineering_station", () -> BlockEntityType.Builder.of(EntityEngineeringStation::new, ENGINEERING_STATION.get()).build(null));
    public static final Supplier<Item> ITEM_ENGINEERING_STATION = ITEMS.register("engineering_station", () -> new ItemStation(ENGINEERING_STATION.get(), "Use a Hammer to advance Crafting, or hire a Researcher NPC."));

    public static final Supplier<Block> PLACEHOLDER = BLOCKS.register("placeholder", () -> new BlockPlaceholder());

    public static final Supplier<Item> ITEM_RESEARCH_BOOK = ITEMS.register("research_book", () -> new ItemResearchBook());
    public static final Supplier<Item> ITEM_OPEN_RESEARCH_BOOK_1 = ITEMS.register("open_research_book_1", () -> new Item(new Item.Properties()));

    public static final Supplier<Item> ITEM_SPAWN_RESEARCHER = ITEMS.register("spawn_researcher", () -> new ItemSpawnResearcher());

    public static final Supplier<Item> ITEM_IRON_QUILL = ITEMS.register("iron_quill", () -> new Item(new Item.Properties()));

    public static final ResourceLocation IE_HAMMER = ResourceLocation.parse("immersiveengineering:hammer");
    public static final ResourceLocation IRON_QUILL = ResourceLocation.parse("better_research_station:iron_quill");

    public static final Supplier<CreativeModeTab> MY_CREATIVETAB = CREATIVE_TAB.register("research_station", () -> new CustomCreativeTab());

    public static final Supplier<EntityType<ResearcherNPC>> ENTITY_RESEARCHER = ENTITIES.register(
            "researcher",
            () -> EntityType.Builder.of(ResearcherNPC::new, MobCategory.CREATURE).build(Main.MODID+":researcher")
    );

}
