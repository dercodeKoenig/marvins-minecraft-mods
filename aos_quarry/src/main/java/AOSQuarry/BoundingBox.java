package AOSQuarry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class BoundingBox {
    private int xMin;
    private int yMin;
    private int zMin;
    private int xMax;
    private int yMax;
    private int zMax;
    private boolean created;

    public void set(int x1, int y1, int z1, int x2, int y2, int z2) {
        this.xMin = Math.min(x1, x2);
        this.yMin = Math.min(y1, y2);
        this.zMin = Math.min(z1, z2);
        this.xMax = Math.max(x1, x2);
        this.yMax = Math.max(y1, y2);
        this.zMax = Math.max(z1, z2);
        this.created = true;
    }

    public void clear() {
        this.xMin = this.yMin = this.zMin = 0;
        this.xMax = this.yMax = this.zMax = 0;
        this.created = false;
    }

    public ArrayList<BlockPos> allPositions(boolean includeEdge) {
        LinkedList<BlockPos> list = new LinkedList<>();
        for (int x = xMin; x <= xMax; x++) {
            if (!includeEdge && (x == xMax || x == xMin))
                continue;
            for (int y = yMin; y <= yMax; y++) {
                if (!includeEdge && (y == yMax || y == yMin))
                    continue;
                for (int z = zMin; z <= zMax; z++) {
                    if (!includeEdge && (z == zMax || z == zMin))
                        continue;
                    list.add(new BlockPos(x, y, z));
                }
            }
        }
        return new ArrayList<>(list);
    }

    public List<BlockPos> edgePositions() {
        List<BlockPos> positions = new LinkedList<>();
        for (int x = xMin(); x <= xMax(); x++) {
            boolean edgeX = (x == xMin() || x == xMax());
            for (int y = yMin(); y <= yMax(); y++) {
                boolean edgeY = (y == yMin() || y == yMax());
                for (int z = zMin(); z <= zMax(); z++) {
                    boolean edgeZ = (z == zMin() || z == zMax());
                    int boundaryCount = (edgeX ? 1 : 0) + (edgeY ? 1 : 0) + (edgeZ ? 1 : 0);
                    if (boundaryCount >= 2) {
                        positions.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return positions;
    }

    public List<BlockPos> cornerPositions() {
        return new ArrayList<>(List.of(
                new BlockPos(xMin, yMin, zMin),
                new BlockPos(xMin, yMin, zMax),
                new BlockPos(xMin, yMax, zMin),
                new BlockPos(xMin, yMax, zMax),
                new BlockPos(xMax, yMin, zMin),
                new BlockPos(xMax, yMin, zMax),
                new BlockPos(xMax, yMax, zMin),
                new BlockPos(xMax, yMax, zMax)
        ));
    }

    public boolean isCreated() {
        return created;
    }

    public int xMin() {
        return xMin;
    }

    public int yMin() {
        return yMin;
    }

    public int zMin() {
        return zMin;
    }

    public int xMax() {
        return xMax;
    }

    public int yMax() {
        return yMax;
    }

    public int zMax() {
        return zMax;
    }

    public Vec3 center() {
        return new Vec3(
                (double) (xMax + xMin) / 2,
                (double) (yMax + yMin) / 2,
                (double) (zMax + zMin) / 2
        );
    }

    public BlockPos centerBlock() {
        return new BlockPos(
                (xMax + xMin) / 2,
                (yMax + yMin) / 2,
                (zMax + zMin) / 2
        );
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putBoolean("created", created);
        if (created) {
            t.putInt("xMin", xMin);
            t.putInt("yMin", yMin);
            t.putInt("zMin", zMin);
            t.putInt("xMax", xMax);
            t.putInt("yMax", yMax);
            t.putInt("zMax", zMax);
        }
        return t;
    }

    public void load(CompoundTag t) {
        this.created = t.getBoolean("created");
        if (this.created) {
            this.xMin = t.getInt("xMin");
            this.yMin = t.getInt("yMin");
            this.zMin = t.getInt("zMin");
            this.xMax = t.getInt("xMax");
            this.yMax = t.getInt("yMax");
            this.zMax = t.getInt("zMax");
        } else {
            clear();
        }
    }
}