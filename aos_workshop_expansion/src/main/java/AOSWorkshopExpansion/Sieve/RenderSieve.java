package AOSWorkshopExpansion.Sieve;

import AOSWorkshopExpansion.Config;
import AOSWorkshopExpansion.Main;
import ARLib.obj.Face;
import ARLib.obj.ModelFormatException;
import ARLib.obj.WavefrontObject;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.EntityCrankShaftBase;
import AgeOfSteam.Static;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import static AgeOfSteam.Static.POSITION_COLOR_TEXTURE_NORMAL_LIGHT;
import static AgeOfSteam.Static.TPS;
import static net.minecraft.client.renderer.RenderStateShard.*;

public class RenderSieve implements BlockEntityRenderer<EntitySieve> {

    static WavefrontObject model;
    static ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/sieve_atlas.png");

    static {
        try {
            model = new WavefrontObject(ResourceLocation.fromNamespaceAndPath(Main.MODID, "objmodels/mechanical_sieve.obj"));
        } catch (ModelFormatException ex) {
            throw new RuntimeException(ex);
        }
    }

    public RenderSieve(BlockEntityRendererProvider.Context c) {
        super();
    }

    @Override
    public void render(EntitySieve tile, float partialTick, PoseStack stack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {

        BlockState state = tile.getBlockState();
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);

        stack.translate(0.5f, 0.5f, 0.5f);

        if (facing == Direction.WEST) {
            stack.mulPose(new Quaternionf().fromAxisAngleDeg(0f, 1.0f, 0, 0f));
        }
        if (facing == Direction.EAST) {
            stack.mulPose(new Quaternionf().fromAxisAngleDeg(0f, 1.0f, 0, 180f));
        }
        if (facing == Direction.SOUTH) {
            stack.mulPose(new Quaternionf().fromAxisAngleDeg(0f, 1.0f, 0, 90f));
        }
        if (facing == Direction.NORTH) {
            stack.mulPose(new Quaternionf().fromAxisAngleDeg(0f, 1.0f, 0, 270f));
        }

        VertexConsumer v = bufferSource.getBuffer(RenderType.entityCutoutNoCull(tex));

        float crankshaftR = 0.07f;
        double targetHeight = 0.03;
        double armLength = 0.62;
        float XRotationMultiplier = (facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : -1) * (facing.getAxis() == Direction.Axis.X ? 1 : -1);
        double a = tile.myMechanicalBlock.currentRotation / 180 * Math.PI + tile.myMechanicalBlock.internalVelocity / TPS * partialTick;
        float translationX = -1f + (float) Math.sin(a) * crankshaftR * XRotationMultiplier;
        float translationY = (float) Math.cos(a) * crankshaftR;
        double b = Math.asin((translationY - targetHeight) / armLength);

        BlockEntity t = tile.getLevel().getBlockEntity(tile.getBlockPos().relative(facing));
        if (t instanceof EntityCrankShaftBase cs) {
            stack.pushPose();
            stack.translate(translationX, translationY, -0.04f);
            stack.mulPose(new Quaternionf().fromAxisAngleDeg(0f, 0f, 1f, -(float) b * 180f / (float) Math.PI));
            stack.mulPose(new Quaternionf().fromAxisAngleDeg(0f, 0f, 1f, 180f));
            model.renderPart("arm", stack, v, packedLight, packedOverlay);
            stack.popPose();
        }

        stack.pushPose();
        float sieveTargetX = 0.4f + (float) (translationX + Math.cos(b) * armLength);
        stack.translate(sieveTargetX, 0, 0);
        model.renderPart("sieve", stack, v, packedLight, packedOverlay);

        if (tile.myMesh.getItem() instanceof IMesh mesh) {
            VertexConsumer vMesh = bufferSource.getBuffer(RenderType.entityCutoutNoCull(mesh.getTexture()));
            stack.pushPose();
            stack.translate(0, -0.035, 0);
            model.scaleUV("sieve_plane", 0, 0, 1, 1);
            model.renderPart("sieve_plane", stack, vMesh, packedLight, packedOverlay);
            stack.popPose();

            BlockRenderDispatcher blockRenderer = Minecraft.getInstance().getBlockRenderer();
            if (tile.myInputs.getItem() instanceof BlockItem bi) {
                Block block = bi.getBlock();
                TextureAtlasSprite blockTexture = blockRenderer.getBlockModel(block.defaultBlockState()).getParticleIcon(ModelData.EMPTY);
                ResourceLocation texture = blockTexture.atlasLocation();

                VertexConsumer vInput = bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
                model.scaleUV("sieve_plane", blockTexture.getU0(), blockTexture.getV0(), blockTexture.getU1(), blockTexture.getV1());

                float maxTranslateUp = 0.065f;
                float translateUp = (float) (((float) tile.myInputs.getCount() - tile.currentProgress / tile.syncedCurrentRecipeTime) / Config.INSTANCE.Sieve_Inventory_Size * maxTranslateUp + 0.001f);

                stack.pushPose();
                stack.translate(0, translateUp, 0);
                model.renderPart("sieve_plane", stack, vInput, packedLight, packedOverlay);
                stack.popPose();

                stack.pushPose();
                stack.translate(0, -0.034f, 0);
                model.renderPart("sieve_plane", stack, vInput, packedLight, packedOverlay);
                stack.popPose();
            }
        }
        stack.popPose();


        if (tile.myHopperInputs.getItem() instanceof BlockItem bi) {

            Block block = bi.getBlock();
            BlockRenderDispatcher blockRenderer = Minecraft.getInstance().getBlockRenderer();
            TextureAtlasSprite blockTexture = blockRenderer.getBlockModel(block.defaultBlockState()).getParticleIcon(ModelData.EMPTY);
            ResourceLocation texture = blockTexture.atlasLocation();

            VertexConsumer vInput = bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
            model.scaleUV("hopper_plane", blockTexture.getU0(), blockTexture.getV0(), blockTexture.getU1(), blockTexture.getV1());

            float baseOffset = 0.37f;
            float maxTranslateUp = 0.49f - baseOffset;
            float translateUp = ((float) tile.myHopperInputs.getCount()) / Config.INSTANCE.Sieve_Inventory_Size_Hopper * maxTranslateUp + baseOffset;

            stack.pushPose();
            stack.translate(0, translateUp, 0);
            model.renderPart("hopper_plane", stack, vInput, packedLight, packedOverlay);
            stack.popPose();
        }
    }
}