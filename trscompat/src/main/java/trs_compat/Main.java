package trs_compat;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

@Mod(Main.MODID)
public class Main {
    public static final String MODID = "trscompat";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(net.minecraft.core.registries.Registries.ITEM, MODID);
    public static final Supplier<Item> CLAY_PLATE = ITEMS.register("clay_plate", () -> new Item(new Item.Properties()));
    public static final Supplier<Item> FIBER_MASH = ITEMS.register("fiber_mash", () -> new Item(new Item.Properties()));

    public Main(IEventBus modEventBus, ModContainer modContainer) {
        ToolShapelessCraftingRecipe.SERIALIZERS.register(modEventBus);
        SugarcaneRecipe.SERIALIZERS.register(modEventBus);
        ITEMS.register(modEventBus);

        modEventBus.addListener(this::onAddPackFinders);
        modEventBus.addListener(this::onBuildCreativeTab);
    }

    private void onAddPackFinders(AddPackFindersEvent event) {
        // Register for whichever pack type this event is for. The event fires once
        // for SERVER_DATA (recipes/tags) and once for CLIENT_RESOURCES (lang/models),
        // so this single call covers both: data overrides server-side, lang overrides
        // client-side. TOP position means our pack is applied last and always wins.
        event.addPackFinders(
                ResourceLocation.fromNamespaceAndPath(MODID, "datapack"),
                event.getPackType(),
                Component.literal("TRS Compat"),
                PackSource.DEFAULT,
                true,
                Pack.Position.TOP);
    }

    private void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTab().equals(AgeOfSteam.Registry.AOS_CREATIVETAB.get())) {
            event.accept(new ItemStack(CLAY_PLATE.get()), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.accept(new ItemStack(FIBER_MASH.get()), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }
}