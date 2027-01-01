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

// the same book as in EnchanterModel, but centred on the model origin and unrotated so it can tumble about its own centre
public class EnchanterBookProjectileModel<T extends Entity> extends EntityModel<T> {
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "enchanter_book_projectile"), "main");
	private final ModelPart main;

	public EnchanterBookProjectileModel(ModelPart root) {
		this.main = root.getChild("Main");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition main = partdefinition.addOrReplaceChild("Main", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition spine = main.addOrReplaceChild("Spine", CubeListBuilder.create(), PartPose.offset(0.0F, 0.3333F, 4.0F));

		spine.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(61, 86).addBox(-5.5F, -2.0F, -0.5F, 9.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, -1.3333F, 0.3333F, 0.0F, 0.0F, -1.5708F));

		PartDefinition bookCoverR = spine.addOrReplaceChild("BookCoverR", CubeListBuilder.create().texOffs(36, 68).mirror().addBox(0.0F, -5.0F, -8.0F, 1.0F, 9.0F, 8.0F, new CubeDeformation(0.0F)).mirror(false)
				.texOffs(60, 66).addBox(-0.5F, -4.5F, -7.0F, 1.0F, 8.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offset(0.5F, 0.1667F, -0.1667F));

		bookCoverR.addOrReplaceChild("Page2", CubeListBuilder.create().texOffs(61, 66).mirror().addBox(0.0F, -5.0F, -7.0F, 0.0F, 8.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(-0.5F, 0.5F, 0.0F));

		PartDefinition bookCoverL = spine.addOrReplaceChild("BookCoverL", CubeListBuilder.create().texOffs(36, 68).addBox(-1.0F, -5.0F, -8.0F, 1.0F, 9.0F, 8.0F, new CubeDeformation(0.0F))
				.texOffs(60, 66).mirror().addBox(-0.5F, -4.5F, -7.0F, 1.0F, 8.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(-0.5F, 0.1667F, -0.1667F));

		bookCoverL.addOrReplaceChild("Page", CubeListBuilder.create().texOffs(61, 66).mirror().addBox(0.0F, -5.0F, -7.0F, 0.0F, 8.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0.5F, 0.5F, 0.0F));

		return LayerDefinition.create(meshdefinition, 97, 96);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		main.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}
