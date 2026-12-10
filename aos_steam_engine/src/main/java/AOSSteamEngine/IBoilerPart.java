package AOSSteamEngine;

import AOSSteamEngine.Blocks.BoilerTank;
import AOSSteamEngine.Blocks.IBoilerTankBlock;
import AOSSteamEngine.Blocks.IFireBoxBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.BlockHitResult;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;

public interface IBoilerPart {

    int maxW = 3;
    int maxH = 3;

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

    default InteractionResult interactMaster(Player player, BlockHitResult hitResult) {
        return InteractionResult.PASS;
    }

    default InteractionResult interact(Player player, BlockHitResult hitResult) {
        if (getMasterPos() != null) {
            if (getBlockEntity().getLevel().getBlockEntity(getMasterPos()) instanceof IBoilerPart master) {
                return master.interactMaster(player, hitResult);
            }
        }
        return InteractionResult.PASS;
    }

    default boolean isMaster() {
        return getBlockEntity().getBlockPos().equals(getMasterPos());
    }

    default void ensureLoaded(Level l, BlockPos p) {
        ChunkPos cp = new ChunkPos(p);
        l.getChunk(cp.x, cp.z, ChunkStatus.FULL, true);
    }

    default boolean isValidFireboxBottom(Level l, BlockPos p) {
        return l.getBlockState(p).getBlock() instanceof IFireBoxBlock &&
                l.getBlockState(p.above()).getBlock() instanceof IBoilerTankBlock;
    }

    default void reScan() {
        BlockEntity e = getBlockEntity();
        BlockPos p = e.getBlockPos();
        Level l = e.getLevel();

        if (e.getLevel().isClientSide)
            return;

        // scan only as firebox
        if (e.getBlockState().getBlock() instanceof IFireBoxBlock) {
            List<BlockPos> connectedParts = resetConnectedParts(l, p);
            int xMin = p.getX();
            int xMax = p.getX();
            int zMin = p.getZ();
            int zMax = p.getZ();
            for (BlockPos i : connectedParts) {
                xMin = Math.min(i.getX(), xMin);
                xMax = Math.max(i.getX(), xMax);
                zMin = Math.min(i.getZ(), zMin);
                zMax = Math.max(i.getZ(), zMax);
                if (xMax - xMin >= maxW) return;
                if (zMax - zMin >= maxW) return;
            }

            boolean allValid = true;

            for (int px = xMin; px <= xMax; px++) {
                for (int pz = zMin; pz <= zMax; pz++) {
                    BlockPos p1 = new BlockPos(px, p.getY(), pz);
                    ensureLoaded(l, p1);
                    // must be valid boiler setup
                    if (!isValidFireboxBottom(l, p1))
                        allValid = false;
                    // must be compatible with master boiler
                    if (!IFireBoxBlock.canJoin(l, p, p1))
                        allValid = false;
                }
            }

            if (allValid) {
                LinkedList<BlockPos> children = new LinkedList<>();
                int allowedHeight = maxH + Math.min(xMax - xMin, zMax - zMin);
                for (int x = xMin; x <= xMax; x++) {
                    for (int z = zMin; z <= zMax; z++) {
                        for (int y = p.getY(); y <= p.getY() + allowedHeight; y++) {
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
