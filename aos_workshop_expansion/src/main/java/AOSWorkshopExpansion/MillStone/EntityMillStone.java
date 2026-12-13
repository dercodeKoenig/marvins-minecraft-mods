package AOSWorkshopExpansion.MillStone;

import AOSWorkshopExpansion.Config;
import ARLib.ARLibRegistry;
import ARLib.gui.GuiHandlerBlockEntity;
import ARLib.gui.modules.guiModuleButton;
import ARLib.holoProjector.itemHoloProjector;
import ARLib.multiblockCore.BlockMultiblockMaster;
import ARLib.multiblockCore.EntityMultiblockMaster;
import ARLib.network.PacketBlockEntity;
import ARLib.utils.BlockIdentifier;
import ARLib.utils.DimensionUtils;
import ARLib.utils.ItemUtils;
import ARLib.utils.VertexBufferCleaner;
import AgeOfSteam.Core.AbstractMechanicalBlock;
import AgeOfSteam.Core.IMechanicalBlockProvider;
import AgeOfSteam.Static;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static AOSWorkshopExpansion.Registry.ENTITY_MILLSTONE;
import static AOSWorkshopExpansion.Registry.MILLSTONE;
import static ARLib.gui.modules.guiModuleButton.BuiltinButtons.*;
import static AgeOfSteam.Registry.WOODEN_AXLE;

public class EntityMillStone extends EntityMultiblockMaster implements IMechanicalBlockProvider {


    // "c" is ALWAYS used for the controller/master block.
    public static Object[][][] structure = {
            {{'S', 'A', 'S'}, {'S', 'c', 'S'}, {'S', 'A', 'S'}}
    };
    public static boolean[][][] hideBlocks = {
            {{true, false, true}, {true, true, true}, {true, false, true}}
    };
    public static HashMap<Character, List<Block>> charMapping = new HashMap<>();

    static {
        List<Block> c = new ArrayList<>();
        c.add(MILLSTONE.get());
        charMapping.put('c', c);

        List<Block> A = new ArrayList<>();
        A.add(WOODEN_AXLE.get());
        charMapping.put('A', A);

        List<Block> S = new ArrayList<>();
        S.add(Blocks.STONE_SLAB);
        charMapping.put('S', S);
    }

    public VertexBuffer vertexBufferPlate;
    public MeshData meshPlate;
    public VertexBuffer vertexBufferStone;
    public MeshData meshStone;
    public VertexBuffer vertexBufferAxle;
    public MeshData meshAxle;    public ItemStackHandler inventory = new ItemStackHandler(18) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public void onContentsChanged(int slot) {
            setChanged();
            sendUpdateTag(null);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            for (MillstoneRecipeManager.MillstoneRecipe i : MillstoneRecipeManager.INSTANCE.recipes) {
                if (ItemUtils.matches(i.inputItemId, stack) || ItemUtils.matches(i.outputItem.id, stack))
                    return true;
            }
            return false;
        }

    };
    public int lastLight;
    public GuiHandlerBlockEntity guiHandler;
    AbstractMechanicalBlock myMechanicalBlock = new AbstractMechanicalBlock(0, this) {
        @Override
        public double getMaxStress() {
            return Config.INSTANCE.Millstone_Max_Stress;
        }

        @Override
        public double getInertia(Direction direction) {
            return Config.INSTANCE.Millstone_Inertia;
        }

        @Override
        public double getTorqueResistance(Direction direction) {
            return Config.INSTANCE.Millstone_Resistance;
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

    public EntityMillStone(BlockPos pos, BlockState blockState) {
        super(ENTITY_MILLSTONE.get(), pos, blockState);
        myMechanicalBlock.resetRotationAfterX = 360 * 4;
        super.forwardInteractionToMaster = true;

        if (FMLEnvironment.dist == Dist.CLIENT) {
            RenderSystem.recordRenderCall(() -> {
                vertexBufferStone = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
                vertexBufferPlate = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
                vertexBufferAxle = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);

                VertexBufferCleaner.register(this, vertexBufferStone);
                VertexBufferCleaner.register(this, vertexBufferPlate);
                VertexBufferCleaner.register(this, vertexBufferAxle);
            });
        }

        guiHandler = new GuiHandlerBlockEntity(this);
        guiHandler.modules.addAll(
                ARLib.gui.modules.guiModulePlayerInventorySlot.makePlayerHotbarModules(10, 135, 1000, 0, 1, guiHandler)
        );
        guiHandler.modules.addAll(
                ARLib.gui.modules.guiModulePlayerInventorySlot.makePlayerInventoryModules(10, 75, 2000, 0, 1, guiHandler)
        );
        for (int x = 0; x < 9; x++) {
            for (int y = 0; y < 2; y++) {
                int slotId = x + y * 9;
                int slotx = 10 + x * 18;
                int sloty = 10 + y * 18;
                guiHandler.modules.add(
                        new ARLib.gui.modules.guiModuleItemHandlerSlot(slotId, inventory, slotId, 1, 0, guiHandler, slotx, sloty)
                );
            }
        }

        guiModuleButton takeAllButton = new guiModuleButton(99,"\\/",guiHandler, 60,50,60,16,BTN_BLACK, BTN_W, BTN_H);
        takeAllButton.color = 0xffffffff;
        guiHandler.modules.add(takeAllButton);
    }

    public static <T extends BlockEntity> void tick(Level level, BlockPos blockPos, BlockState blockState, T t) {
        ((EntityMillStone) t).tick();
    }

    @Override
    public void onLoad() {
        if (level.isClientSide) {
            CompoundTag i = new CompoundTag();
            i.put("client_onLoad", new CompoundTag());
            PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(this, i));
        }
        super.onLoad();
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player instanceof ServerPlayer serverPlayer)
            guiHandler.signalOpenGui(serverPlayer, 190, 160, true);
        return InteractionResult.SUCCESS_NO_ITEM_USED;
    }

    @Override
    public void onStructureComplete() {
        if (level.isClientSide)
            // this is executed before minecraft updates the blockstate on client
            // but resetRotation (to make it sync to the rotation) checks for connected mechanical blocks and it only connects to other mechanical blocks when the multiblock is formed
            // so i update it directly here
            level.setBlock(getBlockPos(), getBlockState().setValue(BlockMultiblockMaster.STATE_MULTIBLOCK_FORMED, true), 3);
        myMechanicalBlock.mechanicalOnload();
    }

    @Override
    public boolean shouldHideBlock(int y, int z, int x, BlockState stateInWorld) {
        return stateInWorld.getBlock() != WOODEN_AXLE.get();
    }

    public void popInventory() {
        ItemStack stack;
        for (int i = 0; i < 18; i++) {
            stack = inventory.getStackInSlot(i).copy();
            Block.popResource(level, getBlockPos(), stack);
            inventory.setStackInSlot(i, ItemStack.EMPTY);
        }
        setChanged();
        sendUpdateTag(null);
    }

    public void placeStructurePreview() {
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        CompoundTag info = new CompoundTag();
        info.putString("dimension", DimensionUtils.getLevelId(level));
        info.putString("selectedMachine", "MillStone");
        info.putInt("y", 0);
        BlockPos offset = new BlockPos(0, 0, 0).relative(facing).relative(facing.getClockWise());
        info.putInt("posX", getBlockPos().getX() + offset.getX());
        info.putInt("posY", getBlockPos().getY());
        info.putInt("posZ", getBlockPos().getZ() + offset.getZ());
        info.putInt("stepX", facing.getStepX());
        info.putInt("stepZ", facing.getStepZ());
        ((itemHoloProjector) ARLibRegistry.ITEM_HOLOPROJECTOR.get()).placeLayer(info);
    }

    public void tick() {
        myMechanicalBlock.mechanicalTick();
        if (!level.isClientSide) {
            guiHandler.serverTick();

            if (getBlockState().getValue(BlockMultiblockMaster.STATE_MULTIBLOCK_FORMED)) {
                double directionMultiplier = 1;
                Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
                if (facing == Direction.EAST || facing == Direction.NORTH)
                    directionMultiplier = -1;

                float directionOffset = 360;
                if (facing == Direction.NORTH) directionOffset += 90;
                if (facing == Direction.SOUTH) directionOffset += 270;
                if (facing == Direction.EAST) directionOffset += 360;
                if (facing == Direction.WEST) directionOffset += 180;

                for (int i = 0; i < 18; i++) {
                    double slotRotation = directionOffset + 20 * i - (float) (directionMultiplier * myMechanicalBlock.currentRotation * 0.25);
                    slotRotation = slotRotation % 360;
                    double lastSlotRotation = directionOffset + 20 * i - (float) ((directionMultiplier * (myMechanicalBlock.currentRotation - Static.rad_to_degree(myMechanicalBlock.internalVelocity) / Static.TPS)) * 0.25);
                    lastSlotRotation = lastSlotRotation % 360;

                    if (Math.abs(slotRotation - lastSlotRotation) > Math.abs(Static.rad_to_degree(myMechanicalBlock.internalVelocity) / Static.TPS) * 2) {
                        ItemStack stackInSlot = inventory.getStackInSlot(i);
                        if (!stackInSlot.isEmpty()) {
                            for (MillstoneRecipeManager.MillstoneRecipe r : MillstoneRecipeManager.INSTANCE.recipes) {
                                if (ItemUtils.matches(r.inputItemId, stackInSlot)) {
                                    float rf = level.random.nextFloat();
                                    if (rf <= 1f / r.timeRequired) {
                                        ItemStack output = ItemUtils.getItemStackFromIdOrTag(r.outputItem.id, r.outputItem.amount * stackInSlot.getCount(), level.registryAccess());
                                        inventory.setStackInSlot(i, output);
                                        setChanged();
                                        sendUpdateTag(null);
                                    }
                                    break;
                                }
                            }
                        }

                    }
                }
            } else {
                if (level.getGameTime() % 51 == 0) {
                    super.scanStructure();
                }
            }
        }

        for (int i = 0; i < 1; i++) {
            SoundEvent[] sounds = {
                    SoundEvents.GRAVEL_BREAK,
                    SoundEvents.STONE_HIT
            };
            int randomIndex = level.random.nextInt(sounds.length);
            SoundEvent randomEvent = sounds[randomIndex];
            level.playSound(null, getBlockPos(), randomEvent,
                    SoundSource.BLOCKS, 0.02f * (float) ((Math.abs(myMechanicalBlock.internalVelocity))), 0.1f * (float) (Math.abs(myMechanicalBlock.internalVelocity)));  //
        }
    }

    public void sendUpdateTag(@Nullable ServerPlayer target) {
        if (target == null) {
            PacketDistributor.sendToPlayersTrackingChunk((ServerLevel) level, new ChunkPos(getBlockPos()), PacketBlockEntity.getBlockEntityPacket(this, getUpdateTag()));
        } else {
            PacketDistributor.sendToPlayer(target, PacketBlockEntity.getBlockEntityPacket(this, getUpdateTag()));
        }
    }

    public void readUpdateTag(CompoundTag tag) {
        if (tag.contains("inventory")) {
            inventory.deserializeNBT(level.registryAccess(), tag.getCompound("inventory"));
        }
    }

    public CompoundTag getUpdateTag() {
        CompoundTag info = new CompoundTag();
        info.put("inventory", inventory.serializeNBT(level.registryAccess()));
        return info;
    }

    @Override
    public void readClient(CompoundTag tag) {
        myMechanicalBlock.mechanicalReadClient(tag);
        guiHandler.readClient(tag);
        readUpdateTag(tag);
        super.readClient(tag);
    }

    @Override
    public void readServer(CompoundTag tag, ServerPlayer p) {
        myMechanicalBlock.mechanicalReadServer(tag, p);
        guiHandler.readServer(tag);
        if (tag.contains("client_onLoad"))
            sendUpdateTag(p);
        if(tag.contains("guiButtonClick")){
            if(tag.getInt("guiButtonClick") == 99){
                // take all
                for (int i = 0; i < inventory.getSlots(); i++) {
                    ItemStack stack = inventory.getStackInSlot(i);
                    p.getInventory().placeItemBackInInventory(stack.copy());
                    inventory.setStackInSlot(i, ItemStack.EMPTY);
                    setChanged();
                }
            }
        }
        super.readServer(tag, p);
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        myMechanicalBlock.mechanicalLoadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
    }

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        myMechanicalBlock.mechanicalSaveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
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
        if (!getBlockState().getValue(BlockMultiblockMaster.STATE_MULTIBLOCK_FORMED)) return null;
        if (direction.getAxis() == getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis())
            return myMechanicalBlock;
        else return null;
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }
}
