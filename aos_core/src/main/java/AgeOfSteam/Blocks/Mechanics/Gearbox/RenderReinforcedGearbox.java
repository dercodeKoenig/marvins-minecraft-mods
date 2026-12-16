package AgeOfSteam.Blocks.Mechanics.Gearbox;

import AgeOfSteam.Main;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class RenderReinforcedGearbox extends RenderGearboxBase{
    public RenderReinforcedGearbox(BlockEntityRendererProvider.Context c) {
        super(c,
                ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/block/transmission_gear_reinforced.png"),
                ResourceLocation.fromNamespaceAndPath(Main.MODID, "objmodels/transmission_gear.obj")
        );
    }
}
