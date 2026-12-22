package BetterResearchStation.BlockEntities;

import BetterResearchStation.Blocks.ResearchStation;
import BetterResearchStation.RecipeManagement.CurrentRecipe;
import BetterResearchStation.Utils.FloodscanBlockSearch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.*;

import static BetterResearchStation.Registry.*;

public abstract class EntityStationBase extends BlockEntity {
    public static final int blockScanRadius = 16;
    public static final Map<Level, Set<BlockPos>> knownStations = new HashMap<>();

    // the child class can use these
    public String customInfoString = "";
    public int customInfoTimeout = 0;

    // block scanning
    public Set<BlockPos> knownInventories;
    public Set<BlockPos> knownCraftingTables;
    public Set<BlockPos> knownSkyVisiblePositions;
    public Set<BlockPos> tmp_knownInventories;
    public Set<BlockPos> tmp_knownCraftingTables;
    public Set<BlockPos> tmp_knownSkyVisiblePositions;
    public FloodscanBlockSearch floodscanBlockSearch;

    public ItemStackHandler researchBookInventory; // stations require research book
    public UUID currentWorkerUUID; // the uuid of the npc currently working here
    public int currentWorkerTimeout; // after this timeout runs out, set worker to null so other npc may start working

    public EntityStationBase(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
        knownInventories = new HashSet<>();
        knownCraftingTables = new HashSet<>();
        knownSkyVisiblePositions = new HashSet<>();
        tmp_knownInventories = new HashSet<>();
        tmp_knownCraftingTables = new HashSet<>();
        tmp_knownSkyVisiblePositions = new HashSet<>();

        floodscanBlockSearch = new FloodscanBlockSearch() {
            public void checkTargetBlocksAround(Level l, BlockPos pos) {
                // check inventories at y and y+1
                for (int y = 0; y <= 1; y++) {
                    for (int x = -1; x <= 1; x++) {
                        BlockPos target = pos.offset(x, y, 0);
                        if (l.getCapability(Capabilities.ItemHandler.BLOCK, target, null, null, Direction.UP) instanceof IItemHandler)
                            tmp_knownInventories.add(target);
                    }
                    for (int z = -1; z <= 1; z++) {
                        BlockPos target = pos.offset(0, y, z);
                        if (l.getCapability(Capabilities.ItemHandler.BLOCK, target, null, null, Direction.UP) instanceof IItemHandler)
                            tmp_knownInventories.add(target);
                    }
                }
                // check crafting stations at y
                for (int x = -1; x <= 1; x++) {
                    BlockPos target = pos.offset(x, 0, 0);
                    if (l.getBlockState(target).is(Blocks.CRAFTING_TABLE)) tmp_knownCraftingTables.add(target);
                }
                for (int z = -1; z <= 1; z++) {
                    BlockPos target = pos.offset(0, 0, z);
                    if (l.getBlockState(target).is(Blocks.CRAFTING_TABLE)) tmp_knownCraftingTables.add(target);
                }
                // check if nearby blocks can see sky
                boolean allCanSeeSky = true;
                for (int z = -1; z <= 1; z++) {
                    for (int x = -1; x <= 1; x++) {
                        BlockPos target = pos.offset(x, 1, z);
                        if (!level.canSeeSky(target)) {
                            allCanSeeSky = false;
                        }
                    }
                }
                if (allCanSeeSky) tmp_knownSkyVisiblePositions.add(pos);
            }
        };

        researchBookInventory = new ItemStackHandler(1) {
            @Override
            public void onContentsChanged(int slot) {
                BlockState state = level.getBlockState(getBlockPos());
                if (state.is(RESEARCH_STATION.get()) || state.is(ENGINEERING_STATION.get())) {
                    if (getStackInSlot(0).isEmpty())
                        level.setBlock(getBlockPos(), state.setValue(ResearchStation.HAS_BOOK, false), 3);
                    else level.setBlock(getBlockPos(), state.setValue(ResearchStation.HAS_BOOK, true), 3);
                }
                setChanged();
            }

            @Override
            protected int getStackLimit(int slot, ItemStack stack) {
                return 1;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return stack.getItem().equals(ITEM_RESEARCH_BOOK.get());
            }
        };
    }

    public abstract boolean hasWorkForNpc();

    @Override
    public void onLoad() {
        super.onLoad();
        floodscanBlockSearch.reset(getBlockPos(), level, blockScanRadius);
        knownStations.putIfAbsent(level, new HashSet<>());
        knownStations.get(level).add(getBlockPos());
    }
    @Override
    public void setRemoved(){
        knownStations.get(level).remove(getBlockPos());
    }

    public void tick() {
        if (!level.isClientSide) {
            if (currentWorkerTimeout > 0)
                currentWorkerTimeout--;
            if (currentWorkerTimeout == 0)
                currentWorkerUUID = null;

            if (customInfoTimeout > 0)
                customInfoTimeout--;
            if (customInfoTimeout == 0)
                customInfoString = null;


            if (Math.random() < 0.002 && !floodscanBlockSearch.hasWork()) {
                tmp_knownCraftingTables.clear();
                tmp_knownInventories.clear();
                tmp_knownSkyVisiblePositions.clear();
                floodscanBlockSearch.reset(getBlockPos(), level, blockScanRadius);
            }
            if (floodscanBlockSearch.hasWork()) {
                floodscanBlockSearch.tick();
                if (!floodscanBlockSearch.hasWork()) {
                    knownInventories.clear();
                    knownInventories.addAll(tmp_knownInventories);
                    knownCraftingTables.clear();
                    knownCraftingTables.addAll(tmp_knownCraftingTables);
                    knownSkyVisiblePositions.clear();
                    knownSkyVisiblePositions.addAll(tmp_knownSkyVisiblePositions);
                }
            }
        }
    }

    public void setCustomInfo(String info, int ticks) {
        customInfoString = info;
        customInfoTimeout = ticks;
    }

    public void setCurrentWorker(UUID workerId) {
        currentWorkerUUID = workerId;
        currentWorkerTimeout = 200;
    }


    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("researchBookInventory", researchBookInventory.serializeNBT(registries));
    }

    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        researchBookInventory.deserializeNBT(registries, tag.getCompound("researchBookInventory"));
    }
}
