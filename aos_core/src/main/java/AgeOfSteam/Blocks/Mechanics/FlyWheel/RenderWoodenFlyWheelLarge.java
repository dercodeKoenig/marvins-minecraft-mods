package AgeOfSteam.Blocks.Mechanics.FlyWheel;

import AgeOfSteam.Blocks.Mechanics.Axle.EntityAxleBase;
import AgeOfSteam.Main;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

public class RenderWoodenFlyWheelLarge extends RenderFlyWheelBase {
    public RenderWoodenFlyWheelLarge(BlockEntityRendererProvider.Context c) {
        super(c,
                ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/planks.png"),
                ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/planks.png"),
                ResourceLocation.fromNamespaceAndPath(Main.MODID, "objmodels/flywheel_large.obj"),
                ResourceLocation.fromNamespaceAndPath(Main.MODID, "objmodels/axle.obj")
        );
    }


    @Override
    public AABB getRenderBoundingBox(EntityAxleBase tile) {
        return new AABB(tile.getBlockPos()).inflate(1);
    }
}