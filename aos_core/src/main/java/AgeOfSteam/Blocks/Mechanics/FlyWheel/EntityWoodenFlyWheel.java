package AgeOfSteam.Blocks.Mechanics.FlyWheel;

import AgeOfSteam.Blocks.Mechanics.Axle.EntityAxleBase;
import AgeOfSteam.Blocks.Mechanics.Axle.EntityWoodenAxle;
import AgeOfSteam.Config.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import static AgeOfSteam.Registry.ENTITY_WOODEN_FLYWHEEL;
import static AgeOfSteam.Static.WOODEN_SOUNDS;

public class EntityWoodenFlyWheel extends EntityAxleBase {

    public EntityWoodenFlyWheel(BlockPos pos, BlockState blockState) {
        super(ENTITY_WOODEN_FLYWHEEL.get(), pos, blockState);
        myInertia = Config.INSTANCE.wooden_flywheel_inertia;
        myFriction = Config.INSTANCE.wooden_flywheel_friction;
        maxStress = Config.INSTANCE.wooden_flywheel_max_stress;
    }

    public void tick(){
        super.tick();
        if(level.random.nextFloat() < 0.0005*Math.abs(myMechanicalBlock.internalVelocity)) {
            int randomIndex = level.random.nextInt(WOODEN_SOUNDS.length);
            SoundEvent randomEvent = WOODEN_SOUNDS[randomIndex];
            level.playSound(null, getBlockPos(), randomEvent,
                    SoundSource.BLOCKS, 0.005f*(float)Math.abs(myMechanicalBlock.internalVelocity), 1.0f);  //
        }
    }
}