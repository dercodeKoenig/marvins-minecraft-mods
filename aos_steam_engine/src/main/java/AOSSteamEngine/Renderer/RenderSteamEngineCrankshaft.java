package AOSSteamEngine.Renderer;

import AOSSteamEngine.BlockEntities.EntitySteamEngine;
import AOSSteamEngine.BlockEntities.EntitySteamEngineCrankshaft;
import AOSSteamEngine.Main;
import ARLib.obj.ModelFormatException;
import ARLib.obj.Static;
import ARLib.obj.WavefrontObject;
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

public class RenderSteamEngineCrankshaft implements BlockEntityRenderer<EntitySteamEngineCrankshaft> {

    public static WavefrontObject model;
    public static ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/steam_engine.png");

    static {
        try {
            model = new WavefrontObject(ResourceLocation.fromNamespaceAndPath(Main.MODID, "models/block/steam_engine_parts.obj"));
        } catch (ModelFormatException e) {
            throw new RuntimeException(e);
        }
    }

    public RenderSteamEngineCrankshaft(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(EntitySteamEngineCrankshaft axle, float partialTick, PoseStack stack, MultiBufferSource multiBufferSource, int light, int overlay) {
        VertexConsumer v;
        stack.pushPose();

        stack.translate(0.5, 0.5, 0.5);

        Direction facing = axle.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        float facingRot = 0;
        float directionMultiplier = 1;
        if (facing == Direction.SOUTH) {
            facingRot = 90;
        }
        if (facing == Direction.NORTH) {
            facingRot = 270;
            directionMultiplier = -1;
        }
        if (facing == Direction.EAST) {
            facingRot = 180;
            directionMultiplier = -1;
        }
        if (facing == Direction.WEST) {
            facingRot = 0;
        }

        stack.mulPose(Axis.YP.rotationDegrees(facingRot));

        double rot = directionMultiplier * (axle.myMechanicalBlock.currentRotation + partialTick * AgeOfSteam.Static.rad_to_degree(axle.myMechanicalBlock.internalVelocity) / AgeOfSteam.Static.TPS);
        stack.mulPose(Axis.ZP.rotationDegrees((float) rot));

        v = multiBufferSource.getBuffer(Static.ENTITY_SOLID_TRIANGLES.apply(tex));
        model.renderPart("crankshaft", stack, v, light, overlay);

        stack.popPose();
    }
}
