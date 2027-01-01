package com.solegendary.reignofnether.unit.modelling.models;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.unit.modelling.animations.SculkGrovetenderAnimations;
import com.solegendary.reignofnether.unit.units.monsters.SculkGrovetenderUnit;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class SculkGrovetenderModel<T extends Entity> extends KeyframeHierarchicalModel<T> {

	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "sculk_grovetender_layer"), "main");
	private final ModelPart body;
	private final ModelPart torso;
	private final ModelPart upperchest;
	private final ModelPart head;
	private final ModelPart eyes;
	private final ModelPart beard;
	private final ModelPart topRightTendril;
	private final ModelPart topLeftTendril;
	private final ModelPart sideRightTendril;
	private final ModelPart sideLeftTendril;
	private final ModelPart leftUpperTendril;
	private final ModelPart rightUpperTendril;
	private final ModelPart leftMiddleTendril;
	private final ModelPart rightMiddleTendril;
	private final ModelPart leftLowermidTendril;
	private final ModelPart rightLowermidTendril;
	private final ModelPart leftTopBackTendril;
	private final ModelPart rightTopBackTendril;
	private final ModelPart rightMiddleBackTendril;
	private final ModelPart leftMiddleBackTendril;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart leftLowerTendril;
	private final ModelPart rightLowerTendril;
	private final ModelPart leftLowerBackTendril;
	private final ModelPart rightLowerBackTendril;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	public SculkGrovetenderModel(ModelPart root) {
		this.body = root.getChild("body");
		this.torso = this.body.getChild("torso");
		this.upperchest = this.torso.getChild("upperchest");
		this.head = this.upperchest.getChild("head");
		this.eyes = this.head.getChild("eyes");
		this.beard = this.head.getChild("beard");
		this.topRightTendril = this.head.getChild("top_right_tendril");
		this.topLeftTendril = this.head.getChild("top_left_tendril");
		this.sideRightTendril = this.head.getChild("side_right_tendril");
		this.sideLeftTendril = this.head.getChild("side_left_tendril");
		this.leftUpperTendril = this.upperchest.getChild("left_upper_tendril");
		this.rightUpperTendril = this.upperchest.getChild("right_upper_tendril");
		this.leftMiddleTendril = this.upperchest.getChild("left_middle_tendril");
		this.rightMiddleTendril = this.upperchest.getChild("right_middle_tendril");
		this.leftLowermidTendril = this.upperchest.getChild("left_lowermid_tendril");
		this.rightLowermidTendril = this.upperchest.getChild("right_lowermid_tendril");
		this.leftTopBackTendril = this.upperchest.getChild("left_top_back_tendril");
		this.rightTopBackTendril = this.upperchest.getChild("right_top_back_tendril");
		this.rightMiddleBackTendril = this.upperchest.getChild("right_middle_back_tendril");
		this.leftMiddleBackTendril = this.upperchest.getChild("left_middle_back_tendril");
		this.rightArm = this.torso.getChild("right_arm");
		this.leftArm = this.torso.getChild("left_arm");
		this.leftLowerTendril = this.torso.getChild("left_lower_tendril");
		this.rightLowerTendril = this.torso.getChild("right_lower_tendril");
		this.leftLowerBackTendril = this.torso.getChild("left_lower_back_tendril");
		this.rightLowerBackTendril = this.torso.getChild("right_lower_back_tendril");
		this.rightLeg = this.body.getChild("right_leg");
		this.leftLeg = this.body.getChild("left_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.5F));

		PartDefinition torso = body.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(0, 20).addBox(-6.5F, -12.0F, -5.0F, 13.0F, 12.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -16.0F, 0.5F, -0.0873F, 0.0F, 0.0F));

		PartDefinition upperchest = torso.addOrReplaceChild("upperchest", CubeListBuilder.create().texOffs(0, 0).addBox(-7.5F, -9.3F, -11.3F, 15.0F, 9.0F, 11.0F, new CubeDeformation(0.3F))
		.texOffs(52, 11).addBox(-7.5F, 0.3F, -11.3F, 15.0F, 4.0F, 3.0F, new CubeDeformation(0.3F)), PartPose.offsetAndRotation(0.0F, -12.0F, 5.0F, 0.0873F, 0.0F, 0.0F));

		PartDefinition head = upperchest.addOrReplaceChild("head", CubeListBuilder.create().texOffs(46, 20).addBox(-5.0F, -10.0F, -4.5F, 10.0F, 10.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(90, 0).addBox(-5.0F, -10.0F, -4.5F, 10.0F, 9.0F, 3.0F, new CubeDeformation(0.5F))
		.texOffs(74, 70).addBox(-5.0F, -10.0F, 3.5F, 10.0F, 9.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -9.0F, -9.8F, -0.1745F, 0.0F, 0.0F));

		PartDefinition eyes = head.addOrReplaceChild("eyes", CubeListBuilder.create().texOffs(55, 39).addBox(-4.0F, -2.0F, -1.0F, 8.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -5.0F, -3.6F));

		PartDefinition beard = head.addOrReplaceChild("beard", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, -4.5F));

		PartDefinition beardR1 = beard.addOrReplaceChild("beard_r1", CubeListBuilder.create().texOffs(82, 29).addBox(-5.0F, 0.0F, 0.0F, 10.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1745F, 0.0F, 0.0F));

		PartDefinition topRightTendril = head.addOrReplaceChild("top_right_tendril", CubeListBuilder.create(), PartPose.offset(-3.0F, -10.0F, -1.5F));

		PartDefinition topRightTendrilR1 = topRightTendril.addOrReplaceChild("top_right_tendril_r1", CubeListBuilder.create().texOffs(64, 106).addBox(-3.127F, -9.5167F, 0.7158F, 6.0F, 10.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.5236F, 0.1309F, -0.2618F));

		PartDefinition topLeftTendril = head.addOrReplaceChild("top_left_tendril", CubeListBuilder.create(), PartPose.offset(3.0F, -10.0F, -1.5F));

		PartDefinition topLeftTendrilR1 = topLeftTendril.addOrReplaceChild("top_left_tendril_r1", CubeListBuilder.create().texOffs(106, 71).addBox(-2.873F, -9.5167F, 0.7158F, 6.0F, 10.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.5236F, -0.1309F, 0.2618F));

		PartDefinition sideRightTendril = head.addOrReplaceChild("side_right_tendril", CubeListBuilder.create(), PartPose.offset(-5.0F, -4.0F, -0.5F));

		PartDefinition sideRightTendrilR1 = sideRightTendril.addOrReplaceChild("side_right_tendril_r1", CubeListBuilder.create().texOffs(50, 106).addBox(-7.0668F, -7.0046F, 0.1183F, 7.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.0873F, 0.6981F, -0.0436F));

		PartDefinition sideLeftTendril = head.addOrReplaceChild("side_left_tendril", CubeListBuilder.create(), PartPose.offset(5.0F, -4.0F, -0.5F));

		PartDefinition sideLeftTendrilR1 = sideLeftTendril.addOrReplaceChild("side_left_tendril_r1", CubeListBuilder.create().texOffs(104, 29).addBox(0.0668F, -7.0046F, 0.1183F, 7.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.0873F, -0.6981F, 0.0436F));

		PartDefinition leftUpperTendril = upperchest.addOrReplaceChild("left_upper_tendril", CubeListBuilder.create(), PartPose.offset(6.5F, -9.0F, -2.3F));

		PartDefinition leftBodytendrilsR1 = leftUpperTendril.addOrReplaceChild("left_bodytendrils_r1", CubeListBuilder.create().texOffs(32, 104).addBox(0.5F, -7.0F, -2.0F, 0.0F, 7.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1745F, 0.1745F, 0.1745F));

		PartDefinition rightUpperTendril = upperchest.addOrReplaceChild("right_upper_tendril", CubeListBuilder.create(), PartPose.offset(-6.5F, -9.0F, -2.3F));

		PartDefinition rightBodytendrilsR1 = rightUpperTendril.addOrReplaceChild("right_bodytendrils_r1", CubeListBuilder.create().texOffs(22, 97).addBox(-0.5F, -7.0F, -2.0F, 0.0F, 7.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1745F, -0.1745F, -0.1745F));

		PartDefinition leftMiddleTendril = upperchest.addOrReplaceChild("left_middle_tendril", CubeListBuilder.create(), PartPose.offset(7.0F, -7.0F, -0.3F));

		PartDefinition leftMiddleBodytendrilsR1 = leftMiddleTendril.addOrReplaceChild("left_middle_bodytendrils_r1", CubeListBuilder.create().texOffs(48, 70).addBox(0.0F, -8.0F, 0.0F, 0.0F, 12.0F, 13.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, -0.0436F, 0.3054F, 0.0873F));

		PartDefinition rightMiddleTendril = upperchest.addOrReplaceChild("right_middle_tendril", CubeListBuilder.create(), PartPose.offset(-7.0F, -7.0F, -0.3F));

		PartDefinition rightMiddleBodytendrilsR1 = rightMiddleTendril.addOrReplaceChild("right_middle_bodytendrils_r1", CubeListBuilder.create().texOffs(48, 36).addBox(0.0F, -8.0F, 0.0F, 0.0F, 12.0F, 13.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, -0.0436F, -0.3054F, -0.0873F));

		PartDefinition leftLowermidTendril = upperchest.addOrReplaceChild("left_lowermid_tendril", CubeListBuilder.create(), PartPose.offset(6.5F, -1.0F, -0.3F));

		PartDefinition leftLowermidBodytendrilsR1 = leftLowermidTendril.addOrReplaceChild("left_lowermid_bodytendrils_r1", CubeListBuilder.create().texOffs(0, 71).addBox(0.0F, -4.0F, 0.0F, 0.0F, 7.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.0436F, 0.1745F, 0.1745F));

		PartDefinition rightLowermidTendril = upperchest.addOrReplaceChild("right_lowermid_tendril", CubeListBuilder.create(), PartPose.offset(-6.5F, -1.0F, -0.3F));

		PartDefinition rightLowermidBodytendrilsR1 = rightLowermidTendril.addOrReplaceChild("right_lowermid_bodytendrils_r1", CubeListBuilder.create().texOffs(22, 71).addBox(0.0F, -4.0F, 0.0F, 0.0F, 7.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.0436F, -0.1745F, -0.1745F));

		PartDefinition leftTopBackTendril = upperchest.addOrReplaceChild("left_top_back_tendril", CubeListBuilder.create(), PartPose.offset(1.0F, -9.5F, -0.3F));

		PartDefinition leftTopBackTendrilR1 = leftTopBackTendril.addOrReplaceChild("left_top_back_tendril_r1", CubeListBuilder.create().texOffs(53, 0).addBox(0.0F, 0.0F, 0.0F, 7.0F, 0.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3054F, 0.0873F, 0.6109F));

		PartDefinition rightTopBackTendril = upperchest.addOrReplaceChild("right_top_back_tendril", CubeListBuilder.create(), PartPose.offset(-1.0F, -9.5F, -0.3F));

		PartDefinition rightTopBackTendrilR1 = rightTopBackTendril.addOrReplaceChild("right_top_back_tendril_r1", CubeListBuilder.create().texOffs(74, 49).addBox(-7.0F, 0.0F, 0.0F, 7.0F, 0.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3054F, -0.0873F, -0.6109F));

		PartDefinition rightMiddleBackTendril = upperchest.addOrReplaceChild("right_middle_back_tendril", CubeListBuilder.create(), PartPose.offset(-1.0F, -2.5F, -0.3F));

		PartDefinition rightMiddleBackTendrilR1 = rightMiddleBackTendril.addOrReplaceChild("right_middle_back_tendril_r1", CubeListBuilder.create().texOffs(49, 61).addBox(-6.0F, 0.0F, 0.0F, 6.0F, 0.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1745F, -0.0873F, -0.5236F));

		PartDefinition leftMiddleBackTendril = upperchest.addOrReplaceChild("left_middle_back_tendril", CubeListBuilder.create(), PartPose.offset(1.0F, -2.5F, -0.3F));

		PartDefinition leftMiddleBackTendrilR1 = leftMiddleBackTendril.addOrReplaceChild("left_middle_back_tendril_r1", CubeListBuilder.create().texOffs(75, 38).addBox(0.0F, 0.0F, 0.0F, 6.0F, 0.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.1745F, 0.0873F, 0.5236F));

		PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 99).addBox(-6.0F, 18.5F, 3.0F, 6.0F, 6.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(24, 42).addBox(-6.0F, -5.5F, -3.0F, 6.0F, 30.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-7.7F, -14.0F, -1.3F, 0.0873F, 0.0F, 0.0F));

		PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(0, 42).addBox(0.0F, -5.5F, -3.0F, 6.0F, 30.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(44, 95).addBox(0.0F, 18.5F, 3.0F, 6.0F, 6.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(7.7F, -14.0F, -1.3F, 0.0873F, 0.0F, 0.0F));

		PartDefinition leftLowerTendril = torso.addOrReplaceChild("left_lower_tendril", CubeListBuilder.create(), PartPose.offset(6.5F, -6.0F, 4.7F));

		PartDefinition leftLowerBodytendrilsR1 = leftLowerTendril.addOrReplaceChild("left_lower_bodytendrils_r1", CubeListBuilder.create().texOffs(22, 81).addBox(0.0F, -4.0F, 0.0F, 0.0F, 5.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.0436F, 0.0873F, 0.0873F));

		PartDefinition rightLowerTendril = torso.addOrReplaceChild("right_lower_tendril", CubeListBuilder.create(), PartPose.offset(-6.5F, -6.0F, 4.7F));

		PartDefinition rightLowerBodytendrilsR1 = rightLowerTendril.addOrReplaceChild("right_lower_bodytendrils_r1", CubeListBuilder.create().texOffs(0, 81).mirror().addBox(0.0F, -4.0F, 0.0F, 0.0F, 5.0F, 11.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.0436F, -0.0873F, -0.0873F));

		PartDefinition leftLowerBackTendril = torso.addOrReplaceChild("left_lower_back_tendril", CubeListBuilder.create(), PartPose.offset(1.5F, -9.5F, 5.0F));

		PartDefinition leftLowerBackTendrilR1 = leftLowerBackTendril.addOrReplaceChild("left_lower_back_tendril_r1", CubeListBuilder.create().texOffs(82, 18).addBox(0.0F, 0.0F, 0.0F, 5.0F, 0.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0873F, 0.0873F, 0.5672F));

		PartDefinition rightLowerBackTendril = torso.addOrReplaceChild("right_lower_back_tendril", CubeListBuilder.create(), PartPose.offset(-1.5F, -9.5F, 5.0F));

		PartDefinition rightLowerBackTendrilR1 = rightLowerBackTendril.addOrReplaceChild("right_lower_back_tendril_r1", CubeListBuilder.create().texOffs(94, 59).addBox(-5.0F, 0.0F, 0.0F, 5.0F, 0.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0873F, -0.0873F, -0.5672F));

		PartDefinition rightLeg = body.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(74, 85).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-4.0F, -16.0F, 0.0F));

		PartDefinition leftLeg = body.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(94, 85).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 16.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(4.0F, -16.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 128, 128);
	}

	@Override
	public ModelPart root() {
		return this.body;
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		this.root().getAllParts().forEach(ModelPart::resetPose);
		SculkGrovetenderUnit sculkGrovetender = ((SculkGrovetenderUnit) entity);

		if (sculkGrovetender.stopActiveAnimation) {
			sculkGrovetender.stopActiveAnimation = false;
			sculkGrovetender.activeAnimDef = null;
			sculkGrovetender.activeAnimState = null;
			sculkGrovetender.stopAllAnimations();
		}

		AttributeInstance ms = sculkGrovetender.getAttribute(Attributes.MOVEMENT_SPEED);
		if (ms == null)
			return;
		float speed = (float) ms.getValue() * 10;

		// any once-off animation like attack or cast spell
		if (sculkGrovetender.activeAnimDef != null && sculkGrovetender.activeAnimState != null && sculkGrovetender.animateTicks > 0) {
			restartThenAnimate(sculkGrovetender, sculkGrovetender.activeAnimState, sculkGrovetender.activeAnimDef, ageInTicks, sculkGrovetender.getAnimationSpeed());
		}
		// walk animation
		else if (isWalking(entity, limbSwingAmount)) {
			restart(sculkGrovetender, sculkGrovetender.walkAnimState, ageInTicks);
			animateWalk(SculkGrovetenderAnimations.WALK, limbSwing, limbSwingAmount, speed, speed);
		}
		// idle animation
		else {
			restartThenAnimate(sculkGrovetender, sculkGrovetender.idleAnimState, SculkGrovetenderAnimations.IDLE, ageInTicks);
		}
		finishPose(entity, ageInTicks);
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}
