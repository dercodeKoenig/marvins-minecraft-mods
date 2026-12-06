package AOSQuarry;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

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