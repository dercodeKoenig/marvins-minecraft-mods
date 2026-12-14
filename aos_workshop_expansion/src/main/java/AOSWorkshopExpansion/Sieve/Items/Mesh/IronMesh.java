package AOSWorkshopExpansion.Sieve.Items.Mesh;

import AOSWorkshopExpansion.Main;
import net.minecraft.resources.ResourceLocation;

public class IronMesh extends ItemMesh{
    public static ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/item/iron_mesh.png");
    public ResourceLocation getTexture(){
        return texture;
    }
}
