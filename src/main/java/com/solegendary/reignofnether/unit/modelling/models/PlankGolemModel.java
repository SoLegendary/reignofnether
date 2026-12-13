package com.solegendary.reignofnether.unit.modelling.models;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.unit.modelling.animations.PlankGolemAnimations;
import com.solegendary.reignofnether.unit.units.villagers.PlankGolemUnit;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class PlankGolemModel<T extends Entity> extends KeyframeHierarchicalModel<T> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "plank_golem"), "main");
	private final ModelPart root;
	private final ModelPart Body;
	private final ModelPart Arrows;
	private final ModelPart RightLeg;
	private final ModelPart LeftLeg;

	public PlankGolemModel(ModelPart root) {
		this.root = root;
		this.Body = root.getChild("Body");
		this.Arrows = this.Body.getChild("Arrows");
		this.RightLeg = root.getChild("RightLeg");
		this.LeftLeg = root.getChild("LeftLeg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition Body = partdefinition.addOrReplaceChild("Body", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -5.0F, -5.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
				.texOffs(24, 29).addBox(-1.0F, 1.0F, -9.0F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 15.0F, 0.0F));

		PartDefinition Arrows = Body.addOrReplaceChild("Arrows", CubeListBuilder.create(), PartPose.offset(0.0F, -7.5F, 0.25F));

		PartDefinition cube_r1 = Arrows.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(0, 20).addBox(-4.5F, -4.5F, 0.0F, 9.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.7854F, 0.0F));

		PartDefinition cube_r2 = Arrows.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(0, 20).addBox(-4.5F, -4.5F, 0.0F, 9.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.7854F, 0.0F));

		PartDefinition RightLeg = partdefinition.addOrReplaceChild("RightLeg", CubeListBuilder.create().texOffs(12, 29).addBox(-1.5F, 0.25F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(2.5F, 19.75F, 0.5F));

		PartDefinition LeftLeg = partdefinition.addOrReplaceChild("LeftLeg", CubeListBuilder.create().texOffs(0, 29).addBox(-1.5F, 0.25F, -1.5F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.5F, 19.75F, 0.5F));

		return LayerDefinition.create(meshdefinition, 64, 64);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		PlankGolemUnit golem = (PlankGolemUnit) entity;

		if (golem.stopActiveAnimation) {
			golem.stopActiveAnimation = false;
			golem.activeAnimDef = null;
			golem.activeAnimState = null;
			golem.stopAllAnimations();
		}

		AttributeInstance ms = golem.getAttribute(Attributes.MOVEMENT_SPEED);
		if (ms == null)
			return;
		float speed = (float) ms.getValue() * 10;

		// any once-off animation like attack
		if (golem.activeAnimDef != null && golem.activeAnimState != null && golem.animateTicks > 0) {
			restartThenAnimate(golem, golem.activeAnimState, golem.activeAnimDef, ageInTicks, golem.getAnimationSpeed());
		}
		// walk animation
		else if (isWalking(entity, limbSwingAmount)) {
			restart(golem, golem.walkAnimState, ageInTicks);
			animateWalk(PlankGolemAnimations.Walk, limbSwing, limbSwingAmount, speed, speed);
		}
		// idle animation
		else {
			restartThenAnimate(golem, golem.idleAnimState, PlankGolemAnimations.Idle, ageInTicks);
		}
		finishPose(entity, ageInTicks);
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		Body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		RightLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		LeftLeg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}

	@Override
	public ModelPart root() {
		return root;
	}
}
