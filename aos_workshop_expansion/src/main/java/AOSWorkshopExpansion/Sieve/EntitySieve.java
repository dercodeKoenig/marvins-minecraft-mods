package AOSWorkshopExpansion.Sieve;

import AOSWorkshopExpansion.Config;
import ARLib.network.INetworkTagReceiver;
import ARLib.network.PacketBlockEntity;
import ARLib.utils.*;
import AOSWorkshopExpansion.Sieve.Items.ItemSieveUpgrade;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.BlockCrankShaftBase;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.EntityCrankShaftBase;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.ICrankShaftConnector;
import AgeOfSteam.Core.AbstractMechanicalBlock;
import AgeOfSteam.Core.IMechanicalBlockProvider;
import AgeOfSteam.Static;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;

import static AOSWorkshopExpansion.Registry.ENTITY_SIEVE;
import static AOSWorkshopExpansion.Registry.SIEVE_HOPPER_UPGRADE;

public class EntitySieve extends BlockEntity implements IMechanicalBlockProvider, INetworkTagReceiver, ICrankShaftConnector {


    public VertexBuffer vertexBuffer;
    public MeshData mesh;
    public VertexBuffer vertexBuffer2;
    public MeshData mesh2;
    public VertexBuffer vertexBuffer3;
    public MeshData mesh3;
    public VertexBuffer myInputRendererBuffer;
    public VertexBuffer myHopperInputRendererBuffer;
    public int lastLight;

    ItemStack lastInputStackForRender = ItemStack.EMPTY;
    ResourceLocation inputStackTexture = ResourceLocation.withDefaultNamespace("textures/block/air");

    ItemStack lastHopperInputStackForRender = ItemStack.EMPTY;
    ResourceLocation hopperStackTexture = ResourceLocation.withDefaultNamespace("textures/block/air");


    ItemStack myMesh = ItemStack.EMPTY;
    ItemStack myInputs = ItemStack.EMPTY;
    ItemStack myHopperInputs = ItemStack.EMPTY;

    SieveRecipeManager.SieveRecipe currentRecipe = null;
    double currentProgress;
    double syncedCurrentRecipeTime;

    int ticksRemainingForForce = 0;
    double myFriction = 1;
    double myForce = 0;

    public AbstractMechanicalBlock myMechanicalBlock = new AbstractMechanicalBlock(0, this) {
        @Override
        public double getMaxStress() {
            return 100;
        }

        @Override
        public double getInertia(Direction face) {
            return 1;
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
    @Override
    public void onLoad() {
        super.onLoad();
        myMechanicalBlock.mechanicalOnload();
        if (level.isClientSide) {
            CompoundTag myOnloadTag = new CompoundTag();
            myOnloadTag.put("client_onLoad", new CompoundTag());
            PacketDistributor.sendToServer(PacketBlockEntity.getBlockEntityPacket(this, myOnloadTag));
        }
    }

    public EntitySieve(BlockPos pos, BlockState blockState) {
        super(ENTITY_SIEVE.get(), pos, blockState);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            RenderSystem.recordRenderCall(() -> {
                myInputRendererBuffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
                myHopperInputRendererBuffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
                vertexBuffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
                vertexBuffer2 = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
                vertexBuffer3 = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
                VertexBufferCleaner.register(this, vertexBuffer);
                VertexBufferCleaner.register(this, vertexBuffer2);
                VertexBufferCleaner.register(this, vertexBuffer3);
                VertexBufferCleaner.register(this, myHopperInputRendererBuffer);
                VertexBufferCleaner.register(this, myInputRendererBuffer);
            });
        }
    }

    void readUpdateTag(CompoundTag tag) {
        if (tag.contains("updateTag")) {
            CompoundTag info = tag.getCompound("updateTag");

            if (info.contains("mesh"))
                myMesh = ItemStack.parse(level.registryAccess(), info.getCompound("mesh")).get();
            else
                myMesh = ItemStack.EMPTY;

            if (info.contains("hopperInputs"))
                myHopperInputs = ItemStack.parse(level.registryAccess(), info.getCompound("hopperInputs")).get();
            else
                myHopperInputs = ItemStack.EMPTY;

            if (info.contains("inputs"))
                myInputs = ItemStack.parse(level.registryAccess(), info.getCompound("inputs")).get();
            else
                myInputs = ItemStack.EMPTY;

            currentProgress = info.getDouble("currentProgress");
            if (info.contains("timeRequired"))
                syncedCurrentRecipeTime = info.getDouble("timeRequired");
        }
    }

    CompoundTag getUpdateTag() {
        CompoundTag info = new CompoundTag();
        if (!myMesh.isEmpty()) {
            Tag meshTag = myMesh.save(level.registryAccess());
            info.put("mesh", meshTag);
        }
        if (!myInputs.isEmpty()) {
            Tag inputsTag = myInputs.save(level.registryAccess());
            info.put("inputs", inputsTag);
        }
        if (!myHopperInputs.isEmpty()) {
            Tag inputsTag = myHopperInputs.save(level.registryAccess());
            info.put("hopperInputs", inputsTag);
        }
        info.putDouble("currentProgress", currentProgress);
        if(currentRecipe != null)
            info.putDouble("timeRequired", currentRecipe.timeRequired);

        CompoundTag tag = new CompoundTag();
        tag.put("updateTag", info);
        return tag;
    }

    void broadcastUpdateAndSetChanged() {
        if (!level.isClientSide) {
            CompoundTag meshInfo = getUpdateTag();
            PacketDistributor.sendToPlayersTrackingChunk((ServerLevel) level, new ChunkPos(getBlockPos()), PacketBlockEntity.getBlockEntityPacket(this, meshInfo));
            setChanged();
        }
    }

    @Override
    public void readClient(CompoundTag tag) {
        myMechanicalBlock.mechanicalReadClient(tag);
        readUpdateTag(tag);
    }

    @Override
    public void readServer(CompoundTag tag, ServerPlayer p) {
        myMechanicalBlock.mechanicalReadServer(tag, p);
        if (tag.contains("client_onLoad")) {
            CompoundTag info = getUpdateTag();
            PacketDistributor.sendToPlayer(p, PacketBlockEntity.getBlockEntityPacket(this, info));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        myMechanicalBlock.mechanicalLoadAdditional(tag, registries);
        if (tag.contains("mesh")) {
            CompoundTag meshTag = tag.getCompound("mesh");
            myMesh = ItemStack.parse(registries, meshTag).get();
        }
        if (tag.contains("inputs")) {
            CompoundTag inputsTag = tag.getCompound("inputs");
            myInputs = ItemStack.parse(registries, inputsTag).get();
        }
        if (tag.contains("hopperInputs")) {
            CompoundTag hopperInputsTag = tag.getCompound("hopperInputs");
            myHopperInputs = ItemStack.parse(registries, hopperInputsTag).get();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        myMechanicalBlock.mechanicalSaveAdditional(tag, registries);
        if (!myMesh.isEmpty()) {
            Tag meshTag = myMesh.save(registries);
            tag.put("mesh", meshTag);
        }
        if (!myInputs.isEmpty()) {
            Tag inputsTag = myInputs.save(registries);
            tag.put("inputs", inputsTag);
        }
        if (!myHopperInputs.isEmpty()) {
            Tag hopperInputsTag = myHopperInputs.save(registries);
            tag.put("hopperInputs", hopperInputsTag);
        }
    }

    void removeMesh() {
        if (!myMesh.isEmpty()) {
            ItemEntity i = new ItemEntity(level, getBlockPos().getX(), getBlockPos().getY() + 1, getBlockPos().getZ(), myMesh);
            i.setDeltaMovement(0, 0.2, 0);
            level.addFreshEntity(i);
            myMesh = ItemStack.EMPTY;

            ItemEntity i2 = new ItemEntity(level, getBlockPos().getX(), getBlockPos().getY() + 1, getBlockPos().getZ(), myInputs);
            i2.setDeltaMovement(0, 0.2, 0);
            level.addFreshEntity(i2);
            myInputs = ItemStack.EMPTY;

            broadcastUpdateAndSetChanged();
        }
    }

    void removeHopperUpgrade() {
        if (getBlockState().getValue(BlockSieve.HOPPER_UPGRADE)) {
            ItemEntity i = new ItemEntity(level, getBlockPos().getX(), getBlockPos().getY() + 1, getBlockPos().getZ(), new ItemStack(SIEVE_HOPPER_UPGRADE.get(), 1));
            i.setDeltaMovement(0, 0.2, 0);
            level.addFreshEntity(i);
            if (level.getBlockState(getBlockPos()).getBlock() instanceof BlockSieve)
                level.setBlock(getBlockPos(), getBlockState().setValue(BlockSieve.HOPPER_UPGRADE, false), 3);

            ItemEntity i2 = new ItemEntity(level, getBlockPos().getX(), getBlockPos().getY() + 1, getBlockPos().getZ(), myHopperInputs);
            i2.setDeltaMovement(0, 0.2, 0);
            level.addFreshEntity(i2);
            myHopperInputs = ItemStack.EMPTY;

            broadcastUpdateAndSetChanged();
        }
    }

    SieveRecipeManager.SieveRecipe getRecipeForInputs(ItemStack inputs) {
        for (SieveRecipeManager.SieveRecipe i : SieveRecipeManager.INSTANCE.recipes) {
            if (ItemUtils.matches(i.requiredMesh, myMesh)) {
                if (ItemUtils.matches(i.inputItemId, inputs)) {
                    return i;
                }
            }
        }
        return null;
    }

    void completeRecipe() {
        if (currentRecipe != null) {
            for (RecipePartWithProbability item : currentRecipe.outputItems) {
                item.computeRandomAmount();
                int actual_num = item.getRandomAmount();
                ItemStack output = ItemUtils.getItemStackFromIdOrTag(item.id, actual_num, level.registryAccess());
                for (Direction i : Direction.values()) {
                    if (i == Direction.UP) continue;
                    IItemHandler inv = level.getCapability(Capabilities.ItemHandler.BLOCK, getBlockPos().relative(i), i.getOpposite());
                    if (inv != null) {
                        for (int j = 0; j < inv.getSlots(); j++) {
                            output = inv.insertItem(j, output, false);
                            if (output.isEmpty()) break;
                        }
                    }
                }
                if (!output.isEmpty()) {
                    ItemEntity ie = new ItemEntity(level, getBlockPos().getX(), getBlockPos().getY() + 1, getBlockPos().getZ(), output.copy());
                    level.addFreshEntity(ie);
                }
            }
            myInputs.shrink(1);
            broadcastUpdateAndSetChanged();
            currentRecipe = null;
        }
    }

    public boolean tryInsertInputs(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (myInputs.isEmpty()) {
            if (getRecipeForInputs(stack) != null) {
                myInputs = stack.copyWithCount(1);
                stack.shrink(1);
                broadcastUpdateAndSetChanged();
                return true;
            }
        } else {
            if (ItemStack.isSameItemSameComponents(stack, myInputs)) {
                int maxStackSize = Math.min(myInputs.getMaxStackSize(), Config.INSTANCE.Sieve_Inventory_Size);
                int toAdd = Math.min(maxStackSize - myInputs.getCount(), 1);
                myInputs.grow(toAdd);
                stack.shrink(toAdd);
                broadcastUpdateAndSetChanged();
                return true;
            }
        }
        return false;
    }

    public boolean tryInsertInputsToHopper(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (!getBlockState().getValue(BlockSieve.HOPPER_UPGRADE)) return false;
        if (myHopperInputs.isEmpty()) {
            if (getRecipeForInputs(stack) != null) {
                myHopperInputs = stack.copyWithCount(1);
                stack.shrink(1);
                broadcastUpdateAndSetChanged();
                return true;
            }
        } else {
            if (ItemStack.isSameItemSameComponents(stack, myHopperInputs)) {
                int maxStackSize = Math.min(myHopperInputs.getMaxStackSize(), Config.INSTANCE.Sieve_Inventory_Size_Hopper);
                int toAdd = Math.min(maxStackSize - myHopperInputs.getCount(), 1);
                myHopperInputs.grow(toAdd);
                stack.shrink(toAdd);
                broadcastUpdateAndSetChanged();
                return true;
            }
        }
        return false;
    }

    public InteractionResult use(Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        if (!player.isShiftKeyDown()) {
            if (player.getMainHandItem().getItem() instanceof IMesh) {
                // insert mesh
                removeMesh();
                myMesh = player.getMainHandItem().copyWithCount(1);
                player.getMainHandItem().shrink(1);
                broadcastUpdateAndSetChanged();
                return InteractionResult.SUCCESS;
            }
            if (player.getMainHandItem().getItem() instanceof ItemSieveUpgrade && !getBlockState().getValue(BlockSieve.HOPPER_UPGRADE)) {
                // add sieve hopper upgrade
                level.setBlock(getBlockPos(), getBlockState().setValue(BlockSieve.HOPPER_UPGRADE, true), 3);
                player.getMainHandItem().shrink(1);
            }
            else if (tryInsertInputsToHopper(player.getMainHandItem())) return InteractionResult.SUCCESS;
            else if (tryInsertInputsToHopper(player.getOffhandItem())) return InteractionResult.SUCCESS;
            else if (tryInsertInputs(player.getMainHandItem())) return InteractionResult.SUCCESS;
            else if (tryInsertInputs(player.getOffhandItem())) return InteractionResult.SUCCESS;
            else {
                if (tryAddManualWork()) {
                    player.causeFoodExhaustion(0.5f);
                }
                return InteractionResult.SUCCESS_NO_ITEM_USED;
            }
        } else {
            if (player.getMainHandItem().isEmpty()) {
                removeMesh();
                broadcastUpdateAndSetChanged();
                return InteractionResult.SUCCESS_NO_ITEM_USED;
            }
        }
        return InteractionResult.PASS;
    }

    public boolean tryAddManualWork() {
        if (ticksRemainingForForce < 5 && getMechanicalBlock(getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)) == null) {
            ticksRemainingForForce += 5;
            return true;
        }
        return false;
    }

    public void tick() {
        myMechanicalBlock.mechanicalTick();


        if (!level.isClientSide) {

            // manual click force
            if (ticksRemainingForForce > 0 && getMechanicalBlock(getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)) == null) {
                ticksRemainingForForce--;
                myForce = Config.INSTANCE.Sieve_Click_Force - Config.INSTANCE.Sieve_K * myMechanicalBlock.internalVelocity;
            } else {
                myForce = 0;
            }

            // drain from above inventory into hopper
            if (getBlockState().getValue(BlockSieve.HOPPER_UPGRADE)) {
                IItemHandler inventoryAbove = level.getCapability(Capabilities.ItemHandler.BLOCK, getBlockPos().relative(Direction.UP), Direction.DOWN);
                if (inventoryAbove != null) {
                    for (int j = 0; j < inventoryAbove.getSlots(); j++) {
                        ItemStack canExtract = inventoryAbove.extractItem(j, 1, true).copy();
                        if (tryInsertInputsToHopper(canExtract))
                            inventoryAbove.extractItem(j, 1, false);
                    }
                }
            }
            // drain from hopper to sieve
            if (!myHopperInputs.isEmpty()) {
                tryInsertInputs(myHopperInputs);
            }

            // advance recipe progress
            if (currentRecipe != null) {
                currentProgress += Math.abs((float) (Static.rad_to_degree(myMechanicalBlock.internalVelocity) / 360f / Static.TPS));
                if (currentProgress >= currentRecipe.timeRequired) {
                    completeRecipe();
                    currentProgress = 0;
                }
            }
            // begin new recipe
            else {
                if (!myInputs.isEmpty() && !myMesh.isEmpty()) {
                    currentRecipe = getRecipeForInputs(myInputs);
                    if (currentRecipe != null) {
                        broadcastUpdateAndSetChanged();
                    }
                }
            }

            // set resistance
            if(currentRecipe != null)
                myFriction = Config.INSTANCE.Sieve_Base_Resistance + currentRecipe.additionalResistance;
            else
                myFriction = Config.INSTANCE.Sieve_Base_Resistance;

        } else {
            if (!myInputs.isEmpty()) {
                currentProgress += Math.abs((float) (Static.rad_to_degree(myMechanicalBlock.internalVelocity) / 360f / Static.TPS));

                // spawn particles based on speed
                if (myInputs.getItem() instanceof BlockItem b) {
                    double dps = Math.abs(Static.rad_to_degree(myMechanicalBlock.internalVelocity));
                    int o = 100;
                    int n = (int) Math.min(7, dps / o);
                    if (level.random.nextFloat() * o < (int) dps % o) n += 1;
                    for (int i = 0; i < n; i++) { // Spawn multiple particles for better effect
                        double x = getBlockPos().getX() + 0.5 + (Math.random() - 0.5) * 0.5;
                        double y = getBlockPos().getY() + 0.5;
                        double z = getBlockPos().getZ() + 0.5 + (Math.random() - 0.5) * 0.5;

                        level.addParticle(
                                new DustParticleOptions(Vec3.fromRGB24(b.getBlock().defaultMapColor().col).toVector3f(), 0.4f),
                                x, y, z,
                                0.0, 0.0, 0.0 // Velocity: this shit does not work
                        );
                    }
                }
            }
        }
    }

    @Override
    public BlockEntity getBlockEntity() {
        return this;
    }

    @Override
    public AbstractMechanicalBlock getMechanicalBlock(Direction side) {
        BlockState myState = getBlockState();
        Direction facing = myState.getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (side == facing) {
            BlockEntity t = level.getBlockEntity(getBlockPos().relative(side));
            if (t instanceof EntityCrankShaftBase cs && cs.myType == CrankShaftType.SMALL) {
                if (cs.getBlockState().getValue(BlockCrankShaftBase.ROTATION_AXIS) != facing.getAxis()) {
                    return myMechanicalBlock;
                }
            }
        }
        return null;
    }

    public static <T extends BlockEntity> void tick(Level level, BlockPos blockPos, BlockState blockState, T t) {
        ((EntitySieve) t).tick();
    }
}
