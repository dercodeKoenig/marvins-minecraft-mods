package AOSQuarry.BlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class EntityLandmark extends BlockEntity {

    /** game time at which the beams were last activated; Long.MIN_VALUE = never activated */
    public long beamActivationGameTime = Long.MIN_VALUE;

    public EntityLandmark(BlockPos pos, BlockState state) {
        super(AOSQuarry.Registry.ENTITY_LANDMARK.get(), pos, state);
    }

    public void activateBeams() {
        this.beamActivationGameTime = level.getGameTime();
    }
}