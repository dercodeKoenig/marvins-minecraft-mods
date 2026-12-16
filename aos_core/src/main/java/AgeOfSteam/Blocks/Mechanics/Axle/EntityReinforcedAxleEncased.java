package AgeOfSteam.Blocks.Mechanics.Axle;

import AgeOfSteam.Config.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import static AgeOfSteam.Registry.ENTITY_REINFORCED_AXLE;
import static AgeOfSteam.Registry.ENTITY_REINFORCED_AXLE_ENCASED;
import static AgeOfSteam.Static.WOODEN_SOUNDS;

public class EntityReinforcedAxleEncased extends EntityAxleBase {

    public EntityReinforcedAxleEncased(BlockPos pos, BlockState blockState) {
        super(ENTITY_REINFORCED_AXLE_ENCASED.get(), pos, blockState);
        super.myInertia = Config.INSTANCE.reinforced_axle_inertia;
        super.myFriction = Config.INSTANCE.reinforced_axle_friction;
        super.maxStress = Config.INSTANCE.reinforced_axle_max_stress;
    }

    public void tick() {
        super.tick();
        if (level.random.nextFloat() < 0.0005 * Math.abs(myMechanicalBlock.internalVelocity)) {
            int randomIndex = level.random.nextInt(WOODEN_SOUNDS.length);
            SoundEvent randomEvent = WOODEN_SOUNDS[randomIndex];
            level.playSound(null, getBlockPos(), randomEvent,
                    SoundSource.BLOCKS, 0.005f * (float) Math.abs(myMechanicalBlock.internalVelocity), 1.0f);  //
        }
    }
}
