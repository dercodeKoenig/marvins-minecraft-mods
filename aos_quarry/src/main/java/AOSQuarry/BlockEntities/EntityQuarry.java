package AOSQuarry.BlockEntities;

import AOSQuarry.Registry;
import AOSQuarry.Blocks.StructurePipe;
import AOSQuarry.utils.BoundingBox;
import AOSQuarry.utils.BoxBlockScanner;
import AOSQuarry.utils.Utils;
import ARLib.gui.GuiHandlerBlockEntity;
import ARLib.gui.modules.guiModuleItemHandlerSlot;
import ARLib.gui.modules.guiModuleItemPreview;
import ARLib.gui.modules.guiModulePlayerInventorySlot;
import ARLib.network.INetworkTagReceiver;
import ARLib.network.PacketBlockEntity;
import AgeOfSteam.Core.AbstractMechanicalBlock;
import AgeOfSteam.Core.IMechanicalBlockProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static AOSQuarry.Registry.*;

public class EntityQuarry extends BlockEntity implements IMechanicalBlockProvider, INetworkTagReceiver {

    static double RESISTANCE_FACTOR = 100;  // resistance = energyIn * this
    static double ENERGY_FACTOR = 1; // energyIn = rotationSpeed * this
    static double MAX_ENERGY_IN = 15; // caps energy input
    static double MAX_ENERGY_IN_MOVE = 1; // caps energy input for movement
    static double ENERGY_STRUCTURE_CLEAR_BLOCK = 50;
    static double ENERGY_STRUCTURE_PLACE = 30;
    static double ENERGY_MOVE_BLOCK = 20;
    static double ENERGY_BREAK_ADVANCE_PERCENT = 1;

    public BoundingBox bounds = new BoundingBox();
    public TreeSet<BlockPos> workPositions = null;
    public BoxBlockScanner topScanner;
    public BoxBlockScanner bottomScanner;
    public boolean capacityUpgrade = false;
    public boolean depthUpgrade = false;
    public int toolLevel = 0;

    public Vec3 targetPos = Vec3.ZERO; // where to go
    public Vec3 currentPos = Vec3.ZERO; // where we are
    public Vec3 lastPos = Vec3.ZERO; // where we were last tick for smooth rendering interpolation
    public Vec3 currentPosServer = Vec3.ZERO; // on client: where we are on server for interpolation
    public Vec3 dockingPos = Vec3.ZERO; // where to unload

    public GuiHandlerBlockEntity guiHandler = new GuiHandlerBlockEntity(this);
    public ItemStackHandler inventory;
    public ItemStackHandler upgrades;

    public boolean isUnloading = false;
    public List<ItemStack> minedStacks = new LinkedList<>();

    boolean cachedIsStructureComplete = false;
    TreeSet<BlockPos> cachedStructurePositions = null;

    BlockPos currentlyBreakingBlock = BlockPos.ZERO;
    int breakPercent = 0;

    double energy;
    double currentResistance;

    public AbstractMechanicalBlock myMechanicalBlock = new AbstractMechanicalBlock(1, this) {
        @Override
        public double getMaxStress() {
            return 10000;
        }

        @Override
        public double getInertia(Direction direction) {
            return 1;
        }

        @Override
        public double getTorqueResistance(Direction direction) {
            return currentResistance + 10;
        }

        @Override
        public double getTorqueProduced(Direction direction) {
            return 0;
        }

        @Override
        public double getRotationMultiplierToInside(@Nullable Direction direction) {
            return 1;
        }
    };

    public EntityQuarry(BlockPos pos, BlockState blockState) {
        super(ENTITY_QUARRY.get(), pos, blockState);
        myMechanicalBlock.resetRotationAfterX = 360 * 2;

        upgrades = new ItemStackHandler(3) {
            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }

            @Override
            public void onContentsChanged(int slot) {
                scanUpgradeSlots();
                setChanged();
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                if (slot == 0 && (stack.is(ITEM_IRON_TOOL_UPGRADE.get()) || stack.is(ITEM_DIAMOND_TOOL_UPGRADE.get())))
                    return true;
                if (slot == 1 && stack.is(ITEM_CAPACITY_UPGRADE.get()))
                    return true;
                if (slot == 2 && stack.is(ITEM_DEPTH_UPGRADE.get()))
                    return true;
                return false;
            }
        };

        inventory = new ItemStackHandler(27) {
            @Override
            public void onContentsChanged(int slot) {
                setChanged();
            }
        };

        guiModuleItemHandlerSlot upgrade1 = new guiModuleItemHandlerSlot(0, upgrades, 0, 0, 1, guiHandler, 7, 7);
        guiModuleItemHandlerSlot upgrade2 = new guiModuleItemHandlerSlot(1, upgrades, 1, 0, 1, guiHandler, 27, 7);
        guiModuleItemHandlerSlot upgrade3 = new guiModuleItemHandlerSlot(2, upgrades, 2, 0, 1, guiHandler, 47, 7);
        guiHandler.modules.add(upgrade1);
        guiHandler.modules.add(upgrade2);
        guiHandler.modules.add(upgrade3);

        guiHandler.modules.add(new guiModuleItemPreview(guiHandler, 80, 7, new ItemStack(ITEM_IRON_TOOL_UPGRADE.get())));
        guiHandler.modules.add(new guiModuleItemPreview(guiHandler, 100, 7, new ItemStack(ITEM_CAPACITY_UPGRADE.get())));
        guiHandler.modules.add(new guiModuleItemPreview(guiHandler, 120, 7, new ItemStack(ITEM_DEPTH_UPGRADE.get())));

        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 9; x++) {
                int slotId = x + y * 9;
                int px = 7 + x * 18;
                int py = 30 + y * 18;
                guiModuleItemHandlerSlot slot = new guiModuleItemHandlerSlot(slotId + 5, inventory, slotId, 0, 1, guiHandler, px, py);
                guiHandler.modules.add(slot);
            }
        }
        guiHandler.modules.addAll(guiModulePlayerInventorySlot.makePlayerHotbarModules(7, 156, 100, 1, 0, guiHandler));
        guiHandler.modules.addAll(guiModulePlayerInventorySlot.makePlayerInventoryModules(7, 96, 200, 1, 0, guiHandler));
    }

    @Override
    public void onLoad() {
        myMechanicalBlock.mechanicalOnload();
        if (!level.isClientSide) {
            if (!bounds.isCreated()) {
                findBoundsAfterPlacement();
            }
            Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
            if (facing.getAxis() == Direction.Axis.X)
                workPositions = new TreeSet<>(
                        Comparator.comparingInt((Vec3i p) -> -p.getY())
                                .thenComparingInt((p) -> p.getX() * facing.getStepX())
                                .thenComparingInt((p) -> p.getZ() * facing.getCounterClockWise().getStepZ())
                );
            else
                workPositions = new TreeSet<>(
                        Comparator.comparingInt((Vec3i p) -> -p.getY())
                                .thenComparingInt((p) -> p.getZ() * facing.getStepZ())
                                .thenComparingInt((p) -> p.getX() * facing.getCounterClockWise().getStepX())
                );
            setupBlockScanners();
            scanUpgradeSlots();
        } else {
            CompoundTag tag = new CompoundTag();
            tag.putInt("request_update_tag", 0);
            PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(this, tag));
        }

        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        dockingPos = Vec3.atLowerCornerOf(getBlockPos().relative(facing.getOpposite(), 2)).subtract(0, 0.5, 0);
        currentPos = dockingPos;
        targetPos = dockingPos;
    }

    public void markStructureIncomplete() {
        cachedIsStructureComplete = false;
        currentPos = dockingPos;
        sendUpdateTag(null);
        setChanged();
    }

    public boolean isStructureComplete() {
        return cachedIsStructureComplete;
    }

    public boolean isAtTargetPos() {
        return currentPos.distanceToSqr(targetPos) < 0.001 * 0.001;
    }

    public Set<BlockPos> getStructurePositions() {
        if (cachedStructurePositions == null) {
            BlockPos mainPos = getBlockPos();
            cachedStructurePositions = new TreeSet<>(Comparator.comparingInt(Vec3i::getY).thenComparingDouble((p) -> p.distManhattan(mainPos)).thenComparingInt(Vec3i::getZ).thenComparingInt(Vec3i::getX));
            cachedStructurePositions.addAll(bounds.edgePositions());
        }
        return cachedStructurePositions;
    }

    public void scanUpgradeSlots() {
        depthUpgrade = upgrades.getStackInSlot(2).is(ITEM_DEPTH_UPGRADE.get());
        capacityUpgrade = upgrades.getStackInSlot(1).is(ITEM_CAPACITY_UPGRADE.get());
        toolLevel = 0;
        if (upgrades.getStackInSlot(0).is(ITEM_IRON_TOOL_UPGRADE.get()))
            toolLevel = 1;
        if (upgrades.getStackInSlot(0).is(ITEM_DIAMOND_TOOL_UPGRADE.get()))
            toolLevel = 2;
        setupBlockScanners();
        targetPos = currentPos;
        sendUpdateTag(null);
    }

    public List<ItemStack> getTools() {
        List<ItemStack> mineItems = new LinkedList<>();
        if (toolLevel == 0)
            mineItems = List.of(new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_AXE), new ItemStack(Items.STONE_SHOVEL), new ItemStack(Items.STONE_HOE), new ItemStack(Items.STONE_SWORD));
        if (toolLevel == 1)
            mineItems = List.of(new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_SHOVEL), new ItemStack(Items.IRON_HOE), new ItemStack(Items.IRON_SWORD));
        if (toolLevel == 2)
            mineItems = List.of(new ItemStack(Items.DIAMOND_PICKAXE), new ItemStack(Items.DIAMOND_AXE), new ItemStack(Items.DIAMOND_SHOVEL), new ItemStack(Items.DIAMOND_HOE), new ItemStack(Items.DIAMOND_SWORD));
        return mineItems;
    }

    public void setupBlockScanners() {
        workPositions.clear();
        int minY = depthUpgrade ? level.getMinBuildHeight() : 0;
        topScanner = new BoxBlockScanner(bounds.allPositions(true));
        List<BlockPos> mainBlocks = new LinkedList<>();
        for (int x = bounds.xMin() + 1; x <= bounds.xMax() - 1; x++) {
            for (int z = bounds.zMin() + 1; z <= bounds.zMax() - 1; z++) {
                for (int y = bounds.yMin() - 1; y > minY; y--) {
                    mainBlocks.add(new BlockPos(x, y, z));
                }
            }
        }
        bottomScanner = new BoxBlockScanner(new ArrayList<>(mainBlocks));
    }

    public void findBoundsAfterPlacement() {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos pos = getBlockPos();
        int yMin = pos.getY();
        int yMax = yMin + 4;

        BlockPos p1;
        BlockPos p2;
        BlockPos p3;
        BlockPos p4;

        // default bounds
        int w = 6;
        int d = 8;
        p1 = pos.relative(facing.getOpposite()).relative(facing.getClockWise(), w);
        p2 = pos.relative(facing.getOpposite()).relative(facing.getCounterClockWise(), w);
        p3 = p1.relative(facing.getOpposite(), d);
        p4 = p2.relative(facing.getOpposite(), d);
        int xMin = Math.min(Math.min(p1.getX(), p2.getX()), Math.min(p3.getX(), p4.getX()));
        int xMax = Math.max(Math.max(p1.getX(), p2.getX()), Math.max(p3.getX(), p4.getX()));
        int zMin = Math.min(Math.min(p1.getZ(), p2.getZ()), Math.min(p3.getZ(), p4.getZ()));
        int zMax = Math.max(Math.max(p1.getZ(), p2.getZ()), Math.max(p3.getZ(), p4.getZ()));

        // landmark scanning
        BlockPos l1 = null;
        BlockPos l2 = null;
        BlockPos l3 = null;
        for (int i = 1; i < 32; i++) {
            if (l1 == null) {
                BlockPos c1 = pos.relative(facing.getOpposite()).relative(facing.getCounterClockWise(), i);
                if (level.getBlockState(c1).is(LANDMARK.get())) l1 = c1;
            }
            if (l2 == null) {
                BlockPos c2 = pos.relative(facing.getOpposite()).relative(facing.getClockWise(), i);
                if (level.getBlockState(c2).is(LANDMARK.get())) l2 = c2;
            }
        }
        if (l1 != null && l2 != null) {
            for (int i = 1; i < 32; i++) {
                BlockPos c3 = l1.relative(facing.getOpposite(), i);
                BlockPos c4 = l2.relative(facing.getOpposite(), i);
                if (level.getBlockState(c3).is(LANDMARK.get())) {
                    l3 = c3;
                    break;
                }
                if (level.getBlockState(c4).is(LANDMARK.get())) {
                    l3 = c4;
                    break;
                }
            }
            if (l3 != null) {
                xMin = Math.min(Math.min(l1.getX(), l2.getX()), l3.getX());
                xMax = Math.max(Math.max(l1.getX(), l2.getX()), l3.getX());
                zMin = Math.min(Math.min(l1.getZ(), l2.getZ()), l3.getZ());
                zMax = Math.max(Math.max(l1.getZ(), l2.getZ()), l3.getZ());
                level.destroyBlock(l1, false);
                level.destroyBlock(l2, false);
                level.destroyBlock(l3, false);
                Block.popResource(level, getBlockPos().above(), new ItemStack(ITEM_LANDMARK.get(), 3));
            }
        }

        bounds.set(xMax, yMax, zMax, xMin, yMin, zMin);
        setChanged();
    }

    public boolean completeStructureTick() {
        if (cachedIsStructureComplete) return true;
        if (energy < ENERGY_STRUCTURE_CLEAR_BLOCK) return false;
        while (!workPositions.isEmpty() && workPositions.getFirst().getY() >= bounds.yMin()) {
            BlockPos p = workPositions.pollFirst();
            if (getMineState(p) == MineState.IGNORE) continue;
            // when clearing blocks, clean all no matter if we have tool or not
            level.destroyBlock(p, false);
            energy -= ENERGY_STRUCTURE_CLEAR_BLOCK;
            return false;
        }
        if (energy < ENERGY_STRUCTURE_PLACE) return false;
        for (BlockPos p : getStructurePositions()) {
            ChunkPos cp = new ChunkPos(p);
            level.getChunk(cp.x, cp.z, ChunkStatus.FULL, true);
            BlockState state = level.getBlockState(p);
            if (!state.is(Registry.STRUCTURE.get())) {
                state = Block.updateFromNeighbourShapes(Registry.STRUCTURE.get().defaultBlockState(), level, p);
                if (bounds.cornerPositions().contains(p) && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP, SupportType.FULL))
                    state = state.setValue(StructurePipe.connections.get(Direction.DOWN), true);
                level.setBlock(p, state, 3);
                energy -= ENERGY_STRUCTURE_PLACE;
                return false;
            }
        }
        cachedIsStructureComplete = true;
        sendUpdateTag(null);
        setChanged();
        return true;
    }

    public void tickBlockScanners() {
        for (int i = 0; i < 10; i++) {
            for (BoxBlockScanner scanner : List.of(topScanner, bottomScanner)) {
                BlockPos p = scanner.next();
                if (getMineState(p) != MineState.IGNORE) {
                    if (p.getY() >= bounds.yMin()) {
                        markStructureIncomplete();
                    }
                    workPositions.add(p);
                }
            }
        }
    }

    public void tickUnloading() {
        while (!minedStacks.isEmpty() && level.getGameTime() % 3 == 0) {
            ItemStack stack = minedStacks.getFirst();
            for (int i = 0; i < inventory.getSlots(); i++) {
                ItemStack remaining = inventory.insertItem(i, stack.copyWithCount(1), false);
                if (remaining.isEmpty()) {
                    stack.shrink(1);
                    if (stack.isEmpty()) minedStacks.removeFirst();
                    setChanged();
                    return;
                }
            }
            return;
        }
        if (minedStacks.isEmpty()) isUnloading = false;
    }

    public void tickMining() {
        if (workPositions.isEmpty()) return;

        BlockPos targetBlock = workPositions.getFirst();

        if (getMineState(targetBlock) == MineState.IGNORE) {
            workPositions.removeFirst();
            return;
        }

        if (getMineState(targetBlock) == MineState.BLOCKING) {
            return;
        }

        if (!targetBlock.equals(currentlyBreakingBlock)) {
            currentlyBreakingBlock = targetBlock;
            breakPercent = 0;
        }

        BlockState targetState = level.getBlockState(targetBlock);
        int oldBreakProgress = breakPercent / 10; // minecraft uses 0 - 10 for break progress where 10 is broken
        double energyRequired = ENERGY_BREAK_ADVANCE_PERCENT * targetState.getDestroySpeed(level, targetBlock);
        while (energy > energyRequired) {
            energy -= energyRequired;
            breakPercent++;
        }
        int breakProgress = breakPercent / 10;
        if (breakProgress != oldBreakProgress) {
            if (breakProgress >= 10) {
                breakPercent = 0;
                List<ItemStack> drops = Utils.getDropsForPosition((ServerLevel) level, currentlyBreakingBlock, getTools());
                level.destroyBlock(currentlyBreakingBlock, false);
                workPositions.removeFirst();
                minedStacks.addAll(drops);
                int maxItemCapacity = capacityUpgrade ? 128 : 32;
                if (minedStacks.size() > maxItemCapacity) isUnloading = true;
                setChanged();
            } else
                level.destroyBlockProgress(getBlockPos().hashCode() + 62735, targetBlock, breakProgress);
        }
    }

    public void tick() {
        myMechanicalBlock.mechanicalTick();

        if (!level.isClientSide) {
            guiHandler.serverTick();

            if (level.hasNeighborSignal(getBlockPos()) && isStructureComplete()) isUnloading = true;
            if (workPositions.isEmpty()) isUnloading = true;
            if (!isStructureComplete()) isUnloading = false;

            boolean shouldAcceptEnergy = false;
            if (isUnloading) shouldAcceptEnergy = !isAtTargetPos();
            else shouldAcceptEnergy = !isStructureComplete() || !isAtTargetPos() || !workPositions.isEmpty();

            boolean shouldScanBlocks = Math.abs(myMechanicalBlock.internalVelocity) > 0.00001;
            if (shouldScanBlocks) {
                tickBlockScanners();
            }

            if (shouldAcceptEnergy) {
                double energyIn = Math.abs(myMechanicalBlock.internalVelocity) * ENERGY_FACTOR;
                if (!isAtTargetPos()) energyIn = Math.min(energyIn, MAX_ENERGY_IN_MOVE);
                else energyIn = Math.min(energyIn, MAX_ENERGY_IN);

                energy += energyIn;
                currentResistance = energyIn * RESISTANCE_FACTOR;
            } else {
                currentResistance = 0;
                energy = 0;
            }

            boolean structureComplete = completeStructureTick();

            if (structureComplete) {

                if (isUnloading) targetPos = dockingPos;
                else if (!workPositions.isEmpty() && getMineState(workPositions.getFirst()) != MineState.IGNORE) {
                    // i want it to slide over & through the block while mining and not move to center and stop
                    float relativeBreakProgress = (float) breakPercent / 100;
                    Direction movementDir = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getCounterClockWise();
                    targetPos = Vec3.atLowerCornerOf(workPositions.getFirst())
                            .add(relativeBreakProgress * movementDir.getStepX() % 1 - 0.5 * movementDir.getStepX(),
                                    0.5,
                                    relativeBreakProgress * movementDir.getStepZ() % 1 - 0.5 * movementDir.getStepZ()
                            );
                    // avoid move outside the frame
                    targetPos = new Vec3(
                            Math.clamp(targetPos.x, bounds.xMin() + 1, bounds.xMax() - 1),
                            targetPos.y,
                            Math.clamp(targetPos.z, bounds.zMin() + 1, bounds.zMax() - 1)
                    );
                }

                boolean isAtTarget = isAtTargetPos();
                if (!isAtTarget && energy > ENERGY_MOVE_BLOCK / 100) {
                    Vec3 toTarget = targetPos.subtract(currentPos);
                    double canMoveDist = Math.min(energy, MAX_ENERGY_IN_MOVE) / ENERGY_MOVE_BLOCK;
                    if (toTarget.length() > canMoveDist) toTarget = toTarget.normalize().scale(canMoveDist);
                    currentPos = currentPos.add(toTarget);
                    energy -= toTarget.length() * ENERGY_MOVE_BLOCK;
                    sendPositionUpdate();
                }
                if (isAtTarget) {
                    if (isUnloading) {
                        tickUnloading();
                    } else {
                        tickMining();
                    }
                }
            }
        } else {
            Vec3 diff = currentPosServer.subtract(currentPos);
            lastPos = currentPos;
            currentPos = currentPos.add(diff.scale(0.2));
        }
    }

    public void sendPositionUpdate() {
        if (level instanceof ServerLevel serverLevel) {
            CompoundTag info = new CompoundTag();
            info.put("currentPosServer", Utils.serializeVec3(currentPos));
            PacketDistributor.sendToPlayersTrackingChunk(serverLevel, new ChunkPos(getBlockPos()), PacketBlockEntity.getBlockEntityPacket(this, info));
        }
    }

    public void readPositionUpdate(CompoundTag tag) {
        if (tag.contains("currentPosServer")) {
            currentPosServer = Utils.deSerializeVec3(tag.getCompound("currentPosServer"));
        }
    }

    public void sendUpdateTag(ServerPlayer player) {
        if (player == null) {
            if (level instanceof ServerLevel serverLevel)
                PacketDistributor.sendToPlayersTrackingChunk(serverLevel, new ChunkPos(getBlockPos()), PacketBlockEntity.getBlockEntityPacket(this, getUpdateTag()));
        } else PacketDistributor.sendToPlayer(player, PacketBlockEntity.getBlockEntityPacket(this, getUpdateTag()));
    }

    private CompoundTag getUpdateTag() {
        CompoundTag t = new CompoundTag();
        t.putBoolean("isStructureComplete", isStructureComplete());
        t.put("bounds", bounds.save());
        t.put("targetPos", Utils.serializeVec3(targetPos));
        t.put("currentPos", Utils.serializeVec3(currentPos));
        t.putBoolean("depthUpgrade", depthUpgrade);
        t.putBoolean("capacityUpgrade", capacityUpgrade);
        return t;
    }

    private void readUpdateTag(CompoundTag t) {
        if (t.contains("isStructureComplete")) cachedIsStructureComplete = t.getBoolean("isStructureComplete");
        if (t.contains("bounds")) bounds.load(t.getCompound("bounds"));
        if (t.contains("targetPos")) targetPos = Utils.deSerializeVec3(t.getCompound("targetPos"));
        if (t.contains("currentPos")) {
            currentPos = Utils.deSerializeVec3(t.getCompound("currentPos"));
            currentPosServer = currentPos;
        }
        if (t.contains("depthUpgrade")) depthUpgrade = t.getBoolean("depthUpgrade");
        if (t.contains("capacityUpgrade")) capacityUpgrade = t.getBoolean("capacityUpgrade");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        myMechanicalBlock.mechanicalSaveAdditional(tag, registries);
        tag.put("updateTag", getUpdateTag()); // bounds / completion state / drill positioning
        ListTag minedStacksTag = new ListTag();
        for (ItemStack i : minedStacks) {
            minedStacksTag.add(i.save(registries));
        }
        tag.put("minedStacks", minedStacksTag);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.put("upgrades", upgrades.serializeNBT(registries));
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        myMechanicalBlock.mechanicalLoadAdditional(tag, registries);
        readUpdateTag(tag.getCompound("updateTag"));
        ListTag minedStacksTag = tag.getList("minedStacks", Tag.TAG_COMPOUND);
        minedStacks.clear();
        for (int i = 0; i < minedStacksTag.size(); i++) {
            minedStacks.add(ItemStack.parse(registries, minedStacksTag.get(i)).get());
        }
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        upgrades.deserializeNBT(registries, tag.getCompound("upgrades"));
    }

    @Override
    public AbstractMechanicalBlock getMechanicalBlock(Direction direction) {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (direction == facing.getClockWise() || direction == facing.getCounterClockWise()) return myMechanicalBlock;
        return null;
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }

    @Override
    public void readServer(CompoundTag compoundTag, ServerPlayer serverPlayer) {
        myMechanicalBlock.mechanicalReadServer(compoundTag, serverPlayer);
        if (compoundTag.contains("request_update_tag")) {
            sendUpdateTag(serverPlayer);
        }
        guiHandler.readServer(compoundTag);
    }

    @Override
    public void readClient(CompoundTag compoundTag) {
        myMechanicalBlock.mechanicalReadClient(compoundTag);
        readUpdateTag(compoundTag);
        readPositionUpdate(compoundTag);
        guiHandler.readClient(compoundTag);
    }

    public void popInventory() {
        for (int i = 0; i < upgrades.getSlots(); i++) {
            Block.popResource(level, getBlockPos().above(), upgrades.getStackInSlot(i).copy());
            upgrades.setStackInSlot(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < inventory.getSlots(); i++) {
            Block.popResource(level, getBlockPos().above(), inventory.getStackInSlot(i).copy());
            inventory.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    public MineState getMineState(BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.is(STRUCTURE.get()) && getStructurePositions().contains(p)) return MineState.IGNORE;
        if (s.canBeReplaced()) return MineState.IGNORE;
        List<ItemStack> mineItems = getTools();
        if (s.getDestroySpeed(level, p) < 0) return MineState.BLOCKING;
        if (!s.requiresCorrectToolForDrops()) return MineState.CAN_MINE;
        for (ItemStack i : mineItems) {
            if (i.isCorrectToolForDrops(s)) return MineState.CAN_MINE;
        }
        return MineState.BLOCKING;
    }

    public enum MineState {
        IGNORE, CAN_MINE, BLOCKING
    }


}
