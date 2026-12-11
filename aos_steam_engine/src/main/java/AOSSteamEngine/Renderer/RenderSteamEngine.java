package AOSSteamEngine.Renderer;

import AOSSteamEngine.BlockEntities.EntitySteamEngine;
import AOSSteamEngine.Main;
import ARLib.obj.ModelFormatException;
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
    public void render(EntitySteamEngine engine, float partialTick, PoseStack stack, MultiBufferSource multiBufferSource, int light, int overlay) {
        VertexConsumer v;

        Direction facing = engine.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        float facingRot = 0;
        if (facing == Direction.SOUTH)
            facingRot = 0;
        if (facing == Direction.NORTH)
            facingRot = 180;
        if (facing == Direction.EAST)
            facingRot = 90;
        if (facing == Direction.WEST)
            facingRot = 270;

        stack.mulPose(Axis.YP.rotationDegrees(facingRot));

        v = multiBufferSource.getBuffer(RenderType.entitySolid(tex));
        model.renderPart("piston", stack, v, light, overlay);

    }
}
