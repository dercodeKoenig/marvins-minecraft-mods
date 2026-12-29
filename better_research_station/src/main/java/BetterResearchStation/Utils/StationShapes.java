package BetterResearchStation.Utils;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class StationShapes {
    // Main block = left half, ghost = right half. Indexed by Direction.get2DDataValue()
    public static final VoxelShape[] MAIN = rotations(new double[][] {
            {0, 12, 0, 16, 16, 16},   // tabletop
            {0, 16, 0, 16, 25, 3},    // back wall
            {3, 2, 1, 16, 12, 15},    // cabinet
            {0, 0, 0, 3, 12, 3},      // back leg
            {0, 0, 13, 3, 12, 16},    // front leg
    });

    public static final VoxelShape[] GHOST = rotations(new double[][] {
            {0, 12, 0, 16, 16, 16},   // tabletop
            {0, 16, 0, 16, 25, 3},    // back wall
            {0, 2, 1, 15, 4, 15},     // bottom board
            {13, 0, 0, 16, 12, 3},    // back leg
            {13, 0, 13, 16, 12, 16},  // front leg
    });

    private static VoxelShape[] rotations(double[][] boxes) {
        VoxelShape[] result = new VoxelShape[4];
        for (int turns = 0; turns < 4; turns++) {
            VoxelShape shape = Shapes.empty();
            for (double[] b : boxes) {
                double x1 = b[0], z1 = b[2], x2 = b[3], z2 = b[5];
                for (int i = 0; i < turns; i++) {   // 90 degrees clockwise
                    double nx1 = 16 - z2, nz1 = x1, nx2 = 16 - z1, nz2 = x2;
                    x1 = nx1; z1 = nz1; x2 = nx2; z2 = nz2;
                }
                shape = Shapes.or(shape, Block.box(x1, b[1], z1, x2, b[4], z2));
            }
            result[turns] = shape;
        }
        return result;
    }
}
