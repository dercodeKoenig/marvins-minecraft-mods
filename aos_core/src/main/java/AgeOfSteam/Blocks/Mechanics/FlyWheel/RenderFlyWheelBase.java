package AgeOfSteam.Blocks.Mechanics.FlyWheel;

import ARLib.mixins.ShaderInstanceMixin;
import ARLib.obj.Face;
import ARLib.obj.ModelFormatException;
import ARLib.obj.WavefrontObject;
import AgeOfSteam.Blocks.Mechanics.Axle.EntityAxleBase;
import AgeOfSteam.Main;
import AgeOfSteam.Static;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import static AgeOfSteam.Static.*;
import static net.minecraft.client.renderer.RenderStateShard.*;

public class RenderFlyWheelBase implements BlockEntityRenderer<EntityAxleBase> {

    WavefrontObject flywheel;
    WavefrontObject axle;

    ResourceLocation tex;

    public RenderFlyWheelBase(BlockEntityRendererProvider.Context c, ResourceLocation texture, ResourceLocation modelFlywheel, ResourceLocation modelAxle) {
        super();
        this.tex = texture;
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

        VertexConsumer v = bufferSource.getBuffer(RenderType.entitySolid(tex));

        if (axle != null)
            axle.renderPart("axle", stack, v, packedLight, packedOverlay, 0xffffffff);
        if (flywheel != null)
            flywheel.renderPart("flywheel", stack, v, packedLight, packedOverlay, 0xffffffff);
    }
}