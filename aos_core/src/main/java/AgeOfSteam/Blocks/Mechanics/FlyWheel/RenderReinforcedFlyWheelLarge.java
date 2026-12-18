package AgeOfSteam.Blocks.Mechanics.FlyWheel;

import AgeOfSteam.Blocks.Mechanics.Axle.EntityAxleBase;
import AgeOfSteam.Main;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

public class RenderReinforcedFlyWheelLarge extends RenderFlyWheelBase {
    public RenderReinforcedFlyWheelLarge(BlockEntityRendererProvider.Context c) {
        super(c,
                ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/flywheel_large_reinforced.png"),
                ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/axle_reinforced.png"),
                ResourceLocation.fromNamespaceAndPath(Main.MODID, "objmodels/flywheel_large_reinforced.obj"),
                ResourceLocation.fromNamespaceAndPath(Main.MODID, "objmodels/axle.obj")
        );
    }


    @Override
    public AABB getRenderBoundingBox(EntityAxleBase tile) {
        return new AABB(tile.getBlockPos()).inflate(1);
    }
}