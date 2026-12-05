package AOSQuarry;

import ARLib.obj.Face;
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

public class RenderQuarry implements BlockEntityRenderer<EntityQuarry> {

    static WavefrontObject model;
    static ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/quarry.png");

    static {
        try {
            model = new WavefrontObject(ResourceLocation.fromNamespaceAndPath(Main.MODID, "objmodels/quarry.obj"));
        } catch (ModelFormatException e) {
            throw new RuntimeException(e);
        }
    }

    public RenderQuarry(BlockEntityRendererProvider.Context c) {
        super();
    }

    @Override
    public void render(EntityQuarry quarry, float partialtick, PoseStack stack, MultiBufferSource multiBufferSource, int light, int overlay) {
        VertexConsumer v = multiBufferSource.getBuffer(RenderType.entityCutout(tex));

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

        float DirectionMultiplier = facing == Direction.SOUTH || facing == Direction.WEST ? -1 : 1;

        float rot = 0.5f * DirectionMultiplier * (float) (quarry.myMechanicalBlock.currentRotation + Static.rad_to_degree(quarry.myMechanicalBlock.internalVelocity));
        float pistonY = 0.1f * (float) Math.sin(rot * Math.PI / 180);

        stack.pushPose();
        stack.translate(0.5, 0.5, 0.5);
        stack.mulPose(Axis.YP.rotationDegrees(facingRot));
        stack.translate(-0.5, -0.5, -0.5);

        stack.pushPose();
        stack.translate(0.5, 0.9, 0.65);
        stack.mulPose(Axis.XP.rotationDegrees(rot));
        model.renderPart("quarry_cog", stack, v, light, overlay);
        stack.popPose();

        stack.pushPose();
        stack.translate(0.5, 0.9 + pistonY, 0.188);
        stack.scale(1.01f, 1.01f, 1.01f);
        model.renderPart("quarry_piston_rod", stack, v, light, overlay);
        stack.popPose();

        stack.popPose();
    }
}
