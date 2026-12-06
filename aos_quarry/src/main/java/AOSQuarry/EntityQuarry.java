package AOSQuarry;

import ARLib.network.INetworkTagReceiver;
import ARLib.network.PacketBlockEntity;
import AgeOfSteam.Core.AbstractMechanicalBlock;
import AgeOfSteam.Core.IMechanicalBlockProvider;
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
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.Set;
import java.util.TreeSet;

import static AOSQuarry.Registry.ENTITY_QUARRY;

public class EntityQuarry extends BlockEntity implements IMechanicalBlockProvider, INetworkTagReceiver {
    int xMin = 0;
    int yMin = 0;
    int zMin = 0;
    int xMax = 0;
    int yMax = 0;
    int zMax = 0;

    // todo: smooth interpolation sync of position to client
    float cx = 0;
    float cy = 0;
    float cz = 0;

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
            return currentResistance;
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
            Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
            BlockPos pos = getBlockPos();
            yMin = pos.getY();
            yMax = yMin + 4;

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
            xMin = Math.min(Math.min(p1.getX(), p2.getX()), Math.min(p3.getX(), p4.getX()));
            xMax = Math.max(Math.max(p1.getX(), p2.getX()), Math.max(p3.getX(), p4.getX()));
            zMin = Math.min(Math.min(p1.getZ(), p2.getZ()), Math.min(p3.getZ(), p4.getZ()));
            zMax = Math.max(Math.max(p1.getZ(), p2.getZ()), Math.max(p3.getZ(), p4.getZ()));

            markStructurePositionsInvalid();
        } else {
            CompoundTag tag = new CompoundTag();
            tag.putInt("request_update_tag", 0);
            PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(this, tag));
        }
    }


    private CompoundTag getUpdateTagToSync() {
        CompoundTag t = new CompoundTag();
        t.putBoolean("isStructureComplete", isStructureComplete());
        t.putInt("xMax", xMax);
        t.putInt("yMax", yMax);
        t.putInt("zMax", zMax);
        t.putInt("xMin", xMin);
        t.putInt("yMin", yMin);
        t.putInt("zMin", zMin);
        return t;
    }

    private void readUpdateTag(CompoundTag t) {
        if (t.contains("isStructureComplete"))
            cachedIsStructureComplete = t.getBoolean("isStructureComplete");
        if (t.contains("xMin"))
            xMin = t.getInt("xMin");
        if (t.contains("yMin"))
            yMin = t.getInt("yMin");
        if (t.contains("zMin"))
            zMin = t.getInt("zMin");
        if (t.contains("xMax"))
            xMax = t.getInt("xMax");
        if (t.contains("yMax"))
            yMax = t.getInt("yMax");
        if (t.contains("zMax"))
            zMax = t.getInt("zMax");
    }

    public void sendUpdateTag(ServerPlayer player) {
        if (player == null) {
            if (level instanceof ServerLevel serverLevel)
                PacketDistributor.sendToPlayersTrackingChunk(serverLevel, new ChunkPos(getBlockPos()), PacketBlockEntity.getBlockEntityPacket(this, getUpdateTagToSync()));
        } else
            PacketDistributor.sendToPlayer(player, PacketBlockEntity.getBlockEntityPacket(this, getUpdateTagToSync()));
    }

    public void markStructureIncomplete() {
        cachedIsStructureComplete = false;
    }

    public void markStructurePositionsInvalid() {
        cachedStructurePositions = null;
        markStructureIncomplete();
    }

    public boolean isStructureComplete() {
        return cachedIsStructureComplete;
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
            for (int x = xMin; x <= xMax; x++) {
                boolean edgeX = (x == xMin || x == xMax);
                for (int y = yMin; y <= yMax; y++) {
                    boolean edgeY = (y == yMin || y == yMax);
                    for (int z = zMin; z <= zMax; z++) {
                        boolean edgeZ = (z == zMin || z == zMax);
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
// TODO: into onload split this
    public boolean completeStructureTick() {
        if (cachedIsStructureComplete) return true;
        if (energy < 5) return false;
        for (BlockPos p : getStructurePositions()) {
            ChunkPos cp = new ChunkPos(p);
            level.getChunk(cp.x, cp.z, ChunkStatus.FULL, true);
            BlockState state = level.getBlockState(p);
            if (!state.is(Registry.STRUCTURE.get())) {
                state = Block.updateFromNeighbourShapes(Registry.STRUCTURE.get().defaultBlockState(), level, p);
                level.setBlock(p, state, 3);
                energy -= 5;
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
            double energySpace = Math.max(0, 5 - energy);
            double energyIn = Math.abs(myMechanicalBlock.internalVelocity);
            energyIn = Math.min(energyIn, 0.5);
            energyIn = Math.min(energyIn, energySpace);
            energy += energyIn;
            currentResistance = energyIn * 10;
            completeStructureTick();
        }

        cx = (float) (xMax + xMin) / 2;
        cy = (float) yMin;
        cz = (float) (zMax + zMin) / 2;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        myMechanicalBlock.mechanicalSaveAdditional(tag, registries);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        myMechanicalBlock.mechanicalLoadAdditional(tag, registries);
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
