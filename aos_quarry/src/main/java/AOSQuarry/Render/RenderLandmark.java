package AOSQuarry.Render;

import AOSQuarry.Main;
import AOSQuarry.BlockEntities.EntityLandmark;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderLandmark implements BlockEntityRenderer<EntityLandmark> {

    /** the beams are shown for this many ticks (60s) after the landmark was clicked */
    public static final long BEAM_DURATION_TICKS = 1200;
    /** length of each beam in blocks */
    public static final int BEAM_LENGTH = 64;
    /** thickness of each beam in blocks */
    public static final float BEAM_THICKNESS = 0.125f;
    /** semi transparent color of the beams (ARGB) */
    public static final int BEAM_COLOR = 0xA055FFFF;

    private static final ResourceLocation WHITE_TEXTURE = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/misc/white.png");

    public RenderLandmark(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(EntityLandmark landmark, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        long activation = landmark.beamActivationGameTime;
        if (activation == Long.MIN_VALUE)
            return;
        if (landmark.getLevel().getGameTime() - activation > BEAM_DURATION_TICKS)
            return;

        RenderType renderType = RenderType.entityTranslucent(WHITE_TEXTURE);
        VertexConsumer v = buffers.getBuffer(renderType);
        PoseStack.Pose pose = poseStack.last();

        // block local coordinates; the pose stack is already translated to the block entity position
        float cx = 0.5f, cy = 0.5f, cz = 0.5f;
        float t = BEAM_THICKNESS * 0.5f;
        float l = BEAM_LENGTH;
        int color = BEAM_COLOR;

        // +X / -X
        QuarryBoundsRenderer.drawBox(v, pose, cx, cy - t, cz - t, cx + l, cy + t, cz + t, color, 0xF000F0, 0);
        QuarryBoundsRenderer.drawBox(v, pose, cx - l, cy - t, cz - t, cx, cy + t, cz + t, color, 0xF000F0, 0);
        // +Y / -Y
        QuarryBoundsRenderer.drawBox(v, pose, cx - t, cy, cz - t, cx + t, cy + l, cz + t, color, 0xF000F0, 0);
        QuarryBoundsRenderer.drawBox(v, pose, cx - t, cy - l, cz - t, cx + t, cy, cz + t, color, 0xF000F0, 0);
        // +Z / -Z
        QuarryBoundsRenderer.drawBox(v, pose, cx - t, cy - t, cz, cx + t, cy + t, cz + l, color, 0xF000F0, 0);
        QuarryBoundsRenderer.drawBox(v, pose, cx - t, cy - t, cz - l, cx + t, cy + t, cz, color, 0xF000F0, 0);
    }
}