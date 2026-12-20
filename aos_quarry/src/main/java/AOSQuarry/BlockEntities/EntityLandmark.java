package AOSQuarry.BlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block entity of the landmark block. It holds no persistent data; it only stores
 * the game time at which the alignment beams were last activated so that the
 * client side block entity renderer ({@link AOSQuarry.Render.RenderLandmark})
 * can draw the beams for a fixed duration after a click. Nothing is synced.
 */
public class EntityLandmark extends BlockEntity {

    /** game time at which the beams were last activated; Long.MIN_VALUE = never activated */
    public long beamActivationGameTime = Long.MIN_VALUE;

    public EntityLandmark(BlockPos pos, BlockState state) {
        super(AOSQuarry.Registry.ENTITY_LANDMARK.get(), pos, state);
    }

    /** called when the landmark is clicked: stores the current game time so the renderer shows the beams for a fixed duration */
    public void activateBeams() {
        this.beamActivationGameTime = level.getGameTime();
    }
}