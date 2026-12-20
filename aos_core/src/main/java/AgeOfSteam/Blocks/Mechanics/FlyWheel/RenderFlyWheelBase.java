package AgeOfSteam.Blocks.Mechanics.FlyWheel;

import ARLib.obj.ModelFormatException;
import ARLib.obj.WavefrontObject;
import AgeOfSteam.Blocks.Mechanics.Axle.EntityAxleBase;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;

import static AgeOfSteam.Static.*;

public class RenderFlyWheelBase implements BlockEntityRenderer<EntityAxleBase> {

    WavefrontObject flywheel;
    WavefrontObject axle;

    ResourceLocation texAxle;
    ResourceLocation texFlywheel;

    public RenderFlyWheelBase(BlockEntityRendererProvider.Context c, ResourceLocation flywheelTex, ResourceLocation axleTex, ResourceLocation modelFlywheel, ResourceLocation modelAxle) {
        super();
        this.texFlywheel = flywheelTex;
        this.texAxle = axleTex;
        try {
            if (modelAxle != null)
                axle = new WavefrontObject(modelAxle);
            if (modelFlywheel != null)
                flywheel = new WavefrontObject(modelFlywheel);
        } catch (ModelFormatException ex) {
            throw new RuntimeException(ex);
        }
    }


    @Override
    public void render(EntityAxleBase tile, float partialTick, PoseStack stack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {

        BlockState axleState = tile.getBlockState();
        Direction.Axis facingAxis = axleState.getValue(BlockFlyWheelBase.ROTATION_AXIS);

        stack.translate(0.5f, 0.5f, 0.5f);

        if (facingAxis == Direction.Axis.Z) {
            // no rotation
        } else if (facingAxis == Direction.Axis.X) {
            stack.mulPose(new Quaternionf().fromAxisAngleDeg(0, 1f, 0, 90));
        } else if (facingAxis == Direction.Axis.Y) {
            stack.mulPose(new Quaternionf().fromAxisAngleDeg(1f, 0, 0, -90));
        }

        stack.mulPose(new Quaternionf().fromAxisAngleDeg((float) 0, (float) 0, 1.0f, (float) (tile.myMechanicalBlock.currentRotation + rad_to_degree(tile.myMechanicalBlock.internalVelocity) / TPS * partialTick)));

        if (axle != null) {
            VertexConsumer v = bufferSource.getBuffer(RenderType.entitySolid(texAxle));
            axle.renderPart("axle", stack, v, packedLight, packedOverlay, 0xffffffff);
        }
        if (flywheel != null) {
            VertexConsumer v = bufferSource.getBuffer(RenderType.entitySolid(texFlywheel));
            flywheel.renderPart("flywheel", stack, v, packedLight, packedOverlay, 0xffffffff);
        }
    }
}