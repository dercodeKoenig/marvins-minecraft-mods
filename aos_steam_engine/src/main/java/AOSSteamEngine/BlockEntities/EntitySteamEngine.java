package AOSSteamEngine.BlockEntities;

import AOSSteamEngine.Blocks.BoilerTank;
import AOSSteamEngine.Registry;
import AOSSteamEngine.Utils;
import ARLib.gui.GuiHandlerBlockEntity;
import ARLib.gui.modules.guiModuleFluidTankDisplay;
import ARLib.multiblockCore.BlockMultiblockMaster;
import ARLib.multiblockCore.EntityMultiblockMaster;
import ARLib.network.INetworkTagReceiver;
import AgeOfSteam.Core.AbstractMechanicalBlock;
import AgeOfSteam.Core.IMechanicalBlockProvider;
import jdk.jshell.execution.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.checkerframework.checker.units.qual.A;

import javax.annotation.Nullable;
import java.util.*;

import static AOSSteamEngine.Registry.*;
import static AOSWorkshopExpansion.Registry.WOODMILL;
import static AgeOfSteam.Registry.CASING_SLAB;

public class EntitySteamEngine extends EntityMultiblockMaster implements IMechanicalBlockProvider, INetworkTagReceiver {

    public static Object[][][] structure = {
            {
                    {null, 'A', null},
                    {'C', 'a', 'C'},
                    {'C', 'c', 'C'},
            }
    };
    public static HashMap<Character, List<Block>> charMapping = new HashMap<>();

    static {
        List<Block> c = new ArrayList<>();
        c.add(STEAM_ENGINE.get());
        charMapping.put('c', c);

        List<Block> C = new ArrayList<>();
        C.add(CASING_SLAB.get());
        charMapping.put('C', C);

        List<Block> a = new ArrayList<>();
        a.add(Blocks.AIR);
        charMapping.put('a', a);

        List<Block> A = new ArrayList<>();
        A.add(STEAM_ENGINE_CRANKSHAFT.get());
        charMapping.put('A', A);

    }

    public FluidTank inputTank = new FluidTank(4000, Utils::isSteam) {
        @Override
        public void onContentsChanged() {
            scanStructure();
        }
    };
    public FluidTank frontTank = new FluidTank(4000, Utils::isSteam) {
        @Override
        public void onContentsChanged() {
            scanStructure();
        }
    };
    public FluidTank backTank = new FluidTank(4000, Utils::isSteam) {
        @Override
        public void onContentsChanged() {
            scanStructure();
        }
    };
    public AbstractMechanicalBlock myMechanicalBlock = new AbstractMechanicalBlock(0, this) {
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
            return 10;
        }

        @Override
        public double getTorqueProduced(Direction direction) {
            // the direction is dictated by the steering gear of the model at 115°.
            // the engine can not run the other direction!
            // has to be adjusted per facing
            return currentForce * getRotationDirection();
        }

        @Override
        public double getRotationMultiplierToInside(@org.jetbrains.annotations.Nullable Direction direction) {
            return 1;
        }
    };

    GuiHandlerBlockEntity guiHandler = new GuiHandlerBlockEntity(this);
    double currentForce = 0;

    public EntitySteamEngine(BlockPos pos, BlockState blockState) {
        super(ENTITY_STEAM_ENGINE.get(), pos, blockState);
        super.forwardInteractionToMaster = true;
        guiHandler.modules.add(
                new guiModuleFluidTankDisplay(0, frontTank, 0, guiHandler, 10, 10)
        );
        guiHandler.modules.add(
                new guiModuleFluidTankDisplay(1, backTank, 0, guiHandler, 30, 10)
        );
    }

    @Override
    public void onLoad() {
        myMechanicalBlock.mechanicalOnload();
    }

    public int getRotationDirection() {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        return (facing == Direction.NORTH || facing == Direction.EAST) ? -1 : 1;
    }

    // normalize rotation, 0° when fully extended
    public double getRotationProgress() {
        return (getRotationDirection() * myMechanicalBlock.currentRotation + 540) % 360;
    }

    public IFluidHandler getFluidHandler(Direction face) {
        if (face == Direction.UP && getBlockState().getValue(BlockMultiblockMaster.STATE_MULTIBLOCK_FORMED))
            return inputTank;
        return null;
    }

    public void transferFromInput(FluidTank target) {
        FluidStack canExtract = inputTank.drain(inputTank.getFluidAmount(), IFluidHandler.FluidAction.SIMULATE);
        if (!canExtract.isEmpty()) {
            int canFill = target.fill(canExtract, IFluidHandler.FluidAction.SIMULATE);
            if (canFill > 0) {
                target.fill(inputTank.drain(canFill, IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    public void tick() {
        myMechanicalBlock.mechanicalTick();
        if (!level.isClientSide) {
            guiHandler.serverTick();
            double rotation = getRotationProgress();
            double rotationRad = rotation / 180 * Math.PI;

            double capacityMultiplier = 200000;
            double forceMultiplier = 200;

            frontTank.setCapacity((int) ((1.1 + Math.cos(rotationRad + Math.PI)) * capacityMultiplier));
            backTank.setCapacity((int) ((1.1 + Math.cos(rotationRad)) * capacityMultiplier));

            if (rotation > 352.5 || rotation < 137.5) {
                // front steam inlet open
                transferFromInput(frontTank);
            }
            if (rotation > 155 && rotationRad < 335) {
                // front steam outlet open
                frontTank.drain(frontTank.getFluidAmount(), IFluidHandler.FluidAction.EXECUTE);
            }

            if (rotation > 172.5 && rotation < 317.5) {
                // back steam inlet open
                transferFromInput(backTank);
            }
            if (rotation > 335 || rotation < 115) {
                // back steam outlet open
                backTank.drain(backTank.getFluidAmount(), IFluidHandler.FluidAction.EXECUTE);
            }

            double pressureDiff = (double) frontTank.getFluidAmount() / frontTank.getCapacity() - (double) backTank.getFluidAmount() / backTank.getCapacity();
            currentForce = Math.sin(rotationRad) * forceMultiplier * pressureDiff;
        }
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player instanceof ServerPlayer serverPlayer)
            guiHandler.signalOpenGui(serverPlayer, 80, 80, true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void readServer(CompoundTag compoundTag, ServerPlayer serverPlayer) {
        super.readServer(compoundTag, serverPlayer);
        myMechanicalBlock.mechanicalReadServer(compoundTag, serverPlayer);
        guiHandler.readServer(compoundTag);
    }

    @Override
    public void readClient(CompoundTag compoundTag) {
        super.readClient(compoundTag);
        myMechanicalBlock.mechanicalReadClient(compoundTag);
        guiHandler.readClient(compoundTag);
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
    public Object[][][] getStructure() {
        return structure;
    }

    @Override
    public HashMap<Character, List<Block>> getCharMapping() {
        return charMapping;
    }

    @Override
    public AbstractMechanicalBlock getMechanicalBlock(Direction direction) {
        return null;
    }

    @Override
    public Map<Direction, AbstractMechanicalBlock> getConnectedParts(IMechanicalBlockProvider mechanicalBlockProvider, @Nullable AbstractMechanicalBlock MechanicalBlock) {
        Map<Direction, AbstractMechanicalBlock> parts = new HashMap<>();
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (level.getBlockEntity(getBlockPos().relative(facing, 2)) instanceof EntitySteamEngineCrankshaft cs) {
            if (cs.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING) == facing)
                parts.put(facing, cs.myMechanicalBlock);
        }
        return parts;
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }
}
