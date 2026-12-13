package com.solegendary.reignofnether.unit.modelling.models;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.unit.modelling.animations.CobbleColossusAnimations;
import com.solegendary.reignofnether.unit.units.villagers.CobbleColossusUnit;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class CobbleColossusModel<T extends Entity> extends KeyframeHierarchicalModel<T> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "cobble_colossus"), "main");
	private final ModelPart root;
	private final ModelPart Body;
	private final ModelPart Flower;
	private final ModelPart Larm;
	private final ModelPart RArm;
	private final ModelPart Lleg;
	private final ModelPart RLeg;

	public CobbleColossusModel(ModelPart root) {
		this.root = root;
		this.Body = root.getChild("Body");
		this.Flower = this.Body.getChild("Flower");
		this.Larm = this.Body.getChild("Larm");
		this.RArm = this.Body.getChild("RArm");
		this.Lleg = root.getChild("Lleg");
		this.RLeg = root.getChild("RLeg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition Body = partdefinition.addOrReplaceChild("Body", CubeListBuilder.create().texOffs(140, 187).addBox(-1.5F, -27.0F, -26.0F, 4.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-23.5F, -53.0F, -24.0F, 48.0F, 48.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(0, 185).addBox(-13.0F, -5.0F, -3.0F, 27.0F, 10.0F, 13.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, -2.0F, 0.0F, 0.2618F, 0.0F, 0.0F));

		PartDefinition Flower = Body.addOrReplaceChild("Flower", CubeListBuilder.create(), PartPose.offset(-16.5F, -53.1116F, -17.6352F));

		PartDefinition Flower_r1 = Flower.addOrReplaceChild("Flower_r1", CubeListBuilder.create().texOffs(85, 105).addBox(-5.0F, -12.0F, -1.0F, 8.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.0F, 0.0F, 1.0F, 0.0F, -0.9599F, 0.0F));

		PartDefinition Flower_r2 = Flower.addOrReplaceChild("Flower_r2", CubeListBuilder.create().texOffs(85, 105).addBox(-5.0F, -12.0F, -1.0F, 8.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0F, 0.0F, 0.0F, 0.0F, 0.4363F, 0.0F));

		PartDefinition Larm = Body.addOrReplaceChild("Larm", CubeListBuilder.create().texOffs(160, 148).addBox(-1.0F, 62.297F, -11.0645F, 18.0F, 13.0F, 39.0F, new CubeDeformation(0.0F))
		.texOffs(0, 96).addBox(-1.0F, -4.703F, -11.0645F, 18.0F, 67.0F, 22.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(25.5F, -50.0F, 2.0F, -0.2618F, 0.0F, 0.0F));

		PartDefinition RArm = Body.addOrReplaceChild("RArm", CubeListBuilder.create().texOffs(160, 96).addBox(-13.0F, 58.7765F, -10.8978F, 18.0F, 13.0F, 39.0F, new CubeDeformation(0.0F))
		.texOffs(80, 96).addBox(-13.0F, -8.2235F, -10.8978F, 18.0F, 67.0F, 22.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-28.5F, -46.5F, 1.0F, -0.2618F, 0.0F, 0.0F));

		PartDefinition Lleg = partdefinition.addOrReplaceChild("Lleg", CubeListBuilder.create().texOffs(192, 0).addBox(-8.0F, -5.0F, -6.0F, 16.0F, 29.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offset(13.0F, 0.0F, 2.5F));

		PartDefinition RLeg = partdefinition.addOrReplaceChild("RLeg", CubeListBuilder.create().texOffs(80, 185).addBox(-8.0F, -6.0F, -8.0F, 17.0F, 29.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offset(-13.0F, 1.0F, 4.5F));

		return LayerDefinition.create(meshdefinition, 512, 512);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		CobbleColossusUnit colossus = (CobbleColossusUnit) entity;

		if (colossus.stopActiveAnimation) {
			colossus.stopActiveAnimation = false;
			colossus.activeAnimDef = null;
			colossus.activeAnimState = null;
			colossus.stopAllAnimations();
		}

		AttributeInstance ms = colossus.getAttribute(Attributes.MOVEMENT_SPEED);
		if (ms == null)
			return;
		float speed = (float) ms.getValue() * 10;

		// any once-off animation like attack
		if (colossus.activeAnimDef != null && colossus.activeAnimState != null && colossus.animateTicks > 0) {
			restartThenAnimate(colossus, colossus.activeAnimState, colossus.activeAnimDef, ageInTicks, colossus.getAnimationSpeed());
		}
		// walk animation
		else if (isWalking(entity, limbSwingAmount)) {
			restart(colossus, colossus.walkAnimState, ageInTicks);
			animateWalk(CobbleColossusAnimations.Walk, limbSwing, limbSwingAmount, speed, speed);
		}
		// idle animation
		else {
			restartThenAnimate(colossus, colossus.idleAnimState, CobbleColossusAnimations.Idle, ageInTicks);
		}
		finishPose(entity, ageInTicks);
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		Body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		Lleg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		RLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}

	@Override
	public ModelPart root() {
		return root;
	}
}
