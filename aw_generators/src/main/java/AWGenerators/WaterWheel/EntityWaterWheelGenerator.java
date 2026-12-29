package AWGenerators.WaterWheel;

import ARLib.network.INetworkTagReceiver;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

import static AWGenerators.Registry.ENTITY_WATERWHEEL_GENERATOR;


public class EntityWaterWheelGenerator extends BlockEntity implements INetworkTagReceiver, IMechanicalBlockProvider {

    private static final double MIN_FLOW = 0.1;
    public VertexBuffer vertexBuffer;
    public MeshData mesh;
    
    public int lastLight = -1;
    public double myInertia = Config.INSTANCE.waterWheel_inertia;
    public double maxStress = Config.INSTANCE.waterWheel_maxStress;
    public double defaultFriction = Config.INSTANCE.waterWheel_friction;
    public double maxForceMultiplier = Config.INSTANCE.waterWheel_maxForceMultiplier;
    public double k = Config.INSTANCE.waterWheel_k;
    public double myFriction = 10;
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

    public EntityWaterWheelGenerator(BlockPos pos, BlockState blockState) {
        super(ENTITY_WATERWHEEL_GENERATOR.get(), pos, blockState);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            RenderSystem.recordRenderCall(() -> {
                vertexBuffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
                VertexBufferCleaner.register(this, vertexBuffer);
            });
        }
    }

    public static <T extends BlockEntity> void tick(Level level, BlockPos blockPos, BlockState blockState, T t) {
        ((EntityWaterWheelGenerator) t).tick();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        myMechanicalBlock.mechanicalOnload();
    }

    boolean isBlockStateValid(BlockState s) {
        return s.getBlock() == Blocks.AIR || s.getFluidState().getType() == Fluids.WATER || s.getFluidState().getType() == Fluids.FLOWING_WATER;
    }

    /** +1 / -1 / 0 depending on whether water flows along 'axis' at pos */
    private double flowAlong(BlockPos pos, Direction axis) {
        FluidState fs = level.getFluidState(pos);
        if (fs.isEmpty()) return 0;
        Vec3 flow = fs.getFlow(level, pos);
        return flow.x * axis.getStepX() + flow.z * axis.getStepZ();
    }

    private boolean isFallingWater(BlockPos pos) {
        FluidState fs = level.getFluidState(pos);
        if (fs.isEmpty() || fs.isSource()) return false;
        if (fs.hasProperty(FlowingFluid.FALLING) && fs.getValue(FlowingFluid.FALLING)) return true;
        // fallback for custom fluids without the property: water above feeding it
        return !level.getFluidState(pos.above()).isEmpty();
    }

    public void tick() {
        myMechanicalBlock.mechanicalTick();

        boolean canRun = true;
        double outputForce = 0;

        Direction myFacing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos wheelCenterPos = getBlockPos().relative(myFacing.getOpposite());
        BlockPos lowerCenterPos = wheelCenterPos.below();
        BlockPos lowerCorner1 = lowerCenterPos.relative(myFacing.getClockWise());
        BlockPos lowerCorner2 = lowerCenterPos.relative(myFacing.getCounterClockWise());
        BlockPos center1 = lowerCorner1.above();
        BlockPos center2 = lowerCorner2.above();

        // --- validity checks ---
        BlockPos[] mustBeValid = {
                lowerCenterPos, lowerCenterPos.above(), lowerCenterPos.above().above(),
                lowerCorner1, lowerCorner2, center1, center2,
                center1.above(), center2.above()
        };
        for (BlockPos p : mustBeValid) {
            if (!isBlockStateValid(level.getBlockState(p))) canRun = false;
        }

        // --- bottom: flow direction decides, strength is fixed ---
        // + = water moving from corner1 side toward corner2 side
        Direction towardCorner2 = myFacing.getCounterClockWise();
        double bottomFlow = flowAlong(lowerCenterPos, towardCorner2)
                + flowAlong(lowerCorner1, towardCorner2)
                + flowAlong(lowerCorner2, towardCorner2);
        if (bottomFlow > MIN_FLOW) outputForce += 1;
        else if (bottomFlow < -MIN_FLOW) outputForce -= 1;

        // --- sides: falling water pushes harder, fixed strength ---
        if (isFallingWater(center1)) outputForce += 2;
        if (isFallingWater(center2)) outputForce -= 2;

        if (myFacing.getAxisDirection() == Direction.AxisDirection.NEGATIVE)
            outputForce = -outputForce;

        outputForce = Math.clamp(outputForce, -1, 1); // more water no longer makes it stronger

        myFriction = canRun ? defaultFriction : 3000;

        myForce = outputForce * maxForceMultiplier
                - k * Math.abs(outputForce) * Math.signum(myMechanicalBlock.internalVelocity)
                * Math.pow(Math.abs(myMechanicalBlock.internalVelocity), 2);
    }

    @Override
    public void readServer(CompoundTag compoundTag, ServerPlayer p) {
        myMechanicalBlock.mechanicalReadServer(compoundTag, p);
    }

    @Override
    public void readClient(CompoundTag compoundTag) {
        myMechanicalBlock.mechanicalReadClient(compoundTag);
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