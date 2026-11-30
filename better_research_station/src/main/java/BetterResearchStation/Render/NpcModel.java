package BetterResearchStation.Render;

import BetterResearchStation.ResearcherNPC;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelPart;

public class NpcModel extends PlayerModel<ResearcherNPC> {

    public NpcModel(ModelPart root) {
        super(root, false);
    }

    public void setupAnim(ResearcherNPC entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        boolean sittingOnFloor = entity.getEntityData().get(ResearcherNPC.SITTING) && !entity.isPassenger();
        float swing = sittingOnFloor ? 0.0F : limbSwing;
        float swingAmount = sittingOnFloor ? 0.0F : limbSwingAmount;

        super.setupAnim(entity, swing, swingAmount, ageInTicks, netHeadYaw, headPitch);

        if (sittingOnFloor) {
            this.rightLeg.xRot = -1.4137167F;
            this.rightLeg.yRot = ((float) Math.PI / 10F);
            this.rightLeg.zRot = 0.07853982F;

            this.leftLeg.xRot = -1.4137167F;
            this.leftLeg.yRot = -((float) Math.PI / 10F);
            this.leftLeg.zRot = -0.07853982F;

            this.rightPants.copyFrom(this.rightLeg);
            this.leftPants.copyFrom(this.leftLeg);
        }
    }
}