package advRocketry.mixins;

import advRocketry.ClientConfig;
import advRocketry.Dimension.Dimension;
import advRocketry.Render.SkyRenderer;
import advRocketry.Utils.ClientUtils;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(LevelRenderer.class)
public class MixinLevelRenderer {
    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void renderSky(Matrix4f frustumMatrix, Matrix4f projectionMatrix, float partialTick, Camera camera, boolean isFoggy, Runnable skyFogSetup, CallbackInfo ci) {
        Dimension dimension = ClientUtils.getPlayerDimension();
        if (dimension == null) return;
        if (dimension.hasCustomSky()) {
            SkyRenderer.INSTANCE.renderSky(projectionMatrix, frustumMatrix, partialTick);
            ci.cancel();
        }
    }
}
