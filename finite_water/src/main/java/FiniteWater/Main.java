package FiniteWater;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.CreateFluidSourceEvent;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashSet;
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

    public static boolean isWaterInfinite(Level level, BlockPos pos, boolean allowHorizontalScan) {
        // Fast path: the position itself is in an infinite water biome
        if (isWaterInfinite(level, pos))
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

            if (isWaterInfinite(level, next))
                return true;

            for (Direction direction : HORIZONTAL_DIRECTIONS) {
                BlockPos neighbor = next.relative(direction);
                if (!scanned.contains(neighbor))
                    toScan.add(neighbor);
            }
        }
        return false;
    }

    public static boolean isWaterInfinite(Level level, BlockPos pos) {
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
        if (e.getFluidState().getType().isSame(Fluids.WATER)) {
            if (!isWaterInfinite(e.getLevel(), e.getPos(), true)) {
                e.setCanConvert(false);
            }
        }
    }
}