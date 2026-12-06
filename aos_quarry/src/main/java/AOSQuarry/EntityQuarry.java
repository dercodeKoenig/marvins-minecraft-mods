package AOSQuarry;

import ARLib.network.INetworkTagReceiver;
import ARLib.network.PacketBlockEntity;
import AgeOfSteam.Core.AbstractMechanicalBlock;
import AgeOfSteam.Core.IMechanicalBlockProvider;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.Set;
import java.util.TreeSet;

import static AOSQuarry.Registry.ENTITY_QUARRY;

public class EntityQuarry extends BlockEntity implements IMechanicalBlockProvider, INetworkTagReceiver {

    static int MAX_ENERGY = 21; // max energy buffer
    static double RESISTANCE_FACTOR = 50;  // resistance = energyIn * this
    static double ENERGY_FACTOR = 1; // energyIn = rotationSpeed * this
    static double MAX_ENERGY_IN = 5; // caps energy input
    static double ENERGY_STRUCTURE_PLACE = 20;
    static double ENERGY_MOVE_BLOCK = 20;

    public BoundingBox bounds = new BoundingBox();

    public Vec3 targetPos = Vec3.ZERO; // where to go
    public Vec3 currentPos = Vec3.ZERO; // where we are
    public Vec3 currentPosServer = Vec3.ZERO; // on client: where we are on server for interpolation
    public Vec3 dockingPos = Vec3.ZERO; // where to unload

    boolean cachedIsStructureComplete = false;
    TreeSet<BlockPos> cachedStructurePositions = null;

    double energy;
    double currentResistance;

    AbstractMechanicalBlock myMechanicalBlock = new AbstractMechanicalBlock(1, this) {
        @Override
        public double getMaxStress() {
            return 600;
        }

        @Override
        public double getInertia(Direction direction) {
            return 10;
        }

        @Override
        public double getTorqueResistance(Direction direction) {
            return currentResistance + 5;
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
    }

    @Override
    public void onLoad() {
        myMechanicalBlock.mechanicalOnload();
        if (!level.isClientSide) {
            if (!bounds.isCreated()) {
                findBoundsAfterPlacement();
            }
        } else {
            CompoundTag tag = new CompoundTag();
            tag.putInt("request_update_tag", 0);
            PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(this, tag));
        }

        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        dockingPos = Vec3.atLowerCornerOf(getBlockPos().relative(facing.getOpposite(), 2)).subtract(0,0.5,0);
        currentPos = dockingPos;
        targetPos = dockingPos;
    }

    public void findBoundsAfterPlacement() {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos pos = getBlockPos();
        int yMin = pos.getY();
        int yMax = yMin + 4;

        BlockPos p1 = BlockPos.ZERO;
        BlockPos p2 = BlockPos.ZERO;
        BlockPos p3 = BlockPos.ZERO;
        BlockPos p4 = BlockPos.ZERO;

        // TODO: landmark logic
        int w = 6;
        int d = 8;
        for (int i = 0; i < w; i++) {
            p1 = pos.relative(facing.getOpposite()).relative(facing.getClockWise(), i);
            p2 = pos.relative(facing.getOpposite()).relative(facing.getCounterClockWise(), i);
        }
        for (int i = 0; i < d; i++) {
            p3 = p1.relative(facing.getOpposite(), i);
            p4 = p2.relative(facing.getOpposite(), i);
        }
        int xMin = Math.min(Math.min(p1.getX(), p2.getX()), Math.min(p3.getX(), p4.getX()));
        int xMax = Math.max(Math.max(p1.getX(), p2.getX()), Math.max(p3.getX(), p4.getX()));
        int zMin = Math.min(Math.min(p1.getZ(), p2.getZ()), Math.min(p3.getZ(), p4.getZ()));
        int zMax = Math.max(Math.max(p1.getZ(), p2.getZ()), Math.max(p3.getZ(), p4.getZ()));

        bounds.set(xMax, yMax, zMax, xMin, yMin, zMin);

        markStructurePositionsInvalid();
    }

    public void markStructureIncomplete() {
        cachedIsStructureComplete = false;
        currentPos = dockingPos;
        sendUpdateTag(null);
    }

    public void markStructurePositionsInvalid() {
        cachedStructurePositions = null;
        markStructureIncomplete();
    }

    public boolean isStructureComplete() {
        return cachedIsStructureComplete;
    }

    public boolean isAtTargetPos(){
        return currentPos.distanceToSqr(targetPos) < 0.001 * 0.001;
    }

    public Set<BlockPos> getStructurePositions() {
        if (cachedStructurePositions == null) {
            BlockPos mainPos = getBlockPos();
            cachedStructurePositions = new TreeSet<>(Comparator
                    .comparingInt(Vec3i::getY)
                    .thenComparingDouble((p) -> p.distManhattan(mainPos))
                    .thenComparingInt(Vec3i::getZ)
                    .thenComparingInt(Vec3i::getX)
            );
            for (int x = bounds.xMin(); x <= bounds.xMax(); x++) {
                boolean edgeX = (x == bounds.xMin() || x == bounds.xMax());
                for (int y = bounds.yMin(); y <= bounds.yMax(); y++) {
                    boolean edgeY = (y == bounds.yMin() || y == bounds.yMax());
                    for (int z = bounds.zMin(); z <= bounds.zMax(); z++) {
                        boolean edgeZ = (z == bounds.zMin() || z == bounds.zMax());
                        int boundaryCount = (edgeX ? 1 : 0) + (edgeY ? 1 : 0) + (edgeZ ? 1 : 0);
                        if (boundaryCount >= 2) {
                            cachedStructurePositions.add(new BlockPos(x, y, z));
                        }
                    }
                }
            }
        }
        return cachedStructurePositions;
    }

    public boolean completeStructureTick() {
        if (cachedIsStructureComplete) return true;
        if (energy < ENERGY_STRUCTURE_PLACE) return false;
        for (BlockPos p : getStructurePositions()) {
            ChunkPos cp = new ChunkPos(p);
            level.getChunk(cp.x, cp.z, ChunkStatus.FULL, true);
            BlockState state = level.getBlockState(p);
            if (!state.is(Registry.STRUCTURE.get())) {
                state = Block.updateFromNeighbourShapes(Registry.STRUCTURE.get().defaultBlockState(), level, p);
                level.setBlock(p, state, 3);
                energy -= ENERGY_STRUCTURE_PLACE;
                return false;
            }
        }
        cachedIsStructureComplete = true;
        sendUpdateTag(null);
        return true;
    }

    public void tick() {
        myMechanicalBlock.mechanicalTick();

        if (!level.isClientSide) {
            double energySpace = Math.max(0, MAX_ENERGY - energy);
            double energyIn = Math.abs(myMechanicalBlock.internalVelocity) * ENERGY_FACTOR;
            energyIn = Math.min(energyIn, MAX_ENERGY_IN);
            energyIn = Math.min(energyIn, energySpace);
            energy += energyIn;
            currentResistance = energyIn * RESISTANCE_FACTOR;
            boolean structureComplete = completeStructureTick();


            targetPos = bounds.center().add(0,  -5, 0);
targetPos = dockingPos;


            if(structureComplete) {
                if (!isAtTargetPos() && energy > ENERGY_MOVE_BLOCK / 100) {
                    Vec3 toTarget = targetPos.subtract(currentPos);
                    double canMoveDist = energy / ENERGY_MOVE_BLOCK;
                    if (toTarget.length() > canMoveDist)
                        toTarget = toTarget.normalize().scale(canMoveDist);
                    currentPos = currentPos.add(toTarget);
                    energy-=toTarget.length() * ENERGY_MOVE_BLOCK;
                    sendUpdateTag(null);
                }
            }
        }
    }


    public void sendUpdateTag(ServerPlayer player) {
        if (player == null) {
            if (level instanceof ServerLevel serverLevel)
                PacketDistributor.sendToPlayersTrackingChunk(serverLevel, new ChunkPos(getBlockPos()), PacketBlockEntity.getBlockEntityPacket(this, getUpdateTagToSync()));
        } else
            PacketDistributor.sendToPlayer(player, PacketBlockEntity.getBlockEntityPacket(this, getUpdateTagToSync()));
    }

    private CompoundTag getUpdateTagToSync() {
        CompoundTag t = new CompoundTag();
        t.putBoolean("isStructureComplete", isStructureComplete());
        t.put("bounds", bounds.save());
        t.put("targetPos", Utils.serializeVec3(targetPos));
        t.put("currentPos", Utils.serializeVec3(currentPos));
        return t;
    }

    private void readUpdateTag(CompoundTag t) {
        if (t.contains("isStructureComplete"))
            cachedIsStructureComplete = t.getBoolean("isStructureComplete");
        if (t.contains("bounds"))
            bounds.load(t.getCompound("bounds"));
        if(t.contains("targetPos"))
            targetPos = Utils.deSerializeVec3(t.getCompound("targetPos"));
        if(t.contains("currentPos"))
            currentPos = Utils.deSerializeVec3(t.getCompound("currentPos"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        myMechanicalBlock.mechanicalSaveAdditional(tag, registries);
        tag.put("updateTag", getUpdateTagToSync()); // bounds / completion state
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        myMechanicalBlock.mechanicalLoadAdditional(tag, registries);
        readUpdateTag(tag.getCompound("updateTag"));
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
    }

    @Override
    public void readClient(CompoundTag compoundTag) {
        myMechanicalBlock.mechanicalReadClient(compoundTag);
        readUpdateTag(compoundTag);
    }
}
