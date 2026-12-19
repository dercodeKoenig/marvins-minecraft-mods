package FiniteWater;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.CreateFluidSourceEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Mod("finite_water")
public class Main {

    /**
     * Max amount of water positions scanned horizontally when looking for a nearby infinite water biome.
     */
    public static final int MAX_SCAN_POSITIONS = 100;
    private static final Direction[] HORIZONTAL_DIRECTIONS = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    public Main(IEventBus modEventBus, ModContainer modContaine) throws IOException {
        NeoForge.EVENT_BUS.addListener(this::onSourceCreate);
    }

    /**
     * Convenience overload: checks with horizontal scanning enabled.
     * See {@link #isWaterInfinite(Level, BlockPos, boolean)}.
     */
    public static boolean isWaterInfinite(Level level, BlockPos pos) {
        return isWaterInfinite(level, pos, true);
    }

    /**
     * Public API for other mods: checks whether the water at the given position is "infinite".
     * <p>
     * A position is infinite when its biome is configured as an infinite water biome (see
     * {@link Config#isBlackList}). If the position itself is not in such a biome and
     * allowHorizontalScan is true, this method scans up to {@link #MAX_SCAN_POSITIONS}
     * horizontally connected water positions and returns true if any of them is in an
     * infinite water biome. This makes e.g. a short channel dug from a river into a
     * non-river biome eligible for infinite water behavior.
     * <p>
     * Mods that run their own water scanner (e.g. the fluid pump) should pass
     * allowHorizontalScan = false and only use the direct biome check, because their
     * own scanning will eventually discover an infinite water biome anyway and the
     * horizontal scan would be wasted/expensive compute on top.
     * <p>
     * Note: a Level is required because biome lookup needs world access; a BlockPos alone
     * carries no world reference.
     *
     * @param level              the level the position is in
     * @param pos                the position to check
     * @param allowHorizontalScan if true, scan nearby horizontally connected water positions
     *                            for an infinite water biome (capped at {@link #MAX_SCAN_POSITIONS})
     * @return true if the water at pos (or a nearby connected water position) is infinite
     */
    public static boolean isWaterInfinite(Level level, BlockPos pos, boolean allowHorizontalScan) {
        // Fast path: the position itself is in an infinite water biome
        if (isInfiniteWaterBiome(level, pos))
            return true;
        if (!allowHorizontalScan)
            return false;

        // Scan horizontally connected water positions, capped at MAX_SCAN_POSITIONS,
        // looking for an infinite water biome nearby (e.g. a river next door)
        ArrayDeque<BlockPos> toScan = new ArrayDeque<>();
        Set<BlockPos> scanned = new HashSet<>();
        toScan.add(pos);
        int scannedCount = 0;

        while (!toScan.isEmpty() && scannedCount < MAX_SCAN_POSITIONS) {
            BlockPos next = toScan.poll();
            if (!scanned.add(next))
                continue;
            scannedCount++;

            BlockState state = level.getBlockState(next);
            // only traverse positions that actually contain water
            if (!state.getFluidState().getType().isSame(Fluids.WATER))
                continue;

            if (isInfiniteWaterBiome(level, next))
                return true;

            for (Direction direction : HORIZONTAL_DIRECTIONS) {
                BlockPos neighbor = next.relative(direction);
                if (!scanned.contains(neighbor))
                    toScan.add(neighbor);
            }
        }
        return false;
    }

    /**
     * Checks whether the biome at the given position is configured as an infinite water biome,
     * respecting the blacklist setting of the config.
     */
    public static boolean isInfiniteWaterBiome(Level level, BlockPos pos) {
        Holder<Biome> h = level.getBiome(pos);
        ResourceLocation id = level.registryAccess().registryOrThrow(Registries.BIOME).getKey(h.value());
        if (id == null)
            return false;
        String idString = id.toString();
        if (Config.INSTANCE.biomes.contains(idString)) {
            return !Config.INSTANCE.isBlackList;
        } else {
            return Config.INSTANCE.isBlackList;
        }
    }

    private void onSourceCreate(CreateFluidSourceEvent e) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            if (e.getFluidState().getType().isSame(Fluids.WATER)) {
                Holder<Biome> h = e.getLevel().getBiome(e.getPos());
                ResourceLocation id = server.registryAccess().registryOrThrow(Registries.BIOME).getKey(h.value());
                String idString = id.toString();

                if (Config.INSTANCE.biomes.contains(idString)) {
                    if (Config.INSTANCE.isBlackList) {
                        e.setCanConvert(false);
                    }
                } else {
                    if (!Config.INSTANCE.isBlackList) {
                        e.setCanConvert(false);
                    }
                }
            }
        }
    }
}