package AOSQuarry.Render;

import AOSQuarry.Main;
import AOSQuarry.BlockEntities.EntityQuarry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Client side helper that outlines the quarry's bounds with semi transparent stretched cubes.
 * <p>
 * Each of the 12 edges of the bounding box is rendered as a thin stretched cube, so the player
 * can clearly see the area the quarry is about to consume while the structure is incomplete.
 * <p>
 * This is a separate helper file on purpose: RenderQuarry only contains a single call into here.
 */
public class QuarryBoundsRenderer {

    /** thickness of the outline edges in blocks */
    public static final float EDGE_THICKNESS = 0.25f;
    /** semi transparent color of the outline (ARGB) */
    public static final int COLOR = 0xA0FF5533;

    private static final ResourceLocation WHITE_TEXTURE = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/misc/white.png");

    /**
     * Renders the 12 edges of the quarry bounds as semi transparent stretched cubes.
     * Must be called from within the block entity renderer, where the pose stack is
     * already translated to the block center (see RenderQuarry.render).
     */
    public static void renderBounds(EntityQuarry quarry, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        if (!quarry.bounds.isCreated())
            return;

        VertexConsumer v = buffers.getBuffer(RenderType.entityTranslucent(WHITE_TEXTURE));

        // bounds are inclusive block coordinates; convert to world space extents
        float x0 = quarry.bounds.xMin();
        float y0 = quarry.bounds.yMin();
        float z0 = quarry.bounds.zMin();
        float x1 = quarry.bounds.xMax() + 1;
        float y1 = quarry.bounds.yMax() + 1;
        float z1 = quarry.bounds.zMax() + 1;

        // undo the block center translation of the BER pose stack:
        // origin back at the block corner, so we can use world coords minus block pos
        float bx = quarry.getBlockPos().getX();
        float by = quarry.getBlockPos().getY();
        float bz = quarry.getBlockPos().getZ();
        stack.pushPose();
        stack.translate(-0.5f, -0.5f, -0.5f);

        float t = EDGE_THICKNESS * 0.5f;

        // 4 edges along X
        drawBox(v, stack.last(), x0 - bx, y0 - t - by, z0 - t - bz, x1 - bx, y0 + t - by, z0 + t - bz, COLOR, light, overlay);
        drawBox(v, stack.last(), x0 - bx, y1 - t - by, z0 - t - bz, x1 - bx, y1 + t - by, z0 + t - bz, COLOR, light, overlay);
        drawBox(v, stack.last(), x0 - bx, y0 - t - by, z1 - t - bz, x1 - bx, y0 + t - by, z1 + t - bz, COLOR, light, overlay);
        drawBox(v, stack.last(), x0 - bx, y1 - t - by, z1 - t - bz, x1 - bx, y1 + t - by, z1 + t - bz, COLOR, light, overlay);

        // 4 edges along Y
        drawBox(v, stack.last(), x0 - t - bx, y0 - by, z0 - t - bz, x0 + t - bx, y1 - by, z0 + t - bz, COLOR, light, overlay);
        drawBox(v, stack.last(), x1 - t - bx, y0 - by, z0 - t - bz, x1 + t - bx, y1 - by, z0 + t - bz, COLOR, light, overlay);
        drawBox(v, stack.last(), x0 - t - bx, y0 - by, z1 - t - bz, x0 + t - bx, y1 - by, z1 + t - bz, COLOR, light, overlay);
        drawBox(v, stack.last(), x1 - t - bx, y0 - by, z1 - t - bz, x1 + t - bx, y1 - by, z1 + t - bz, COLOR, light, overlay);

        // 4 edges along Z
        drawBox(v, stack.last(), x0 - t - bx, y0 - t - by, z0 - bz, x0 + t - bx, y0 + t - by, z1 - bz, COLOR, light, overlay);
        drawBox(v, stack.last(), x1 - t - bx, y0 - t - by, z0 - bz, x1 + t - bx, y0 + t - by, z1 - bz, COLOR, light, overlay);
        drawBox(v, stack.last(), x0 - t - bx, y1 - t - by, z0 - bz, x0 + t - bx, y1 + t - by, z1 - bz, COLOR, light, overlay);
        drawBox(v, stack.last(), x1 - t - bx, y1 - t - by, z0 - bz, x1 + t - bx, y1 + t - by, z1 - bz, COLOR, light, overlay);

        stack.popPose();
    }

    /**
     * Draws an axis aligned box as 6 faces using the given pose. Used for both the quarry
     * bounds outline and the landmark alignment beams.
     */
    public static void drawBox(VertexConsumer v, PoseStack.Pose pose,
                               float x0, float y0, float z0,
                               float x1, float y1, float z1,
                               int color, int light, int overlay) {
        // top (+Y)
        v.addVertex(pose, x0, y1, z0).setColor(color).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(0, 1, 0);
        v.addVertex(pose, x0, y1, z1).setColor(color).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(0, 1, 0);
        v.addVertex(pose, x1, y1, z1).setColor(color).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(0, 1, 0);
        v.addVertex(pose, x1, y1, z0).setColor(color).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(0, 1, 0);
        // bottom (-Y)
        v.addVertex(pose, x0, y0, z0).setColor(color).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(0, -1, 0);
        v.addVertex(pose, x1, y0, z0).setColor(color).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(0, -1, 0);
        v.addVertex(pose, x1, y0, z1).setColor(color).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(0, -1, 0);
        v.addVertex(pose, x0, y0, z1).setColor(color).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(0, -1, 0);
        // east (+X)
        v.addVertex(pose, x1, y0, z0).setColor(color).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(1, 0, 0);
        v.addVertex(pose, x1, y1, z0).setColor(color).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(1, 0, 0);
        v.addVertex(pose, x1, y1, z1).setColor(color).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(1, 0, 0);
        v.addVertex(pose, x1, y0, z1).setColor(color).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(1, 0, 0);
        // west (-X)
        v.addVertex(pose, x0, y0, z0).setColor(color).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(-1, 0, 0);
        v.addVertex(pose, x0, y0, z1).setColor(color).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(-1, 0, 0);
        v.addVertex(pose, x0, y1, z1).setColor(color).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(-1, 0, 0);
        v.addVertex(pose, x0, y1, z0).setColor(color).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(-1, 0, 0);
        // south (+Z)
        v.addVertex(pose, x0, y0, z1).setColor(color).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, 1);
        v.addVertex(pose, x1, y0, z1).setColor(color).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, 1);
        v.addVertex(pose, x1, y1, z1).setColor(color).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, 1);
        v.addVertex(pose, x0, y1, z1).setColor(color).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, 1);
        // north (-Z)
        v.addVertex(pose, x0, y0, z0).setColor(color).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        v.addVertex(pose, x0, y1, z0).setColor(color).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        v.addVertex(pose, x1, y1, z0).setColor(color).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
        v.addVertex(pose, x1, y0, z0).setColor(color).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(0, 0, -1);
    }
}
