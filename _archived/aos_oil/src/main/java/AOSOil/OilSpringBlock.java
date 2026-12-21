package AOSOil;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

/**
 * Placeholder block for oil spring world generation.
 * <p>
 * The oil spring feature places this block on the surface (on land only) and schedules
 * a tick for it. On that scheduled tick ({@link #tick}) the block expands into the full
 * oil formation (underground chamber + column + surface lake) and replaces itself with
 * oil, so the placeholder only exists for a single tick. No block entity is needed:
 * scheduled block ticks are persisted with the chunk, so the spring can never be
 * stranded by a chunk unload.
 */
public class OilSpringBlock extends Block {

    /** the oil chamber spans these y levels (dimension independent, by design) */
    private static final int CHAMBER_MIN_Y = -20;
    private static final int CHAMBER_MAX_Y = 20;
    /** horizontal chamber radius range (inclusive), chosen randomly per spring */
    private static final int CHAMBER_RADIUS_MIN = 16;
    private static final int CHAMBER_RADIUS_MAX = 32;
    /** extra blocks scanned around the chamber so the noise deformed boundary is never clipped */
    private static final int SCAN_MARGIN = 6;
    /** how much the smooth noise deforms the chamber boundary (fraction of the radius / y offset) */
    private static final double NOISE_RADIUS_STRETCH = 0.3;
    private static final double NOISE_Y_WOBBLE = 4.0;

    public OilSpringBlock() {
        super(Properties.of().noOcclusion().destroyTime(1.0F).noLootTable());
    }

    /**
     * Scheduled tick handler: expands this placeholder into the oil formation and
     * replaces itself with oil. Called once per scheduled tick (the feature schedules
     * it when the block is placed); after the replacement the block is oil, so no
     * further tick fires for it.
     */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Fluid oilFluid = Registry.getOilFluid();
        BlockState oilState = oilFluid.defaultFluidState().createLegacyBlock();

        int cx = pos.getX();
        int cz = pos.getZ();
        int radius = CHAMBER_RADIUS_MIN + random.nextInt(CHAMBER_RADIUS_MAX - CHAMBER_RADIUS_MIN + 1);

        // ---- 1. underground chamber: noise deformed cylinder spanning CHAMBER_MIN_Y..CHAMBER_MAX_Y ----
        // Everything except bedrock inside the deformed boundary becomes oil, so the chamber is
        // one solid connected body (the smooth, low frequency noise keeps the boundary continuous).
        for (int y = CHAMBER_MIN_Y - SCAN_MARGIN; y <= CHAMBER_MAX_Y + SCAN_MARGIN; y++) {
            for (int x = cx - radius - SCAN_MARGIN; x <= cx + radius + SCAN_MARGIN; x++) {
                for (int z = cz - radius - SCAN_MARGIN; z <= cz + radius + SCAN_MARGIN; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (level.getBlockState(p).is(Blocks.BEDROCK))
                        continue;

                    double dx = x - cx;
                    double dz = z - cz;
                    double horizontal = Math.sqrt(dx * dx + dz * dz);

                    double n = smoothNoise(x, y, z);
                    double radiusAtY = radius * (1.0 + NOISE_RADIUS_STRETCH * n);
                    double topAtXZ = CHAMBER_MAX_Y + NOISE_Y_WOBBLE * n;
                    double bottomAtXZ = CHAMBER_MIN_Y + NOISE_Y_WOBBLE * n;

                    if (horizontal < radiusAtY && y >= bottomAtXZ && y <= topAtXZ) {
                        level.setBlock(p, oilState, 2);
                    }
                }
            }
        }

        // ---- 2. surface level at the spring ----
        int surfaceY = Utils.findSurfaceY(level, cx, cz);

        // ---- 3. 1 block wide oil column from the chamber up to the surface ----
        if (surfaceY > CHAMBER_MAX_Y) {
            for (int y = CHAMBER_MAX_Y; y <= surfaceY+5; y++) {
                level.setBlock(new BlockPos(cx, y, cz), oilState, 2);
            }
        }

        // ---- 4. small oil lake on the surface around the spring ----
        if (surfaceY != Integer.MIN_VALUE) {
            int lakeRadius = 2 + random.nextInt(3); // 2-4
            for (int dx = -lakeRadius; dx <= lakeRadius; dx++) {
                for (int dz = -lakeRadius; dz <= lakeRadius; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > lakeRadius + 0.5)
                        continue;
                    int sy = Utils.findSurfaceY(level, cx + dx, cz + dz);
                    if (sy != Integer.MIN_VALUE) {
                        level.setBlock(new BlockPos(cx + dx, sy, cz + dz), oilState, 2);
                    }
                }
            }
        }

        // ---- 5. guarantee: this placeholder block becomes oil (never left behind) ----
        level.setBlock(pos, oilState, 2);
    }

    /**
     * Smooth multi octave sine noise in [-1, 1]. Low frequency so the chamber
     * boundary stays continuous (single connected cavity, no holes).
     */
    private static double smoothNoise(double x, double y, double z) {
        double a = Math.sin(x * 0.13 + y * 0.07) * Math.cos(z * 0.11 + x * 0.05);
        double b = Math.sin(y * 0.17 + z * 0.09) * Math.cos(x * 0.06 + y * 0.04);
        double c = Math.sin(z * 0.15 + x * 0.10) * Math.cos(y * 0.05 + z * 0.08);
        return (a + b + c) / 3.0;
    }
}