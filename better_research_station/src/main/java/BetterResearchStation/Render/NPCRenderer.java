package BetterResearchStation.Render;

import BetterResearchStation.Main;
import BetterResearchStation.ResearcherNPC;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Items;

public class NPCRenderer extends MobRenderer<ResearcherNPC, HumanoidModel<ResearcherNPC>> {
    public NPCRenderer(EntityRendererProvider.Context context) {
        super(context, new NpcModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        this.addLayer(new NpcItemInHandLayer<>(this, context.getItemInHandRenderer()));
        this.addLayer(new HumanoidArmorLayer<>(this,
                new NpcArmorModel(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new NpcArmorModel(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                context.getModelManager()
        ));
    }

    @Override
    public ResourceLocation getTextureLocation(ResearcherNPC entity) {
        ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(Main.MODID, "textures/entity/researcher.png");
        return tex;
    }

    @Override
    protected void scale(ResearcherNPC entity, PoseStack poseStack, float partialTickTime) {
        if (entity.getEntityData().get(ResearcherNPC.SITTING) && !entity.isPassenger()) {
            poseStack.translate(0.0D, 0.55D, 0.0D);
        }
        float f = 0.9375F;
        poseStack.scale(f, f, f);
    }

    @Override
    public void render(ResearcherNPC entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        model.attackTime = entity.getAttackAnim(partialTicks);

        HumanoidModel.ArmPose mainPose = HumanoidModel.ArmPose.EMPTY;
        if (!entity.getMainHandItem().isEmpty()) {
            if (entity.isUsingItem() && entity.getUsedItemHand() == InteractionHand.MAIN_HAND && entity.getUseItem().is(Items.SPYGLASS)) {
                mainPose = HumanoidModel.ArmPose.SPYGLASS;
            } else {
                mainPose = HumanoidModel.ArmPose.ITEM;
            }
        }

        HumanoidModel.ArmPose offPose = HumanoidModel.ArmPose.EMPTY;
        if (!entity.getOffhandItem().isEmpty()) {
            if (entity.isUsingItem() && entity.getUsedItemHand() == InteractionHand.OFF_HAND && entity.getUseItem().is(Items.SPYGLASS)) {
                offPose = HumanoidModel.ArmPose.SPYGLASS;
            } else {
                offPose = HumanoidModel.ArmPose.ITEM;
            }
        }

        if (entity.getEntityData().get(ResearcherNPC.READING_BOOK))
            mainPose = HumanoidModel.ArmPose.CROSSBOW_HOLD;

        if (entity.getMainArm() == HumanoidArm.RIGHT) {
            model.rightArmPose = mainPose;
            model.leftArmPose = offPose;
        } else {
            model.leftArmPose = mainPose;
            model.rightArmPose = offPose;
        }

        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }
}