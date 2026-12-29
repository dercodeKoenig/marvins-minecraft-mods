package AgeOfSteam.Blocks.Mechanics.Axle;

import AgeOfSteam.Main;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderReinforcedAxle extends RenderAxle {

    public RenderReinforcedAxle(BlockEntityRendererProvider.Context c) {
        super(c,
                ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/axle_reinforced.png"),
                ResourceLocation.fromNamespaceAndPath(Main.MODID, "objmodels/axle.obj")
        );
    }
}