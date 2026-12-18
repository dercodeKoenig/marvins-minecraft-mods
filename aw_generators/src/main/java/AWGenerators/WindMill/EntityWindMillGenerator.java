package AWGenerators.WindMill;

import ARLib.network.INetworkTagReceiver;
import ARLib.network.PacketBlockEntity;
import ARLib.utils.BlockIdentifier;
import ARLib.utils.VertexBufferCleaner;
import AWGenerators.Config;
import AgeOfSteam.Core.AbstractMechanicalBlock;
import AgeOfSteam.Core.IMechanicalBlockProvider;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

import static AWGenerators.Registry.ENTITY_WINDMILL_GENERATOR;


public class EntityWindMillGenerator extends BlockEntity implements INetworkTagReceiver, IMechanicalBlockProvider {

    public static PerlinSimplexNoise noiseWindStrength = new PerlinSimplexNoise(new SingleThreadedRandomSource(8082003), List.of(-2, -1, 0, 1, 2));
    public static PerlinSimplexNoise noiseWindDirection = new PerlinSimplexNoise(new SingleThreadedRandomSource(4092003), List.of(-2, -1, 0, 1, 2));

    public VertexBuffer vertexBuffer_wheel;
    public MeshData mesh_wheel;
    public VertexBuffer vertexBuffer_axle;
    public MeshData mesh_axle;
    public VertexBuffer vertexBuffer;
    public MeshData mesh;
    public int lastLight = -1;
    public PerlinSimplexNoise noiseOffset = new PerlinSimplexNoise(new SingleThreadedRandomSource(new Random().nextInt()), List.of(-2, -1, 0, 1, 2));

    public double forcePerBlock = Config.INSTANCE.windmill_forcePerBlock;
    public double windSpeedMultiplier = Config.INSTANCE.windmill_windSpeedMultiplier;
    public double frictionPerBlock = Config.INSTANCE.windmill_frictionPerBlock;
    public double inertiaPerBlock = Config.INSTANCE.windmill_inertiaPerBlock;
    public int max_size = Config.INSTANCE.windmill_maxSize;

    // usually, changes in wind are slowly with noise. but on server start or entity load,
    // it will just start at a random starting value and this can cause a huge sudden change in force.
    // this change in force will overstress the network and cause it to break.
    // this is why we have to slowly increase force so that it does not have this big spikes in force
    public double forceSteps = 0.0005; // should be 1 after 100 seconds
    public double currentForceMultiplier = 0;

    public int size;
    public int lastSize;

    public double myFriction = Config.INSTANCE.windmill_friction;
    public double myInertia = Config.INSTANCE.windmill_inertia;
    public double maxStress = Config.INSTANCE.windmill_maxStress;
    public double myForce = 0;

    public AbstractMechanicalBlock myMechanicalBlock = new AbstractMechanicalBlock(0, this) {
        @Override
        public double getMaxStress() {
            return maxStress;
        }

        @Override
        public double getInertia(Direction face) {
            return myInertia;
        }

        @Override
        public double getTorqueResistance(Direction face) {
            return myFriction;
        }

        @Override
        public double getTorqueProduced(Direction face) {
            return myForce;
        }

        @Override
        public double getRotationMultiplierToInside(@org.jetbrains.annotations.Nullable Direction receivingFace) {
            return 1;
        }
    };
    boolean isScanning = false;

    public EntityWindMillGenerator(BlockPos pos, BlockState blockState) {
        super(ENTITY_WINDMILL_GENERATOR.get(), pos, blockState);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            RenderSystem.recordRenderCall(() -> {
                vertexBuffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
                vertexBuffer_wheel = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
                vertexBuffer_axle = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);

                VertexBufferCleaner.register(this, vertexBuffer);
                VertexBufferCleaner.register(this, vertexBuffer_wheel);
                VertexBufferCleaner.register(this, vertexBuffer_axle);
            });
        }
    }

    public static <T extends BlockEntity> void tick(Level level, BlockPos blockPos, BlockState blockState, T t) {
        ((EntityWindMillGenerator) t).tick();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        myMechanicalBlock.mechanicalOnload();
        if (level.isClientSide) {
            CompoundTag info = new CompoundTag();
            info.put("client_onLoad", new CompoundTag());
            PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(this, info));
        }
        if (!level.isClientSide) {
            scanStructure();
        }
    }

    boolean isBlockValidAt(BlockPos p) {
        ChunkAccess chunk = level.getChunk(p);
        level.getChunk(chunk.getPos().x, chunk.getPos().z, ChunkStatus.FULL, true);
        BlockState state = level.getBlockState(p);
        if (state.getBlock() instanceof BlockWindMillBlade b) {
            if (!state.getValue(BlockWindMillGenerator.STATE_MULTIBLOCK_FORMED)) {
                return true;
            } else {
                BlockPos masterPos = b.getMaster(new BlockIdentifier(level, p));
                if (masterPos == null || masterPos.equals(getBlockPos())) {
                    return true;
                }
            }
        }
        return false;
    }

    void resetInvalidBlocks(Set<BlockPos> validBlocks) {
        Direction myFacing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos center = getBlockPos().relative(myFacing.getOpposite());

        int zMultiplier = myFacing.getAxis() == Direction.Axis.X ? 1 : 0;
        int xMultiplier = myFacing.getAxis() == Direction.Axis.Z ? 1 : 0;

        // now reset all blocks that could have been modified by this generator, except for the valid blocks
        // if the block has a different master, do not reset it, it belongs to another controller
        // if it has no master (maybe because master chunk not loaded yet (when it loads it will scan during onLoad and set the state to true again if required))
        // or has this as master, reset state to false
        for (int x = -max_size; x <= max_size; x++) {
            for (int y = -max_size; y <= max_size; y++) {
                BlockPos targetBlock = center.offset(x * xMultiplier, y, x * zMultiplier);
                if (!validBlocks.contains(targetBlock)) {
                    ChunkAccess chunk = level.getChunk(targetBlock);
                    level.getChunk(chunk.getPos().x, chunk.getPos().z, ChunkStatus.FULL, true);
                    BlockState state = level.getBlockState(targetBlock);
                    if (state.getBlock() instanceof BlockWindMillBlade b) {
                        if (state.getValue(BlockWindMillGenerator.STATE_MULTIBLOCK_FORMED)) {
                            BlockPos masterPos = b.getMaster(new BlockIdentifier(level, targetBlock));
                            if (masterPos == null || masterPos.equals(getBlockPos())) {
                                level.setBlock(targetBlock, state.setValue(BlockWindMillGenerator.STATE_MULTIBLOCK_FORMED, false), 3);
                            }
                        }
                    }
                }
            }
        }
    }

    public void scanStructure() {
        if (level.isClientSide) return;
        if (isScanning) return;
        isScanning = true;

        Direction myFacing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos center = getBlockPos().relative(myFacing.getOpposite());

        int zMultiplier = myFacing.getAxis() == Direction.Axis.X ? 1 : 0;
        int xMultiplier = myFacing.getAxis() == Direction.Axis.Z ? 1 : 0;

        // scan in expanding radius and keep the largest valid size
        int maxValidRadius = 0;
        int currentRadius = 0;
        Set<BlockPos> validBlocks = new HashSet<>();
        A:
        {
            while (true) {
                List<BlockPos> validBlocks_tmp = new ArrayList<>();
                for (int x = -currentRadius; x <= currentRadius; x++) {
                    for (int y = -1; y <= 1; y++) {
                        BlockPos targetBlock = center.offset(x * xMultiplier, y, x * zMultiplier);
                        if (!isBlockValidAt(targetBlock)) {
                            break A;
                        } else {
                            validBlocks_tmp.add(targetBlock);
                        }
                    }
                }
                for (int y = -currentRadius; y <= currentRadius; y++) {
                    for (int x = -1; x <= 1; x++) {
                        BlockPos targetBlock = center.offset(x * xMultiplier, y, x * zMultiplier);
                        if (!isBlockValidAt(targetBlock)) {
                            break A;
                        } else {
                            validBlocks_tmp.add(targetBlock);
                        }
                    }
                }

                // if the loops did not detect a wrong block, this current radius is valid
                maxValidRadius = currentRadius; // set max valid radius
                validBlocks.addAll(validBlocks_tmp); // add all blocks that belong to this radius
                currentRadius++; // increase radius for next scan

                if (maxValidRadius >= max_size) {
                    break A;
                }
            }
        }

        // radius 0 is the axle, radius 1 is the axle connection, blades starting at radius 2
        // so if radius is 3, there are 2 blades and 1 connection to the axle
        this.size = maxValidRadius - 1;

        if (size > 0) {
            // the structure is valid, update the client with the new size and set state to true
            PacketDistributor.sendToPlayersTrackingChunk((ServerLevel) level, new ChunkPos(getBlockPos()), PacketBlockEntity.getBlockEntityPacket(this, getUpdateTag()));
            level.setBlock(getBlockPos(), getBlockState().setValue(BlockWindMillGenerator.STATE_MULTIBLOCK_FORMED, true), 3);

            // now for all valid blocks set the state to true and set this as master pos
            for (BlockPos i : validBlocks) {
                BlockState s = level.getBlockState(i);
                if (s.getBlock() instanceof BlockWindMillBlade b) {
                    level.setBlock(i, s.setValue(BlockWindMillGenerator.STATE_MULTIBLOCK_FORMED, true), 3);
                    b.setMaster(new BlockIdentifier(level, i), getBlockPos());
                }
            }
        } else {
            // structure is not valid, set state t0 false
            level.setBlock(getBlockPos(), getBlockState().setValue(BlockWindMillGenerator.STATE_MULTIBLOCK_FORMED, false), 3);
            // also clear all valid blocks because it can still have some from s0 and s1
            validBlocks.clear();
        }

        // if the structure was reduced in size or is completely invalid, ensure no blocks with state=true remain
        resetInvalidBlocks(validBlocks);

        // start interpolating from 0 to target force slowly
        currentForceMultiplier = 0;
        isScanning = false;
    }

    public void tick() {
        myMechanicalBlock.mechanicalTick();

        if (!level.isClientSide) {
            if (getBlockState().getValue(BlockWindMillGenerator.STATE_MULTIBLOCK_FORMED)) {
                // interpolate from 0 to normal force
                if (currentForceMultiplier < 1)
                    currentForceMultiplier += forceSteps;
                else
                    currentForceMultiplier = 1;

                // sample wind speed and direction
                double randomOffset = noiseOffset.getValue((double) System.currentTimeMillis() / 100000, 0, false);
                double noiseval = noiseWindStrength.getValue((double) System.currentTimeMillis() / 80000 + randomOffset / 10, 0, false);
                double windSpeed = windSpeedMultiplier * Math.pow(Math.abs(noiseval), 1d / 3d) * Math.signum(noiseval);

                // make some difference in wind direction, but not too much, we want the windmill to be spinning!
                double windDirection = noiseWindDirection.getValue((double) System.currentTimeMillis() / 60000, 0, false);
                if (getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis() == Direction.Axis.X)
                    windSpeed = windSpeed * (0.4 + 0.6 * Math.abs(Math.cos(2 * Math.PI * windDirection)));
                if (getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis() == Direction.Axis.Z)
                    windSpeed = windSpeed * (0.4 + 0.6 * Math.abs(Math.sin(2 * Math.PI * windDirection)));

                // calculate force / inertia / friction
                myForce = 0;
                myInertia = 0;
                int numberOfBlocks = 0;
                for (int i = 0; i < size; i++) {
                    int r = i + 2;
                    int bladeNumOnThisRadius = 4 * 3;
                    double bladeSpeed = myMechanicalBlock.internalVelocity * r;
                    myForce += forcePerBlock * bladeNumOnThisRadius * Math.pow(windSpeed - bladeSpeed, 2) * Math.signum(windSpeed - bladeSpeed) * r;
                    myInertia += inertiaPerBlock * bladeNumOnThisRadius * r;
                    numberOfBlocks += bladeNumOnThisRadius;
                }
                myFriction = frictionPerBlock * numberOfBlocks;

                myForce *= currentForceMultiplier; // will slowly increase to 1 over a few ticks
                //System.out.println(currentForceMultiplier+":"+windSpeed+" --  "+myForce+":"+myInertia+":"+myFriction+":"+myMechanicalBlock.internalVelocity);

            } else {
                currentForceMultiplier = 0;
                myForce = 0;
                myFriction = 1;
                myInertia = 1;
            }
        }
    }

    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("size", size);
        return tag;
    }

    public void readUpdateTag(CompoundTag tag) {
        if (tag.contains("size")) {
            this.size = tag.getInt("size");
        }
    }

    @Override
    public void readServer(CompoundTag compoundTag, ServerPlayer p) {
        myMechanicalBlock.mechanicalReadServer(compoundTag, p);
        if (compoundTag.contains("client_onLoad")) {
            PacketDistributor.sendToPlayer(p, PacketBlockEntity.getBlockEntityPacket(this, getUpdateTag()));
        }
    }

    @Override
    public void readClient(CompoundTag compoundTag) {
        myMechanicalBlock.mechanicalReadClient(compoundTag);
        readUpdateTag(compoundTag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        myMechanicalBlock.mechanicalLoadAdditional(tag, registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        myMechanicalBlock.mechanicalSaveAdditional(tag, registries);
    }

    @Override
    public AbstractMechanicalBlock getMechanicalBlock(Direction direction) {
        if (direction == getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)) {
            return myMechanicalBlock;
        }
        return null;
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }
}