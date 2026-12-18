package AOSQuarry;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;

public class BoxBlockScanner {
    ArrayList<BlockPos> positions;
    int index;

    public BoxBlockScanner(ArrayList<BlockPos> positions) {
        this.positions = positions;
        reset();
    }

    public void reset() {
        index = 0;
    }

    public BlockPos next() {
        if(positions.isEmpty())return null;
        BlockPos p = positions.get(index);
        index++;
        if (index >= positions.size())
            reset();
        return p;
    }
}
