package AOSSteamEngine.Renderer;

import AOSSteamEngine.BlockEntities.EntitySteamEngine;
import AOSSteamEngine.Main;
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

public class RenderSteamEngine implements BlockEntityRenderer<EntitySteamEngine> {

    public static WavefrontObject model;
    public static ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/steam_engine.png");

    static {
        try {
            model = new WavefrontObject(ResourceLocation.fromNamespaceAndPath(Main.MODID, "models/block/steam_engine_parts.obj"));
        } catch (ModelFormatException e) {
            throw new RuntimeException(e);
        }
    }

    public RenderSteamEngine(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public AABB getRenderBoundingBox(EntitySteamEngine blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(3);
    }


    @Override
    public void render(EntitySteamEngine engine, float partialTick, PoseStack stack, MultiBufferSource multiBufferSource, int light, int overlay) {
        VertexConsumer v;
        stack.pushPose();
        stack.translate(0.5,0.5,0.5);

        Direction facing = engine.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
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

        double rot = directionMultiplier * (engine.myMechanicalBlock.currentRotation + partialTick * AgeOfSteam.Static.rad_to_degree(engine.myMechanicalBlock.internalVelocity) / AgeOfSteam.Static.TPS);

        float crankshaftR = 0.345f;
        double targetHeight = 0;
        double armLength = 0.88;
        double crankshaftX = Math.cos(rot / 180 * Math.PI) * crankshaftR - 2;
        double crankshaftY = Math.sin(rot / 180 * Math.PI) * crankshaftR;

        v = multiBufferSource.getBuffer(ARLib.obj.Static.ENTITY_SOLID_TRIANGLES.apply(tex));

        stack.pushPose();
        double b = Math.asin((crankshaftY - targetHeight) / armLength);
        stack.translate(crankshaftX,crankshaftY,0);
        stack.mulPose(Axis.ZP.rotation((float) -b ));
        model.renderPart("connecting_rod", stack, v, light, overlay);
        stack.popPose();

        v = multiBufferSource.getBuffer(RenderType.entitySolid(tex));

        stack.pushPose();
        double pistonX = Math.cos(b) * armLength + crankshaftX;
        stack.translate(pistonX,0,0);
        model.renderPart("piston", stack, v, light, overlay);
        stack.popPose();

        float eccentricR = 0.12f;
        double eccentricArmLength = 1.15;
        stack.pushPose();
        double eccentricX = Math.cos((rot+115) / 180 * Math.PI) * eccentricR - 2;
        double eccentricY = Math.sin((rot+115) / 180 * Math.PI) * eccentricR;
        double eb = Math.asin((eccentricY - targetHeight) / eccentricArmLength);
        stack.translate(eccentricX,eccentricY,0);
        stack.mulPose(Axis.ZP.rotation((float) -eb ));
        model.renderPart("eccentric_rod", stack, v, light, overlay);
        stack.popPose();

        stack.pushPose();
        double slideValveX = Math.cos(eb) * eccentricArmLength + eccentricX;
        stack.translate(slideValveX,0,0);
        model.renderPart("slide_valve", stack, v, light, overlay);
        stack.popPose();

        stack.popPose();
    }
}
