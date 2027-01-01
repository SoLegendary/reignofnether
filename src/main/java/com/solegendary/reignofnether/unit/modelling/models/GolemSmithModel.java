package com.solegendary.reignofnether.unit.modelling.models;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.unit.modelling.animations.GolemSmithAnimations;
import com.solegendary.reignofnether.unit.units.villagers.GolemSmithUnit;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class GolemSmithModel<T extends Entity> extends KeyframeHierarchicalModel<T> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "golem_smith"), "main");
	private final ModelPart root;
	private final ModelPart Base;
	private final ModelPart Body;
	private final ModelPart Cape;
	private final ModelPart Head;
	private final ModelPart Leye;
	private final ModelPart Leyeris;
	private final ModelPart Reye;
	private final ModelPart Reyeris;
	private final ModelPart Brow;
	private final ModelPart Mouth;
	private final ModelPart LeftrArm;
	private final ModelPart Hammer;
	private final ModelPart RightArm;
	private final ModelPart RBag;
	private final ModelPart LBag;
	private final ModelPart RightLeg;
	private final ModelPart LeftLeg;

	public GolemSmithModel(ModelPart root) {
		this.root = root;
		this.Base = root.getChild("Base");
		this.Body = this.Base.getChild("Body");
		this.Cape = this.Body.getChild("Cape");
		this.Head = this.Body.getChild("Head");
		this.Leye = this.Head.getChild("Leye");
		this.Leyeris = this.Leye.getChild("Leyeris");
		this.Reye = this.Head.getChild("Reye");
		this.Reyeris = this.Reye.getChild("Reyeris");
		this.Brow = this.Head.getChild("Brow");
		this.Mouth = this.Head.getChild("Mouth");
		this.LeftrArm = this.Body.getChild("LeftrArm");
		this.Hammer = this.LeftrArm.getChild("Hammer");
		this.RightArm = this.Body.getChild("RightArm");
		this.RBag = this.Body.getChild("RBag");
		this.LBag = this.Body.getChild("LBag");
		this.RightLeg = this.Base.getChild("RightLeg");
		this.LeftLeg = this.Base.getChild("LeftLeg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition Base = partdefinition.addOrReplaceChild("Base", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition Body = Base.addOrReplaceChild("Body", CubeListBuilder.create().texOffs(0, 36).addBox(-3.0F, -12.0F, -3.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(32, 0).addBox(-3.0F, -11.5F, -3.0F, 8.0F, 19.0F, 4.0F, new CubeDeformation(0.5F))
		.texOffs(24, 38).addBox(-3.5F, -12.5F, -4.0F, 9.0F, 1.0F, 7.0F, new CubeDeformation(0.25F)), PartPose.offsetAndRotation(-1.25F, -12.0F, 0.75F, 0.0F, -0.2618F, 0.0F));

		PartDefinition Cape = Body.addOrReplaceChild("Cape", CubeListBuilder.create().texOffs(24, 46).addBox(-4.0F, 0.0F, -0.5F, 8.0F, 19.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(1.0F, -11.5F, 2.0F));

		PartDefinition Head = Body.addOrReplaceChild("Head", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -10.0F, -4.0F, 8.0F, 10.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(16, 52).addBox(0.0F, -3.0F, -6.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 18).addBox(-3.0F, -10.0F, -4.0F, 8.0F, 10.0F, 8.0F, new CubeDeformation(0.5F)), PartPose.offsetAndRotation(0.0F, -12.0F, -1.0F, 0.0F, 0.2618F, 0.0F));

		PartDefinition Leye = Head.addOrReplaceChild("Leye", CubeListBuilder.create().texOffs(81, 7).addBox(-1.0F, -0.5F, 0.5F, 2.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(3.0F, -3.5F, -4.51F));

		PartDefinition Leyeris = Leye.addOrReplaceChild("Leyeris", CubeListBuilder.create().texOffs(81, 9).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(-0.5F, 0.0F, 0.499F));

		PartDefinition Reye = Head.addOrReplaceChild("Reye", CubeListBuilder.create().texOffs(77, 7).addBox(-1.0F, -0.5F, 0.0F, 2.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.0F, -3.5F, -4.01F));

		PartDefinition Reyeris = Reye.addOrReplaceChild("Reyeris", CubeListBuilder.create().texOffs(78, 9).addBox(0.0F, -0.5F, 0.0F, 1.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, -0.001F));

		PartDefinition Brow = Head.addOrReplaceChild("Brow", CubeListBuilder.create(), PartPose.offsetAndRotation(1.0F, -4.5F, -4.001F, 0.0F, 0.0F, -0.0873F));

		PartDefinition Brow_r1 = Brow.addOrReplaceChild("Brow_r1", CubeListBuilder.create().texOffs(76, 11).addBox(-4.0F, -0.5F, 0.0F, 8.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -0.3F, -0.011F, 0.0F, 0.0F, -0.0436F));

		PartDefinition Mouth = Head.addOrReplaceChild("Mouth", CubeListBuilder.create().texOffs(78, 12).addBox(-2.0F, -1.0F, 0.0F, 5.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(1.0F, -1.5F, -4.001F));

		PartDefinition LeftrArm = Body.addOrReplaceChild("LeftrArm", CubeListBuilder.create().texOffs(0, 52).addBox(-1.0F, -1.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(62, 16).addBox(-1.0F, -1.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.5F)), PartPose.offsetAndRotation(6.0F, -11.0F, -1.0F, 0.2355F, -0.3829F, -0.3076F));

		PartDefinition Hammer = LeftrArm.addOrReplaceChild("Hammer", CubeListBuilder.create().texOffs(42, 46).addBox(-2.25F, -4.0F, -9.0F, 5.0F, 7.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(32, 23).addBox(-0.25F, -1.0F, -10.0F, 1.0F, 1.0F, 14.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0F, 10.0F, -1.0F, 0.1309F, 0.0F, 0.0F));

		PartDefinition RightArm = Body.addOrReplaceChild("RightArm", CubeListBuilder.create().texOffs(56, 0).addBox(-1.0F, -1.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(64, 32).addBox(-1.0F, -1.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.5F)), PartPose.offsetAndRotation(-8.0F, -9.0F, -1.25F, 0.0F, 0.0F, -0.4363F));

		PartDefinition RBag = Body.addOrReplaceChild("RBag", CubeListBuilder.create(), PartPose.offset(6.0455F, 1.4981F, -2.9235F));

		PartDefinition RBag_r1 = RBag.addOrReplaceChild("RBag_r1", CubeListBuilder.create().texOffs(16, 66).addBox(-1.0F, -2.0F, -1.0F, 5.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.0455F, -0.4981F, -1.0765F, -0.0873F, -0.829F, 0.0F));

		PartDefinition LBag = Body.addOrReplaceChild("LBag", CubeListBuilder.create(), PartPose.offset(-4.0455F, 1.4981F, -2.9235F));

		PartDefinition LBag_r1 = LBag.addOrReplaceChild("LBag_r1", CubeListBuilder.create().texOffs(64, 48).addBox(-4.0F, -2.0F, -1.0F, 5.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0455F, -0.4981F, -1.0765F, -0.0873F, 0.829F, 0.0F));

		PartDefinition RightLeg = Base.addOrReplaceChild("RightLeg", CubeListBuilder.create().texOffs(42, 59).addBox(-1.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(-3.0F, -12.0F, 0.0F));

		PartDefinition LeftLeg = Base.addOrReplaceChild("LeftLeg", CubeListBuilder.create().texOffs(58, 59).addBox(-1.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(1.0F, -12.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 128, 128);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		GolemSmithUnit smith = (GolemSmithUnit) entity;

		if (smith.stopActiveAnimation) {
			smith.stopActiveAnimation = false;
			smith.activeAnimDef = null;
			smith.activeAnimState = null;
			smith.stopAllAnimations();
		}

		AttributeInstance ms = smith.getAttribute(Attributes.MOVEMENT_SPEED);
		if (ms == null)
			return;
		float speed = (float) ms.getValue() * 10;

		// any once-off animation like attack
		if (smith.activeAnimDef != null && smith.activeAnimState != null && smith.animateTicks > 0) {
			restartThenAnimate(smith, smith.activeAnimState, smith.activeAnimDef, ageInTicks, smith.getAnimationSpeed());
		}
		// hammering on a golem structure (iron golem or cobble colossus) it's currently building/repairing
		else if (smith.getBuildRepairGoal() != null && smith.getBuildRepairGoal().isBuilding()) {
			restartThenAnimate(smith, smith.buildColossusAnimState, GolemSmithAnimations.Repair_Loop, ageInTicks);
		}
		// walk animation
		else if (isWalking(entity, limbSwingAmount)) {
			restart(smith, smith.walkAnimState, ageInTicks);
			animateWalk(GolemSmithAnimations.Walk, limbSwing, limbSwingAmount, speed, speed);
		}
		// idle animation
		else {
			restartThenAnimate(smith, smith.idleAnimState, GolemSmithAnimations.Idle, ageInTicks);
		}
		finishPose(entity, ageInTicks);
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		Base.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}

	@Override
	public ModelPart root() {
		return root;
	}
}
