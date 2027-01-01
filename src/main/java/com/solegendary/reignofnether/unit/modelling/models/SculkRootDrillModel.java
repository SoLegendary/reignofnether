package com.solegendary.reignofnether.unit.modelling.models;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.solegendary.reignofnether.ReignOfNether;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

public class SculkRootDrillModel<T extends Entity> extends EntityModel<T> {

	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "sculk_root_drill_layer"), "main");
	private final ModelPart core;
	private final ModelPart rightTendril;
	private final ModelPart frontTendril;
	private final ModelPart backTendril;
	private final ModelPart leftTendril;

	public SculkRootDrillModel(ModelPart root) {
		this.core = root.getChild("core");
		this.rightTendril = this.core.getChild("right_tendril");
		this.frontTendril = this.core.getChild("front_tendril");
		this.backTendril = this.core.getChild("back_tendril");
		this.leftTendril = this.core.getChild("left_tendril");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition core = partdefinition.addOrReplaceChild("core", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition frontTendrilR1 = core.addOrReplaceChild("front_tendril_r1", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -20.0F, -8.0F, 0.0F, 20.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.0F, 0.0F, 4.0F, 0.0F, 0.0F, 0.2007F));

		PartDefinition leftTendrilR1 = core.addOrReplaceChild("left_tendril_r1", CubeListBuilder.create().texOffs(16, 28).addBox(0.0F, -20.0F, 0.0F, 8.0F, 20.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-4.0F, 0.0F, -4.0F, -0.2007F, 0.0F, 0.0F));

		PartDefinition backTendrilR1 = core.addOrReplaceChild("back_tendril_r1", CubeListBuilder.create().texOffs(0, 28).addBox(-8.0F, -20.0F, 0.0F, 8.0F, 20.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.0F, 0.0F, 4.0F, 0.2007F, 0.0F, 0.0F));

		PartDefinition leftTendrilR2 = core.addOrReplaceChild("left_tendril_r2", CubeListBuilder.create().texOffs(16, 0).addBox(0.0F, -20.0F, 0.0F, 0.0F, 20.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(4.0F, 0.0F, -4.0F, 0.0F, 0.0F, -0.2007F));

		PartDefinition rightTendril = core.addOrReplaceChild("right_tendril", CubeListBuilder.create(), PartPose.offset(-4.0F, 0.0F, 0.0F));

		PartDefinition frontTendril = core.addOrReplaceChild("front_tendril", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, -3.9F));

		PartDefinition backTendril = core.addOrReplaceChild("back_tendril", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 4.0F));

		PartDefinition leftTendril = core.addOrReplaceChild("left_tendril", CubeListBuilder.create(), PartPose.offset(4.0F, 0.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 64, 64);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		core.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}
