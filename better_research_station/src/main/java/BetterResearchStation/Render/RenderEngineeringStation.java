package BetterResearchStation.Render;

import BetterResearchStation.BlockEntities.EntityEngineeringStation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.event.ScreenEvent;

public class RenderEngineeringStation implements BlockEntityRenderer<EntityEngineeringStation> {

    public RenderEngineeringStation(BlockEntityRendererProvider.Context ctx) {

    }

    @Override
    public void render(EntityEngineeringStation station, float v, PoseStack stack, MultiBufferSource multiBufferSource, int light, int overlay) {
        stack.pushPose();
        Direction facing = station.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        stack.translate(0.5f,0.5f,0.5f);
        if (facing == Direction.NORTH)
            stack.mulPose(Axis.YP.rotationDegrees(0));
        if (facing == Direction.WEST)
            stack.mulPose(Axis.YP.rotationDegrees(90));
        if (facing == Direction.SOUTH)
            stack.mulPose(Axis.YP.rotationDegrees(180));
        if (facing == Direction.EAST)
            stack.mulPose(Axis.YP.rotationDegrees(270));
        stack.translate(-0.5f,-0.5f,-0.5f);
        stack.translate(0.22f, 1, 0.25f);
        for (int i = 0; i < station.inventory.getSlots(); i++) {
            float x = (float) (0.25f * (i % 3));
            float z = (float) (0.25f * (i / 3));
            stack.pushPose();
            stack.translate(x, 0.02f, z);
            stack.mulPose(Axis.XN.rotationDegrees(90));
            stack.scale(0.2f, 0.2f, 0.2f);
            Minecraft.getInstance().getItemRenderer().renderStatic(station.inventory.getStackInSlot(i), ItemDisplayContext.FIXED, light, overlay, stack, multiBufferSource, station.getLevel(), 0);
            stack.popPose();
        }
        stack.popPose();
    }
}
