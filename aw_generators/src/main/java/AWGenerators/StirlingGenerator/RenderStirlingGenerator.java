package AWGenerators.StirlingGenerator;

import ARLib.obj.Face;
import ARLib.obj.ModelFormatException;
import ARLib.obj.WavefrontObject;
import AWGenerators.Main;
import AgeOfSteam.Static;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import static AgeOfSteam.Static.*;
import static net.minecraft.client.renderer.RenderStateShard.*;

public class RenderStirlingGenerator implements BlockEntityRenderer<EntityStirlingGenerator> {

    static WavefrontObject model;
    static ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/stirling_generator.png");


    static {
        try {
            model = new WavefrontObject(ResourceLocation.fromNamespaceAndPath(Main.MODID, "objmodels/stirling_generator.obj"));
        } catch (ModelFormatException ex) {
            throw new RuntimeException(ex);
        }
    }

    public RenderStirlingGenerator(BlockEntityRendererProvider.Context c) {
        super();
    }

    @Override
    public void render(EntityStirlingGenerator tile, float partialTick, PoseStack stack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {

        VertexConsumer v = bufferSource.getBuffer(RenderType.entitySolid(tex));

        BlockState state = tile.getBlockState();
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);

        stack.translate(0.5f, 0.5f, 0.5f);
        float rotationMultiplier = 0;

        if (facing == Direction.WEST) {
            stack.mulPose(new Quaternionf().fromAxisAngleDeg(0f, 1.0f, 0, 90f));
            rotationMultiplier = 1;
        }
        if (facing == Direction.EAST) {
            stack.mulPose(new Quaternionf().fromAxisAngleDeg(0f, 1.0f, 0, 270f));
            rotationMultiplier = -1;
        }
        if (facing == Direction.SOUTH) {
            stack.mulPose(new Quaternionf().fromAxisAngleDeg(0f, 1.0f, 0, 180f));
            rotationMultiplier = -1;
        }
        if (facing == Direction.NORTH) {
            stack.mulPose(new Quaternionf().fromAxisAngleDeg(0f, 1.0f, 0, 0f));
            rotationMultiplier = 1;
        }
        stack.translate(-0.5f, -0.5f, -0.5f);

        float rotation = (float) (tile.myMechanicalBlock.currentRotation + rad_to_degree(tile.myMechanicalBlock.internalVelocity) / TPS * partialTick);

        stack.pushPose();
        stack.rotateAround(new Quaternionf().fromAxisAngleDeg(0f, 0f, rotationMultiplier, rotation), 0.5f, 0.5f, 0f);
        model.renderPart("flywheel", stack, v, packedLight, packedOverlay);
        stack.popPose();

        stack.pushPose();
        stack.rotateAround(new Quaternionf().fromAxisAngleDeg(0f, 0f, rotationMultiplier, -rotation), 0.75f, 0.75f, 0f);
        model.renderPart("piston_crank1", stack, v, packedLight, packedOverlay);
        stack.popPose();

        stack.pushPose();
        stack.rotateAround(new Quaternionf().fromAxisAngleDeg(0f, 0f, rotationMultiplier, rotation), 0.75f, 0.6875f, 0f);
        model.renderPart("piston_crank2", stack, v, packedLight, packedOverlay);
        stack.popPose();


        float r_arm = 1f / 16f;
        float tx = (float) (Math.cos((rotation * rotationMultiplier) / 180f * Math.PI) * r_arm);
        float ty = (float) (Math.sin((rotation * rotationMultiplier) / 180f * Math.PI) * r_arm);
        stack.pushPose();
        stack.translate(tx, ty, 0);
        model.renderPart("flywheel_arm", stack, v, packedLight, packedOverlay);
        stack.popPose();


        tx = (float) (Math.cos((-rotation * rotationMultiplier) / 180f * Math.PI) * r_arm);
        ty = (float) (Math.sin((-rotation * rotationMultiplier) / 180f * Math.PI) * r_arm);
        float c1ArmLen = 0.7f;
        float c1Rotation = (float) (Math.asin(ty / c1ArmLen) * 180 / Math.PI);
        stack.pushPose();
        stack.translate(tx, ty, 0);
        stack.rotateAround(new Quaternionf().fromAxisAngleDeg(0, 0, 1f, c1Rotation), 0.75f, 0.75f + ty, 0f);
        model.renderPart("piston_arm1", stack, v, packedLight, packedOverlay);
        stack.popPose();


        float c2ArmLen = 0.7f;
        float c2Rotation = (float) -(Math.asin(tx / c2ArmLen) * 180 / Math.PI);
        stack.pushPose();
        stack.translate(tx, ty, 0);
        stack.rotateAround(new Quaternionf().fromAxisAngleDeg(0, 0, 1f, c2Rotation), 0.75f, 0.75f + ty, 0f);
        model.renderPart("piston_arm2", stack, v, packedLight, packedOverlay);
        stack.popPose();

        if (tile.currentBurnTime > 0) {
            stack.scale(3f / 16, 3f / 16, 3f / 16);
            stack.translate(2f / 3, 1f, 10.5 / 3f);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.FIRE.defaultBlockState(), stack, bufferSource, packedLight, packedOverlay, ModelData.EMPTY, null);
        }
    }
}