package AOSSteamEngine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;

public interface IBoilerPart {

    static int maxW = 3;
    static int maxH = 5;

    static LinkedList<BlockPos> resetConnectedParts(Level l, BlockPos p) {
        if (l.isClientSide) return new LinkedList<>();
        LinkedList<BlockPos> cleared = new LinkedList<>();
        LinkedList<BlockPos> queue = new LinkedList<>();
        HashSet<BlockPos> worked = new HashSet<>();
        queue.add(p);
        while (!queue.isEmpty()) {
            BlockPos next = queue.removeFirst();
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        BlockPos other = next.offset(x, y, z);
                        if (worked.contains(other))
                            continue;
                        BlockEntity e = l.getBlockEntity(other);
                        if (e instanceof IBoilerPart part) {
                            part.setMasterPos(null);
                            cleared.add(other);
                            queue.add(other);
                            worked.add(other);
                        }
                    }
                }
            }
        }
        return cleared;
    }

    BlockEntity getBlockEntity();

    @Nullable
    BlockPos getMasterPos();

    void setMasterPos(@Nullable BlockPos pos);

    void onStructureComplete(List<BlockPos> children);

    default void ensureLoaded(Level l, BlockPos p) {
        ChunkPos cp = new ChunkPos(p);
        l.getChunk(cp.x, cp.z, ChunkStatus.FULL, true);
    }

    default boolean isValidFirebox(Level l, BlockPos p) {
        return l.getBlockState(p).getBlock() instanceof IFireBoxBlock &&
                l.getBlockState(p.above()).getBlock() instanceof IBoilerTankBlock;
    }

    default void reScan() {
        BlockEntity e = getBlockEntity();
        BlockPos p = e.getBlockPos();
        Level l = e.getLevel();

        if (e.getLevel().isClientSide)
            return;

        // if boiler tank, scan down until first firebox and tell it to rescan
        if (e.getBlockState().getBlock() instanceof IBoilerTankBlock) {
            for (int y = 1; y <= maxH; y++) {
                BlockPos below = p.relative(Direction.DOWN, y);
                BlockState belowState = l.getBlockState(below);
                if (belowState.getBlock() instanceof IFireBoxBlock) {
                    BlockEntity belowEntity = l.getBlockEntity(below);
                    if (belowEntity instanceof IBoilerPart boiler) {
                        boiler.reScan();
                        return;
                    }
                }
            }
        }

        List<BlockPos> connectedParts = resetConnectedParts(l, p);

        // scan as firebox
        if (e.getBlockState().getBlock() instanceof IFireBoxBlock) {
            int xMin = p.getX();
            int xMax = p.getX();
            int zMin = p.getZ();
            int zMax = p.getZ();
            for (BlockPos i : connectedParts) {
                xMin = Math.min(i.getX(), xMin);
                xMax = Math.max(i.getX(), xMax);
                zMin = Math.min(i.getZ(), zMin);
                zMax = Math.max(i.getZ(), zMax);
                if(xMax - xMin >= maxW)return;
                if(zMax - zMin >= maxW)return;
            }

            boolean allValid = true;

            for (int px = xMin; px <= xMax; px++) {
                for (int pz = zMin; pz <= zMax; pz++) {
                    BlockPos p1 = new BlockPos(px, p.getY(), pz);
                    ensureLoaded(l, p1);
                    // must be valid boiler setup
                    if (!isValidFirebox(l, p1))
                        allValid = false;
                    // must be compatible with master boiler
                    if (!IFireBoxBlock.canJoin(l, p, p1))
                        allValid = false;
                }
            }

            if (allValid) {
                LinkedList<BlockPos> children = new LinkedList<>();
                for (int x = xMin; x <= xMax; x++) {
                    for (int z = zMin; z <= zMax; z++) {
                        for (int y = p.getY(); y <= p.getY() + maxH; y++) {
                            BlockPos otherPos = new BlockPos(x, y, z);
                            ensureLoaded(l, otherPos);
                            BlockState otherState = l.getBlockState(otherPos);
                            if (otherPos.getY() != p.getY()) {
                                if (!(otherState.getBlock() instanceof BoilerTank))
                                    break;
                            }
                            IBoilerPart otherPart = (IBoilerPart) l.getBlockEntity(otherPos);
                            otherPart.setMasterPos(p);
                            children.add(otherPos);
                        }
                    }
                }
                onStructureComplete(children);
            }
        }
    }
}
