package BetterResearchStation;

import BetterResearchStation.BlockEntities.EntityResearchStation;
import BetterResearchStation.BlockEntities.EntityStationBase;
import BetterResearchStation.NpcGoals.*;
import BetterResearchStation.Utils.NpcUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ResearcherNPC extends PathfinderMob {

    public static EntityDataAccessor<Boolean> READING_BOOK = SynchedEntityData.defineId(ResearcherNPC.class, EntityDataSerializers.BOOLEAN);
    public static EntityDataAccessor<Boolean> SITTING = SynchedEntityData.defineId(ResearcherNPC.class, EntityDataSerializers.BOOLEAN);
    public int regenerateOneAfterTicks = 20 * 10;
    public double hunger = 10;
    public BlockPos homePosition;
    public int ticksSinceLastRegen = 0;

    public ReadBookGoal sharedReadBookGoal;
    public UseSpyglassGoal sharedUseSpyglassGoal;
    public ItemStack inventory = ItemStack.EMPTY;

    public ResearcherNPC(EntityType<ResearcherNPC> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
        this.setCanPickUpLoot(false);
        this.noCulling = true;

        this.setLeftHanded(getRandom().nextFloat() < 0.5F);

        super.getNavigation().getNodeEvaluator().setCanOpenDoors(true);
        super.getNavigation().getNodeEvaluator().setCanPassDoors(true);
        super.getNavigation().getNodeEvaluator().setCanFloat(true);

        setCustomName(Component.literal("Researcher"));
        setCustomNameVisible(true);
        getNavigation().setMaxVisitedNodesMultiplier(8);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes() // Base attributes for mobs
                .add(Attributes.MAX_HEALTH, 20.0D) // Default health
                .add(Attributes.MOVEMENT_SPEED, 0.25D) // Default movement speed
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.LUCK)
                .add(Attributes.BLOCK_BREAK_SPEED);
    }

    @Override
    public void checkDespawn() {
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(READING_BOOK, false);
        builder.define(SITTING, false);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        updateHomePosition();
    }

    @Override
    protected void registerGoals() {

        List<WrappedGoal> activeGoals = new ArrayList<>(goalSelector.getAvailableGoals());
        for (WrappedGoal i : activeGoals) {
            if (i.isRunning())
                i.stop();
        }
        goalSelector.getAvailableGoals().clear();

        int priority = 0;

        goalSelector.addGoal(priority++, new FloatGoal(this));
        goalSelector.addGoal(priority++, new OpenDoorGoal(this, true));

        // main goals
        goalSelector.addGoal(priority++, new EatGoal(this)); // get & eat food
        goalSelector.addGoal(priority++, new CraftingGoal(this)); // perform crafting
        goalSelector.addGoal(priority++, new ResearchGoal(this)); // perform research
        goalSelector.addGoal(priority++, new ReturnHomeGoal(this)); // keep close to current station
        goalSelector.addGoal(priority++, new DumpInventoryGoal(this)); // if crafting goal left inventory not empty, empty it. ( this will take the inventory item to hand on canUse )

        // idle goals
        sharedReadBookGoal = new ReadBookGoal(this);
        goalSelector.addGoal(priority++, sharedReadBookGoal);
        sharedUseSpyglassGoal = new UseSpyglassGoal(this);
        goalSelector.addGoal(priority++, sharedUseSpyglassGoal);

        // default goals
        goalSelector.addGoal(priority++, new RandomStrollGoal(this, 0.8, 120, false));
        goalSelector.addGoal(priority++, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(priority++, new RandomLookAroundGoal(this));
    }

    public boolean assignToFreeStation(boolean requiresWork) {
        Set<BlockPos> stations = EntityStationBase.knownStations.getOrDefault(level(), new HashSet<>());
        for (BlockPos p : NpcUtils.sortBlockPosByDistanceToVec(stations, position())) {
            if (getOnPos().distManhattan(p) > 128)
                break;
            if ((level().getBlockEntity(p) instanceof EntityStationBase otherStation)) {
                if (requiresWork && !otherStation.hasWorkForNpc())
                    continue;
                if (otherStation.currentWorkerUUID != null)
                    continue;
                otherStation.setCurrentWorker(getUUID());
                homePosition = p;
                return true;
            }
        }
        return false;
    }

    public void updateHomePosition() {
        // when no work at current station, try find one with work and assign self there
        if (homePosition == null || (level().getBlockEntity(homePosition) instanceof EntityStationBase stationBase && !stationBase.hasWorkForNpc())) {
            assignToFreeStation(true);
        }

        // when no home station still, search for one and assign self to use as home position
        if (homePosition == null) {
            assignToFreeStation(false);
        }
    }

    @Override
    public void tick() {

        super.tick();
        if (!level().isClientSide) {

            if (super.isDeadOrDying()) return;

            // keep assigned to station so it doesnt run away and return home goal works
            if (homePosition != null && level().getGameTime() % 23 == 0) {
                if ((level().getBlockEntity(homePosition) instanceof EntityStationBase stationBase)) {
                    if (stationBase.currentWorkerUUID != null && !stationBase.currentWorkerUUID.equals(getUUID()))
                        // other worker works here
                        homePosition = null;
                    else
                        // reset timeout
                        stationBase.setCurrentWorker(getUUID());
                }else{
                    // chunk not loaded or station destroyed
                    homePosition = null;
                }
            }
            // find new home position (runs rarely to not make lag)
            if(Math.random() < 0.005){
                updateHomePosition();
            }

            // regen health & consume hunger
            if (ticksSinceLastRegen < regenerateOneAfterTicks) {
                ticksSinceLastRegen++;
            } else {
                if (getHealth() + 0.1 < getAttributeValue(Attributes.MAX_HEALTH)) {
                    if (hunger > 5) {
                        setHealth((float) Math.min(getHealth() + 0.5f, getAttributeValue(Attributes.MAX_HEALTH)));
                        ticksSinceLastRegen = 0;
                        hunger -= 0.5;
                    }
                }
            }
            hunger -= 0.0002;
            hunger = Math.max(0, hunger);
            if (hunger < 0.1) {
                this.discard(); // despawn, researcher left cause he had no food!
                for (Player player : level().players()) {
                    if (player.position().distanceTo(getOnPos().getCenter()) < 64) {
                        player.sendSystemMessage(Component.literal("A nearby researcher quit because he was hungry. Ensure to keep food around for your researcher to eat"));
                    }
                }
            }
        }

        this.updateSwingTime(); //wtf do i need to call this myself??
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide) {
            if (source.getEntity() instanceof LivingEntity) {

            }
        }
        return super.hurt(source, amount);
    }


    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        Block.popResource(level, getOnPos().above(), inventory.copy());
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                // avoid body rotation due to small head tilts while reading book
                if (ResearcherNPC.this.getEntityData().get(ResearcherNPC.READING_BOOK)) {
                    ResearcherNPC.this.yBodyRot = Mth.rotateIfNecessary(ResearcherNPC.this.yBodyRot, ResearcherNPC.this.yHeadRot, 20f);
                    return;
                }
                super.clientTick();
            }
        };
    }

    @Override
    public ItemStack eat(Level level, ItemStack food, FoodProperties foodProperties) {
        hunger += foodProperties.nutrition();
        return super.eat(level, food, foodProperties);
    }

    @Override
    public int getMaxFallDistance() { // makes fighters not jump from >3 block tall walls down to attack a target
        return 3;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putDouble("hunger", hunger);
        if(!inventory.isEmpty())
            inventory.save(level().registryAccess(),new CompoundTag());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("hunger")) {
            hunger = compound.getDouble("hunger");
        }
        if (compound.contains("inventory")) {
            inventory = ItemStack.parse(level().registryAccess(), compound.get("inventory")).get();
        }
    }

    public void angryParticles() {
        ((ServerLevel) level()).sendParticles(
                ParticleTypes.ANGRY_VILLAGER,
                getX(),
                getEyeY() + 0.5,
                getZ(),
                3,      // particle count
                0.2,    // x spread
                0.1,    // y spread
                0.2,    // z spread
                0.0     // speed
        );
    }

    public boolean moveTo(BlockPos pos, int distance, float speed) {
        if (getNavigation().getTargetPos() != pos) {
            getNavigation().moveTo(pos.getCenter().x, pos.getCenter().y, pos.getCenter().z, distance, speed);
        }
        return getNavigation().isDone();
    }

    public EntityStationBase getStation() {
        if (homePosition == null) return null;
        if (!(level().getBlockEntity(homePosition) instanceof EntityStationBase station))
            return null;
        return station;
    }

    public enum Action {
        COLLECT_MATERIALS,
        USE_CRAFTING_TABLE,
        READ_BOOK,
        SIT_ANGRY,
        USE_SPYGLASS,
        FINALIZE
    }
}
