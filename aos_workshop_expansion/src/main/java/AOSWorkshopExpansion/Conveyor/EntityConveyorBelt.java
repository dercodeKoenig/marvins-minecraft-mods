package AOSWorkshopExpansion.Conveyor;

import AOSWorkshopExpansion.Config;
import ARLib.network.INetworkTagReceiver;
import ARLib.network.PacketBlockEntity;
import AgeOfSteam.Core.AbstractMechanicalBlock;
import AgeOfSteam.Core.IMechanicalBlockProvider;
import AgeOfSteam.Static;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.*;

import static AOSWorkshopExpansion.Registry.ENTITY_CONVEYOR_BELT;

public class EntityConveyorBelt extends BlockEntity implements IMechanicalBlockProvider, INetworkTagReceiver, IItemHandler {

    public static double MIN_ITEM_DISTANCE = 0.35;
    public final LinkedHashMap<Long, BeltItem> items = new LinkedHashMap<>();
    public AbstractMechanicalBlock myMechanicalBlock = new AbstractMechanicalBlock(0, this) {
        @Override
        public double getMaxStress() {
            return Config.INSTANCE.Conveyor_Max_Stress;
        }

        @Override
        public double getInertia(Direction face) {
            return Config.INSTANCE.Conveyor_Inertia;
        }

        @Override
        public double getTorqueResistance(Direction face) {
            return Config.INSTANCE.Conveyor_Resistance;
        }

        @Override
        public double getTorqueProduced(Direction face) {
            return 0;
        }

        @Override
        public double getRotationMultiplierToInside(@org.jetbrains.annotations.Nullable Direction receivingFace) {
            return 1;
        }

        @Override
        ///  Updates to offset rotation for diagonal belts to avoid stretching
        ///  Diagonal belts have a length of about sqrt(2) ~ 1.41
        ///  The propagation can happen bidirectional, but because of uv rendering the position of offset injection is important
        public void propagateResetRotation(double rotation, Direction receivingFace, HashSet<AbstractMechanicalBlock> workedPositions) {
            if (!workedPositions.contains(this)) {
                workedPositions.add(this);

                // for these sides, we need to offset the rotation ourselves
                if (receivingFace == Direction.SOUTH || receivingFace == Direction.WEST)
                    if (getBlockState().getValue(ConveyorBelt.DIAGONAL))
                        rotation -= 0.41 * 360f;

                this.currentRotation = rotation;

                Map<Direction, AbstractMechanicalBlock> connections = this.me.getConnectedParts(this.me, this);
                for (Direction i : connections.keySet()) {
                    double rotationToOutside = this.currentRotation;

                    // for these sides, we will offset the rotation for the next belt
                    if (i == Direction.SOUTH || i == Direction.WEST)
                        if (getBlockState().getValue(ConveyorBelt.DIAGONAL))
                            rotationToOutside += 0.41 * 360f;

                    connections.get(i).propagateResetRotation(rotationToOutside, i.getOpposite(), workedPositions);
                }
            }
        }
    };

    public EntityConveyorBelt(BlockPos pos, BlockState blockState) {
        super(ENTITY_CONVEYOR_BELT.get(), pos, blockState);
    }

    public static <T extends BlockEntity> void tick(Level level, BlockPos blockPos, BlockState blockState, T t) {
        ((EntityConveyorBelt) t).tick();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        myMechanicalBlock.mechanicalOnload();
        if (level.isClientSide) {
            CompoundTag ping = new CompoundTag();
            ping.putInt("client_onLoad", 0);
            PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(this, ping));
        }
    }

    public void popItem(ItemStack stack, Direction target) {
        if (stack.isEmpty()) return;
        Vec3 pos = getBlockPos().getCenter().relative(target, 0.7);
        if (target == getBlockState().getValue(ConveyorBelt.FACING) && getBlockState().getValue(ConveyorBelt.DIAGONAL))
            pos = pos.add(0, 1, 0); // offset above
        ItemEntity ie = new ItemEntity(level, pos.x, pos.y, pos.z, stack.copy());
        float speed = 0.05f;
        ie.setDeltaMovement(target.getStepX() * speed, speed * 2, target.getStepZ() * speed);
        level.addFreshEntity(ie);
    }

    public void tick() {
        myMechanicalBlock.mechanicalTick();

        // collect all item entities at my block
        // only collect when there is space, so existing itemstacks need to be not near center where items are added
        if (!level.isClientSide) {
            if (items.values().stream().noneMatch(((x) -> Math.abs(x.progress - 0.5) < MIN_ITEM_DISTANCE))) {
                AABB scanningArea = new AABB(getBlockPos());
                List<ItemEntity> itemEntities = level.getEntitiesOfClass(ItemEntity.class, scanningArea);
                for (ItemEntity item : itemEntities) {
                    if (item.isRemoved())
                        continue;
                    ItemStack stack = item.getItem();
                    if (stack.isEmpty())
                        continue;
                    Long id = new Random().nextLong();
                    addItem(id, stack.copyWithCount(1), 0.5f, true, level.registryAccess());
                    stack.shrink(1);
                    break;
                }
            }
        }


        float progress = (float) (Static.rad_to_degree(myMechanicalBlock.internalVelocity) / Static.TPS / 360);

        if (progress != 0) {

            Direction facing = getBlockState().getValue(ConveyorBelt.FACING);
            Direction.Axis axis = facing.getAxis();
            boolean isDiagonal = getBlockState().getValue(ConveyorBelt.DIAGONAL);

            if (isDiagonal)
                progress /= 1.41f; // diagonal goes slower because it has a longer length (sqrt(2))

            Direction target = null;
            if (progress > 0) {
                target = axis == Direction.Axis.X ? Direction.EAST : Direction.NORTH;
            }
            if (progress < 0) {
                target = axis == Direction.Axis.X ? Direction.WEST : Direction.SOUTH;
            }

            // pull from neighbor inventories
            if (!level.isClientSide) {
                IItemHandler neighbor = level.getCapability(
                        Capabilities.ItemHandler.BLOCK,
                        getBlockPos().relative(target.getOpposite()),
                        target
                );
                if (neighbor != null && !(neighbor instanceof EntityConveyorBelt)) {
                    // see if we can extract something
                    boolean canExtract = false;
                    float initialProgress = 0;
                    if (progress > 0) {
                        if (items.isEmpty() || items.values().stream().noneMatch((x) -> x.progress < MIN_ITEM_DISTANCE)) {
                            canExtract = true;
                            initialProgress = 0;
                        }
                    } else {
                        if (items.isEmpty() || items.values().stream().noneMatch((x) -> x.progress > 1 - MIN_ITEM_DISTANCE)) {
                            canExtract = true;
                            initialProgress = 1;
                        }
                    }
                    if (canExtract) {
                        for (int i = 0; i < neighbor.getSlots(); i++) {
                            ItemStack extracted = neighbor.extractItem(i, 1, false);
                            if (!extracted.isEmpty()) {
                                Long id = new Random().nextLong();
                                addItem(id, extracted.copy(), initialProgress, true, level.registryAccess());
                                break;
                            }
                        }
                    }
                }
            }

            // move items
            for (Long id : new ArrayList<>(items.keySet())) {
                ItemStack stack = items.get(id).stack;
                items.get(id).progress += progress;

                // TODO: every beltitem gets a ticktime that stores if it already ticked this tick cycle so it doesnt tick double on handover
                float newProgress = items.get(id).progress;
                boolean doOutput = false;
                if (newProgress < 0) {
                    newProgress += 1;
                    doOutput = true;
                }
                if (newProgress > 1) {
                    newProgress -= 1;
                    doOutput = true;
                }

                if (doOutput) {
                    // output to next conveyor or other inventory or pop item
                    // there are 2 conveyors to check:
                    // if diagonal: neighbor & above neighbor
                    // else: neighbor & below neighbor
                    BlockPos targetPos = getBlockPos().relative(target);
                    BlockPos neighborBeltPos = target == facing && isDiagonal ? targetPos.above() : targetPos;

                    EntityConveyorBelt targetBelt = getConnectedConveyor(neighborBeltPos);
                    if (targetBelt == null)
                        targetBelt = getConnectedConveyor(neighborBeltPos.below());

                    if (targetBelt != null) {
                        targetBelt.addItem(id, stack, newProgress, false, level.registryAccess());
                        removeItem(id, false);
                    } else {
                        if (!level.isClientSide) {
                            // check if the neighbor has a itemhandler to insert items into an inventory
                            IItemHandler neighborItemHandler = level.getCapability(
                                    Capabilities.ItemHandler.BLOCK,
                                    targetPos,
                                    target.getOpposite()
                            );

                            if (neighborItemHandler instanceof EntityConveyorBelt neighborBelt) {
                                // special case: neighbor is a conveyor, but it is wrong oriented
                                neighborBelt.addItem(id, stack, 0.5f, true, level.registryAccess());
                            } else if (neighborItemHandler != null) {
                                // insert in itemhandler or pop the remaining stack
                                ItemStack remaining = stack;
                                for (int i = 0; i < neighborItemHandler.getSlots(); i++) {
                                    if (remaining.isEmpty())
                                        break;
                                    remaining = neighborItemHandler.insertItem(i, remaining.copy(), false);
                                }

                                if (!remaining.isEmpty()) {
                                    popItem(remaining, target);
                                }
                            } else {
                                // no item handler next to it, just pop the full stack
                                popItem(stack, target);
                            }

                            // whatever branch triggered before, the item will now be removed
                            removeItem(id, true);

                        } else {
                            if (items.get(id).progress > 2 || items.get(id).progress < -1)
                                // emergency exit just in case...
                                removeItem(id, false);
                        }
                    }
                }
            }
            setChanged();
        }
    }

    public void addItemFromTag(CompoundTag addItemTag, HolderLookup.Provider registryAccess) {
        Long id = addItemTag.getLong("id");
        ItemStack stack = ItemStack.parse(registryAccess, addItemTag.get("stack")).get();
        float progress = addItemTag.getFloat("progress");
        addItem(id, stack, progress, false, registryAccess);
    }

    public void restoreItemsFromTag(CompoundTag tag, HolderLookup.Provider registryAccess) {
        if (tag.contains("id_item_progress_entries")) {
            items.clear();
            ListTag entries = tag.getList("id_item_progress_entries", Tag.TAG_COMPOUND);
            for (int i = 0; i < entries.size(); i++) {
                addItemFromTag(entries.getCompound(i), registryAccess);
            }
        }
    }

    public CompoundTag saveEntry(Long id, ItemStack stack, float progress, HolderLookup.Provider registryAccess) {
        CompoundTag addTag = new CompoundTag();
        addTag.putLong("id", id);
        addTag.put("stack", stack.save(registryAccess));
        addTag.putFloat("progress", progress);
        return addTag;
    }

    public void saveItemsToTag(CompoundTag tag, HolderLookup.Provider registryAccess) {
        ListTag items_tag = new ListTag();
        for (Long id : items.keySet()) {
            ItemStack item = items.get(id).stack;
            float progress = items.get(id).progress;
            CompoundTag entry = saveEntry(id, item, progress, registryAccess);
            items_tag.add(entry);
        }
        tag.put("id_item_progress_entries", items_tag);
    }

    public void addItem(Long id, ItemStack stack, float progress, boolean syncToClient, HolderLookup.Provider registryAccess) {
        if (stack.isEmpty())
            return;
        while (items.containsKey(id) && !level.isClientSide)
            id++;
        items.put(id, new BeltItem(stack, progress));
        if (syncToClient && !level.isClientSide) {
            CompoundTag info = new CompoundTag();
            info.put("addItem", saveEntry(id, stack, progress, registryAccess));
            PacketDistributor.sendToPlayersTrackingChunk((ServerLevel) level, new ChunkPos(getBlockPos()), PacketBlockEntity.getBlockEntityPacket(this, info));
        }
        setChanged();
    }

    public void removeItem(Long id, boolean syncToClient) {
        items.remove(id);
        if (syncToClient && !level.isClientSide) {
            CompoundTag info = new CompoundTag();
            info.putLong("removeItem", id);
            PacketDistributor.sendToPlayersTrackingChunk((ServerLevel) level, new ChunkPos(getBlockPos()), PacketBlockEntity.getBlockEntityPacket(this, info));
        }
        setChanged();
    }

    public boolean removeNearby(long id, int depth, @Nullable EntityConveyorBelt from) {
        if (items.containsKey(id)) {
            removeItem(id, false);
            return true;
        }
        if (depth == 0) return false;

        for (AbstractMechanicalBlock part : getConnectedParts(this, myMechanicalBlock).values()) {
            if (part.me.getBlockEntity() instanceof EntityConveyorBelt belt && belt != from && belt.removeNearby(id, depth - 1, this))
                return true;
        }
        return false;
    }

    @Override
    public void readServer(CompoundTag compoundTag, ServerPlayer serverPlayer) {
        myMechanicalBlock.mechanicalReadServer(compoundTag, serverPlayer);
        if (compoundTag.contains("client_onLoad")) {
            CompoundTag info = new CompoundTag();
            saveItemsToTag(info, level.registryAccess());
            PacketDistributor.sendToPlayer(serverPlayer, PacketBlockEntity.getBlockEntityPacket(this, info));
        }
    }

    @Override
    public void readClient(CompoundTag compoundTag) {
        myMechanicalBlock.mechanicalReadClient(compoundTag);
        if (compoundTag.contains("removeItem")) {
            Long id = compoundTag.getLong("removeItem");
            removeNearby(id, 5, null);
        }
        if (compoundTag.contains("addItem")) {
            CompoundTag addItemTag = compoundTag.getCompound("addItem");
            addItemFromTag(addItemTag, level.registryAccess());
        }
        restoreItemsFromTag(compoundTag, level.registryAccess());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        myMechanicalBlock.mechanicalLoadAdditional(tag, registries);
        restoreItemsFromTag(tag, registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        myMechanicalBlock.mechanicalSaveAdditional(tag, registries);
        saveItemsToTag(tag, registries);
    }

    @Override
    public AbstractMechanicalBlock getMechanicalBlock(Direction direction) {
        BlockState myState = getBlockState();
        if (myState.getBlock() instanceof ConveyorBelt) {
            if (direction == Direction.DOWN) {
                // below check for engine block
                BlockState below = level.getBlockState(getBlockPos().below());
                if (below.getBlock() instanceof ConveyorEngine) {
                    if (below.getValue(ConveyorEngine.AXIS) != getBlockState().getValue(ConveyorBelt.FACING).getAxis())
                        return myMechanicalBlock;
                }
            }
        }
        // connections to other conveyor belts we will handle ourselves in getConnectedParts
        // we do not expose the mechanical block to anyone else
        return null;
    }

    public EntityConveyorBelt getConnectedConveyor(BlockPos otherPos) {

        Direction myFacing = getBlockState().getValue(ConveyorBelt.FACING);
        BlockPos myPos = getBlockPos();
        boolean isDiagonal = getBlockState().getValue(ConveyorBelt.DIAGONAL);

        BlockState otherState = level.getBlockState(otherPos);
        if (!(otherState.getBlock() instanceof ConveyorBelt))
            return null;
        Direction otherFacing = otherState.getValue(ConveyorBelt.FACING);
        boolean otherIsDiagonal = otherState.getValue(ConveyorBelt.DIAGONAL);
        BlockEntity other = level.getBlockEntity(otherPos);
        if (!(other instanceof EntityConveyorBelt otherConveyor))
            return null;

        if (otherFacing.getAxis() != myFacing.getAxis())
            // not same axis
            return null;

        BlockPos behind = myPos.relative(myFacing.getOpposite());
        if (otherPos.equals(behind)) {
            // behind can be flat (__> or _/>)
            if (!otherIsDiagonal)
                return otherConveyor;
            // if behind is not flat, it has to be facing away (\_> or \/>)
            if ((otherIsDiagonal && otherFacing.getOpposite() == myFacing))
                return otherConveyor;
        }

        BlockPos behind_below = behind.below();
        if (otherPos.equals(behind_below)) {
            // it has to be diagonal and facing toward us (/‾>)
            if ((otherIsDiagonal && otherFacing == myFacing))
                return otherConveyor;
        }

        BlockPos infront = myPos.relative(myFacing);
        if (otherPos.equals(infront)) {
            // both can be flat (_>_)
            if (!isDiagonal && !otherIsDiagonal)
                return otherConveyor;
            // we can be flat and the other is diagonal away from us (_>/)
            if (!isDiagonal && otherIsDiagonal && otherFacing == myFacing)
                return otherConveyor;
            // we can be diagonal, but then the other has to be diagonal and facing toward us (/>\)
            if (isDiagonal && otherIsDiagonal && otherFacing == myFacing.getOpposite())
                return otherConveyor;
        }

        BlockPos infront_below = infront.below();
        if (otherPos.equals(infront_below)) {
            // only 1 option - we are flat and other is diagonal toward us (‾>\)
            if (!isDiagonal && otherIsDiagonal && otherFacing == myFacing.getOpposite())
                return otherConveyor;
        }

        BlockPos infront_above = infront.above();
        if (otherPos.equals(infront_above)) {
            //  we are diagonal and the other is flat (/>‾)
            if (isDiagonal && !otherIsDiagonal)
                return otherConveyor;
            //  we are diagonal and the other is also diagonal but facing away (/>/)
            if (isDiagonal && otherIsDiagonal && otherFacing == myFacing)
                return otherConveyor;

        }

        return null;
    }

    // the default method only checks all directions, but we need to check diagonal too
    public Map<Direction, AbstractMechanicalBlock> getConnectedParts(IMechanicalBlockProvider mechanicalBlockProvider, @Nullable AbstractMechanicalBlock MechanicalBlock) {
        Map<Direction, AbstractMechanicalBlock> connectedBlocks = new HashMap();

        // below check for engine block
        BlockEntity below = level.getBlockEntity(getBlockPos().below());
        if (below instanceof EntityConveyorEngine conveyorEngine) {
            if (below.getBlockState().getValue(ConveyorEngine.AXIS) != getBlockState().getValue(ConveyorBelt.FACING).getAxis())
                connectedBlocks.put(Direction.DOWN, ((EntityConveyorEngine) below).myMechanicalBlock);
        }

        // check for conveyor
        // we consider 3 blocks behind and 3 blocks infront
        // we first check flat connections and then diagonal if flat has no connections
        BlockPos myPos = getBlockPos();
        Direction myFacing = getBlockState().getValue(ConveyorBelt.FACING);
        Direction myFacingOpposite = myFacing.getOpposite();

        if (getConnectedConveyor(myPos.relative(myFacing)) instanceof EntityConveyorBelt otherBelt)
            connectedBlocks.put(myFacing, otherBelt.myMechanicalBlock);
        else if (getConnectedConveyor(myPos.relative(myFacing).above()) instanceof EntityConveyorBelt otherBelt)
            connectedBlocks.put(myFacing, otherBelt.myMechanicalBlock);
        else if (getConnectedConveyor(myPos.relative(myFacing).below()) instanceof EntityConveyorBelt otherBelt)
            connectedBlocks.put(myFacing, otherBelt.myMechanicalBlock);

        if (getConnectedConveyor(myPos.relative(myFacingOpposite)) instanceof EntityConveyorBelt otherBelt)
            connectedBlocks.put(myFacingOpposite, otherBelt.myMechanicalBlock);
        else if (getConnectedConveyor(myPos.relative(myFacingOpposite).above()) instanceof EntityConveyorBelt otherBelt)
            connectedBlocks.put(myFacingOpposite, otherBelt.myMechanicalBlock);
        else if (getConnectedConveyor(myPos.relative(myFacingOpposite).below()) instanceof EntityConveyorBelt otherBelt)
            connectedBlocks.put(myFacingOpposite, otherBelt.myMechanicalBlock);


        return connectedBlocks;
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }

    @Override
    public int getSlots() {
        return items.size() + 1; // 1 empty slot so insertion works
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        if (i < items.size())
            return new ArrayList<>(items.values()).get(i).stack;
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int ignored, ItemStack itemStack, boolean simulate) {
        if (items.values().stream().noneMatch(((x) -> Math.abs(x.progress - 0.5) < MIN_ITEM_DISTANCE))) {
            if (!simulate) {
                Long id = new Random().nextLong();
                addItem(id, itemStack.copyWithCount(1), 0.5f, true, level.registryAccess());
            }
            return itemStack.copyWithCount(itemStack.getCount() - 1);
        }
        return itemStack;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot < items.size()) {
            Long id = new ArrayList<>(items.keySet()).get(slot);
            ItemStack stackInSlot = items.get(id).stack;
            float progress = items.get(id).progress;
            if (Math.abs(progress - 0.5) > 0.4) return ItemStack.EMPTY;
            ItemStack toExtract = stackInSlot.copyWithCount(Math.min(amount, stackInSlot.getCount()));
            if (!simulate) {
                removeItem(id, true);
                ItemStack itemNew = stackInSlot.copyWithCount(stackInSlot.getCount() - toExtract.getCount());
                addItem(id, itemNew, progress, true, level.registryAccess());
            }
            return toExtract;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int i) {
        return 1;
    }

    @Override
    public boolean isItemValid(int i, ItemStack itemStack) {
        return true;
    }

    public static final class BeltItem {
        public final ItemStack stack;
        public float progress;

        public BeltItem(ItemStack stack, float progress) {
            this.stack = stack;
            this.progress = progress;
        }
    }
}
