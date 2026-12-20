package AOSQuarry.Render;

import AOSQuarry.Main;
import AOSQuarry.BlockEntities.EntityQuarry;
import ARLib.obj.Face;
import ARLib.obj.GroupObject;
import ARLib.obj.ModelFormatException;
import ARLib.obj.WavefrontObject;
import AgeOfSteam.Static;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

public class RenderQuarry implements BlockEntityRenderer<EntityQuarry> {

    static WavefrontObject model;
    static WavefrontObject structure;
    static ResourceLocation texModel = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/quarry.png");
    static ResourceLocation texStructure = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/quarry_structure.png");
    static ResourceLocation texSegment = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/quarry_segment.png");
    static ResourceLocation texRope = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/quarry_rope.png");

    static {
        try {
            model = new WavefrontObject(ResourceLocation.fromNamespaceAndPath(Main.MODID, "objmodels/quarry.obj"));
            structure = new WavefrontObject(ResourceLocation.fromNamespaceAndPath(Main.MODID, "objmodels/quarry_structure.obj"));
        } catch (ModelFormatException e) {
            throw new RuntimeException(e);
        }
    }

    public RenderQuarry(BlockEntityRendererProvider.Context c) {
        super();
    }

    public AABB getRenderBoundingBox(EntityQuarry quarry) {
        return new AABB(
                quarry.bounds.xMin(),
                quarry.depthUpgrade ? quarry.getLevel().getMinBuildHeight() : 0,
                quarry.bounds.zMin(),
                quarry.bounds.xMax(),
                quarry.bounds.yMax(),
                quarry.bounds.zMax()
        );
    }

    public int getViewDistance() {
        return 128;
    }

    public boolean shouldRenderOffScreen(EntityQuarry blockEntity) {
        return true; // the render BB will still be respected
    }

    public void renderQuarryStructure(EntityQuarry quarry, float partialtick, PoseStack stack, MultiBufferSource multiBufferSource, int light, int overlay) {
        VertexConsumer v = multiBufferSource.getBuffer(RenderType.entityCutout(texStructure));

        Direction facing = quarry.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        float facingRot = 0;
        if (facing == Direction.SOUTH)
            facingRot = 0;
        if (facing == Direction.NORTH)
            facingRot = 180;
        if (facing == Direction.EAST)
            facingRot = 90;
        if (facing == Direction.WEST)
            facingRot = 270;

        Vec3 changeInPos = quarry.currentPos.subtract(quarry.lastPos);
        Vec3 currentPos = quarry.currentPos.subtract(changeInPos.scale(1 - partialtick));

        Vec3 center = new Vec3(currentPos.x, quarry.bounds.yMax(), currentPos.z).add(new Vec3(0.5, 0.5, 0.5));
        Vec3 c = new Vec3(currentPos.x, currentPos.y, currentPos.z).add(new Vec3(0.5, 0.5, 0.5));

        ///  start with the sliders on the sides
        Direction right = facing.getClockWise();
        Vec3 rightEdge = Vec3.ZERO;
        Vec3 leftEdge = Vec3.ZERO;
        if (right.getStepX() > 0) {
            rightEdge = new Vec3(quarry.bounds.xMax(), quarry.bounds.yMax(), currentPos.z);
            leftEdge = new Vec3(quarry.bounds.xMin(), quarry.bounds.yMax(), currentPos.z);
        }
        if (right.getStepX() < 0) {
            rightEdge = new Vec3(quarry.bounds.xMin(), quarry.bounds.yMax(), currentPos.z);
            leftEdge = new Vec3(quarry.bounds.xMax(), quarry.bounds.yMax(), currentPos.z);
        }
        if (right.getStepZ() > 0) {
            rightEdge = new Vec3(currentPos.x, quarry.bounds.yMax(), quarry.bounds.zMax());
            leftEdge = new Vec3(currentPos.x, quarry.bounds.yMax(), quarry.bounds.zMin());
        }
        if (right.getStepZ() < 0) {
            rightEdge = new Vec3(currentPos.x, quarry.bounds.yMax(), quarry.bounds.zMin());
            leftEdge = new Vec3(currentPos.x, quarry.bounds.yMax(), quarry.bounds.zMax());
        }

        rightEdge = rightEdge.add(0.5, 0.5, 0.5); // to block center
        leftEdge = leftEdge.add(0.5, 0.5, 0.5); // to block center

        // right slider
        stack.pushPose();
        Vector3f translationRight = rightEdge.subtract(quarry.getBlockPos().getCenter()).toVector3f();
        stack.translate(translationRight.x, translationRight.y, translationRight.z);
        stack.mulPose(Axis.YP.rotationDegrees(facingRot));
        structure.renderPart("arm_slider", stack, v, light, overlay);
        stack.popPose();

        // left slider
        stack.pushPose();
        Vector3f translationLeft = leftEdge.subtract(quarry.getBlockPos().getCenter()).toVector3f();
        stack.translate(translationLeft.x, translationLeft.y, translationLeft.z);
        stack.mulPose(Axis.YP.rotationDegrees(facingRot + 180));
        structure.renderPart("arm_slider", stack, v, light, overlay);
        stack.popPose();


        /// render arm segments
        /// arm segment scaled with uv repetition to avoid adding too many faces
        v = multiBufferSource.getBuffer(RenderType.entityCutout(texSegment));
        int w = 0; // quarry width / scale factor
        Vec3 wCenter = Vec3.ZERO; // holds center position to render from
        if (right.getStepX() != 0) {
            w = quarry.bounds.xMax() - quarry.bounds.xMin();
            wCenter = new Vec3((float) (quarry.bounds.xMax() + quarry.bounds.xMin()) / 2, quarry.bounds.yMax(), currentPos.z);
        }
        if (right.getStepZ() != 0) {
            w = quarry.bounds.zMax() - quarry.bounds.zMin();
            wCenter = new Vec3(currentPos.x, quarry.bounds.yMax(), (float) (quarry.bounds.zMax() + quarry.bounds.zMin()) / 2);
        }
        wCenter = wCenter.add(0.5, 0.5, 0.5); // to block center
        stack.pushPose();
        Vector3f translationSegmentCenter = wCenter.subtract(quarry.getBlockPos().getCenter()).toVector3f();
        stack.translate(translationSegmentCenter.x, translationSegmentCenter.y, translationSegmentCenter.z);
        stack.mulPose(Axis.YP.rotationDegrees(facingRot));
        stack.scale(w - 0.875f, 1, 1);
        GroupObject segment = structure.groupObjects.get("arm_segment");
        for (Face i : segment.faces) {
            i.scaleUV(0, 0, w, 1);
        }
        segment.render(stack, v, light, overlay, 0xffffffff);
        stack.popPose();

        v = multiBufferSource.getBuffer(RenderType.entityCutout(texStructure));

        ///  render mid carriage
        stack.pushPose();
        Vector3f translationCenter = center.subtract(quarry.getBlockPos().getCenter()).toVector3f();
        stack.translate(translationCenter.x, translationCenter.y, translationCenter.z);
        stack.mulPose(Axis.YP.rotationDegrees(facingRot));
        stack.scale(1, 1, 1.001f); // z fighting when at edge
        structure.renderPart("arm_carriage", stack, v, light, overlay);
        stack.popPose();

        /// render carriage side gears
        for (float x : List.of(0.375f, -0.375f)) {
            for (float z : List.of(0.35f, -0.35f)) {
                stack.pushPose();
                stack.translate(translationCenter.x, translationCenter.y, translationCenter.z);
                stack.mulPose(Axis.YP.rotationDegrees(facingRot));
                stack.translate(x, 0, z);
                stack.mulPose(Axis.YP.rotationDegrees(
                        translationCenter.x * facing.getClockWise().getStepX() * 250 * -Math.signum(z) +
                                translationCenter.z * facing.getClockWise().getStepZ() * 250 * -Math.signum(z)
                ));
                structure.renderPart("arm_carriage_roller", stack, v, light, overlay);
                stack.popPose();
            }
        }

        ///  render the pulley gears
        stack.pushPose();
        Vector3f g1 = center.subtract(quarry.getBlockPos().getCenter()).toVector3f();
        stack.translate(g1.x, g1.y, g1.z);
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(facingRot));
        stack.translate(0.48, -0.5, 0);
        stack.mulPose(Axis.ZP.rotationDegrees((float) -currentPos.y * 150));
        structure.renderPart("arm_pulley", stack, v, light, overlay);
        stack.popPose();
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(facingRot));
        stack.translate(-0.48, -0.5, 0);
        stack.mulPose(Axis.ZP.rotationDegrees((float) currentPos.y * 150));
        structure.renderPart("arm_pulley", stack, v, light, overlay);
        stack.popPose();
        stack.popPose();

        ///  render the drill
        stack.pushPose();
        Vector3f drillTranslation = c.subtract(quarry.getBlockPos().getCenter()).toVector3f();
        stack.translate(drillTranslation.x, drillTranslation.y, drillTranslation.z);
        stack.mulPose(Axis.YP.rotationDegrees(facingRot + 180));
        structure.renderPart("drill_body", stack, v, light, overlay);
        stack.popPose();

        ///  render the capacity upgrade
        if (quarry.capacityUpgrade) {
            stack.pushPose();
            stack.translate(drillTranslation.x, drillTranslation.y, drillTranslation.z);
            stack.mulPose(Axis.YP.rotationDegrees(facingRot + 180));
            structure.renderPart("capacity_upgrade", stack, v, light, overlay);
            stack.popPose();
        }

        /// render drill head
        float rot = 2f * (float) (quarry.myMechanicalBlock.currentRotation + partialtick / Static.TPS * Static.rad_to_degree(quarry.myMechanicalBlock.internalVelocity));
        stack.pushPose();
        stack.translate(drillTranslation.x, drillTranslation.y - 0.1f, drillTranslation.z);
        stack.mulPose(Axis.YP.rotationDegrees(rot));
        structure.renderPart("drill_bit", stack, v, light, overlay);
        stack.popPose();

        ///  render ropes
        double ropeBottom = currentPos.y + 2.5;
        double ropeTop = quarry.bounds.yMax();
        float h = (float) (ropeTop - ropeBottom);
        float hcenter = (float) (ropeTop + ropeBottom) / 2f + 0.5f;
        v = multiBufferSource.getBuffer(RenderType.entityCutout(texRope));
        stack.pushPose();
        Vec3 ropeCenter = new Vec3(center.x, hcenter, center.z);
        Vector3f r1 = ropeCenter.subtract(quarry.getBlockPos().getCenter()).toVector3f();
        stack.translate(r1.x, r1.y, r1.z);
        GroupObject ropeObj = structure.groupObjects.get("rope");
        for (Face i : ropeObj.faces) {
            i.scaleUV(0, -h, 1, 0);
        }
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(facingRot));
        stack.translate(0.33, 0, 0);
        stack.scale(1, h, 1);
        structure.renderPart("rope", stack, v, light, overlay);
        stack.popPose();
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(facingRot));
        stack.translate(-0.33, 0, 0);
        stack.scale(1, h, 1);
        structure.renderPart("rope", stack, v, light, overlay);
        stack.popPose();
        stack.popPose();
    }

    public void renderQuarryParts(EntityQuarry quarry, float partialtick, PoseStack stack, MultiBufferSource multiBufferSource, int light, int overlay) {
        VertexConsumer v = multiBufferSource.getBuffer(RenderType.entityCutout(texModel));

        Direction facing = quarry.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        float facingRot = 0;
        if (facing == Direction.SOUTH)
            facingRot = 0;
        if (facing == Direction.NORTH)
            facingRot = 180;
        if (facing == Direction.EAST)
            facingRot = 90;
        if (facing == Direction.WEST)
            facingRot = 270;

        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(facingRot));

        float DirectionMultiplier = facing == Direction.SOUTH || facing == Direction.WEST ? -1 : 1;
        float rot = 0.5f * DirectionMultiplier * (float) (quarry.myMechanicalBlock.currentRotation + partialtick / Static.TPS * Static.rad_to_degree(quarry.myMechanicalBlock.internalVelocity));
        float pistonY = 0.1f * (float) Math.sin(rot * Math.PI / 180);

        stack.pushPose();
        stack.translate(0.0, 0.4, 0.15);
        stack.mulPose(Axis.XP.rotationDegrees(rot));
        model.renderPart("quarry_cog", stack, v, light, overlay);
        stack.popPose();

        stack.pushPose();
        stack.translate(0.0, 0.4 + pistonY, -0.312);
        stack.scale(1.01f, 1.01f, 1.01f);
        model.renderPart("quarry_piston_rod", stack, v, light, overlay);
        stack.popPose();

        stack.popPose();
    }

    @Override
    public void render(EntityQuarry quarry, float partialtick, PoseStack stack, MultiBufferSource multiBufferSource, int light, int overlay) {

        // move to block center
        stack.translate(0.5, 0.5, 0.5);

        renderQuarryParts(quarry, partialtick, stack, multiBufferSource, light, overlay);

        if (quarry.isStructureComplete()) {
            renderQuarryStructure(quarry, partialtick, stack, multiBufferSource, light, overlay);
        } else {
            QuarryBoundsRenderer.renderBounds(quarry, stack, multiBufferSource, light, overlay);
        }
    }
}
