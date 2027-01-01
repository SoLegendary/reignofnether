package com.solegendary.reignofnether;

import com.solegendary.reignofnether.blocks.InvisibleBlockRenderer;
import com.solegendary.reignofnether.blocks.SkullTypes;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.building.buildings.placements.PortalPlacement;
import com.solegendary.reignofnether.entities.models.MagicProjectileModel;
import com.solegendary.reignofnether.entities.renderers.*;
import com.solegendary.reignofnether.fogofwar.FogTintingBakedModel;
import com.solegendary.reignofnether.fogofwar.FogTintingBlockColor;
import com.solegendary.reignofnether.mixin.fogofwar.BlockColorsAccessor;
import com.solegendary.reignofnether.guiscreen.TopdownGui;
import com.solegendary.reignofnether.particles.*;
import com.solegendary.reignofnether.registrars.*;
import com.solegendary.reignofnether.unit.modelling.layers.GlintLayer;
import com.solegendary.reignofnether.unit.modelling.models.*;
import com.solegendary.reignofnether.unit.modelling.renderers.*;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.SkullModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.HashSet;
import java.util.List;

@Mod.EventBusSubscriber(modid = ReignOfNether.MOD_ID, bus = Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    // wrap every baked model so the fog tint applies to untinted quads
    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult evt) {
        var models = evt.getModels();
        for (var entry : models.entrySet()) {
            entry.setValue(new FogTintingBakedModel(entry.getValue()));
        }
    }

    // LOWEST so we wrap after vanilla and other mods
    @SubscribeEvent(priority = EventPriority.LOWEST)
    @OnlyIn(Dist.CLIENT)
    public static void onBlockColourEvent(RegisterColorHandlersEvent.Block evt) {
        evt.register((bs, blockAndTintGetter, bp, tintIndex) -> {
            int tint = 0xFFFFFF;
            if (bp != null) {
                BuildingPlacement building = BuildingUtils.findBuilding(true, bp);
                if (building instanceof PortalPlacement portal) {
                    switch (portal.getPortalType()) {
                        case CIVILIAN -> tint = 0x00FF00;
                        case MILITARY -> tint = 0xFF0000;
                        case TRANSPORT -> tint = 0x0000FF;
                    }
                }
            }
            return tint;
        }, Blocks.NETHER_PORTAL);

        evt.register(
                (state, level, pos, tintIndex) -> 0xE0E0E0,
                BlockRegistrar.WRAITH_SNOW_LAYER.get()
        );

        // wrap every block's provider with the fog multiplier; biome-tinted ones only fog their untinted quads
        // (BiomeColorsMixin fogs the biome colour itself)
        java.util.Set<Block> biomeTinted = java.util.Set.of(
                Blocks.GRASS_BLOCK, Blocks.FERN, Blocks.GRASS, Blocks.POTTED_FERN,
                Blocks.PINK_PETALS, Blocks.SUGAR_CANE, Blocks.LARGE_FERN, Blocks.TALL_GRASS,
                Blocks.OAK_LEAVES, Blocks.JUNGLE_LEAVES, Blocks.ACACIA_LEAVES,
                Blocks.DARK_OAK_LEAVES, Blocks.VINE, Blocks.MANGROVE_LEAVES,
                Blocks.WATER, Blocks.BUBBLE_COLUMN
        );
        BlockColors blockColors = evt.getBlockColors();
        java.util.Map<Holder.Reference<Block>, BlockColor> map =
                ((BlockColorsAccessor) (Object) blockColors).getBlockColors();
        for (Block block : ForgeRegistries.BLOCKS.getValues()) {
            BlockColor existing = map.get(ForgeRegistries.BLOCKS.getDelegateOrThrow(block));
            evt.register(new FogTintingBlockColor(existing, biomeTinted.contains(block)), block);
        }
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers evt) {
        evt.registerEntityRenderer(EntityRegistrar.ZOMBIE_UNIT.get(), ZombieRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.ZOMBIE_PIGLIN_UNIT.get(), PiglinUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.ZOGLIN_UNIT.get(), ZoglinRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.SKELETON_UNIT.get(), SkeletonRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.HUSK_UNIT.get(), HuskRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.DROWNED_UNIT.get(), DrownedRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.STRAY_UNIT.get(), StrayRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.BOGGED_UNIT.get(), BoggedUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.SKELETON_VANGUARD_UNIT.get(), SkeletonVanguardRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.CREEPER_UNIT.get(), CreeperRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.SPIDER_UNIT.get(), SpiderRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.POISON_SPIDER_UNIT.get(), PoisonSpiderUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.WRAITH_UNIT.get(), WraithRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.VILLAGER_UNIT.get(), VillagerUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.SCOUT_DOG_UNIT.get(), DogUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.SCOUT_CAT_UNIT.get(), CatUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.MILITIA_UNIT.get(), VillagerUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.TEMPORARY_MILITIA_UNIT.get(), VillagerUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.ZOMBIE_VILLAGER_UNIT.get(), ZombieVillagerUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.BAT_UNIT.get(), BatUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.PILLAGER_UNIT.get(), PillagerUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.VINDICATOR_UNIT.get(), VindicatorUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.WINDCALLER_UNIT.get(), WindcallerRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.IRON_GOLEM_UNIT.get(), IronGolemRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.GOLEM_SMITH_UNIT.get(), GolemSmithRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.COBBLE_GOLEM_UNIT.get(), CobbleGolemRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.PLANK_GOLEM_UNIT.get(), PlankGolemRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.COBBLE_COLOSSUS_UNIT.get(), CobbleColossusRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.WITCH_UNIT.get(), WitchRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.EVOKER_UNIT.get(), EvokerUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.ENDERMAN_UNIT.get(), EndermanRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.WARDEN_UNIT.get(), WardenRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.RAVAGER_UNIT.get(), RavagerUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.SILVERFISH_UNIT.get(), SilverfishRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.GRUNT_UNIT.get(), PiglinUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.STRIDER_UNIT.get(), StriderRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.BRUTE_UNIT.get(), PiglinUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.HEADHUNTER_UNIT.get(), PiglinUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.MARAUDER_UNIT.get(), MarauderRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.HOGLIN_UNIT.get(), HoglinRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.BABY_HOGLIN_UNIT.get(), BabyHoglinUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.ARMOURED_HOGLIN_UNIT.get(), ArmouredHoglinUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.BLAZE_UNIT.get(), BlazeUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.WITHER_SKELETON_UNIT.get(), WitherSkeletonRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.WITHERBORN_UNIT.get(), WitherbornRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.GHAST_UNIT.get(), GhastUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.MAGMA_CUBE_UNIT.get(), MagmaCubeUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.SLIME_UNIT.get(), SlimeUnitRenderer::new);

        evt.registerEntityRenderer(EntityRegistrar.ROYAL_GUARD_UNIT.get(), RoyalGuardRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.ENCHANTER_UNIT.get(), EnchanterRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.NECROMANCER_UNIT.get(), NecromancerRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.WRETCHED_WRAITH_UNIT.get(), WretchedWraithRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.SCULK_GROVETENDER_UNIT.get(), SculkGrovetenderRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.PIGLIN_MERCHANT_UNIT.get(), PiglinMerchantRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.WILDFIRE_UNIT.get(), WildfireRenderer::new);

        evt.registerEntityRenderer(EntityRegistrar.POLAR_BEAR_UNIT.get(), PolarBearRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.GRIZZLY_BEAR_UNIT.get(), GrizzlyBearRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.PANDA_UNIT.get(), PandaRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.WOLF_UNIT.get(), WolfRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.LLAMA_UNIT.get(), LlamaUnitRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.BEE_UNIT.get(), BeeRenderer::new);

        evt.registerEntityRenderer(EntityRegistrar.PHANTOM_SUMMON.get(), PhantomRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.KILLER_RABBIT_UNIT.get(), RabbitRenderer::new);

        evt.registerEntityRenderer(EntityRegistrar.ADJUSTABLE_PRIMED_TNT.get(), TntRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.THROWABLE_TNT_PROJECTILE.get(), ThrowableTntRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.THROWN_HERO_EXPERIENCE_BOTTLE.get(), ThrownItemRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.NECROMANCER_PROJECTILE.get(), NecromancerProjectileRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.WINDCALLER_PROJECTILE.get(), WindcallerProjectileRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.SCULK_TURRET_BARB.get(), SculkTurretBarbRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.SCULK_ROOT_DRILL.get(), SculkRootDrillRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.WRAITH_SNOWBALL.get(), ThrownItemRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.MOLTEN_BOMB_PROJECTILE.get(), (ctx) -> new ThrownItemRenderer<>(ctx, 3.0F, true));
        evt.registerEntityRenderer(EntityRegistrar.HAMMER_PROJECTILE.get(), HammerProjectileRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.ROCK_PROJECTILE.get(), RockProjectileRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.ENCHANTER_BOOK_PROJECTILE.get(), EnchanterBookProjectileRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.HOVERING_ENDER_EYE.get(), (ctx) -> new VisionEnderEyeRenderer(ctx, 1.5F));
        evt.registerEntityRenderer(EntityRegistrar.TOTEM_OF_REGENERATION.get(), TotemOfRegenerationRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.TOTEM_OF_CASTING.get(), TotemOfCastingRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.TOTEM_OF_PROTECTION.get(), TotemOfProtectionRenderer::new);
        evt.registerEntityRenderer(EntityRegistrar.TOTEM_OF_SHIELDING.get(), TotemOfShieldingRenderer::new);
    }

    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public static void onClientSetupEvent(FMLClientSetupEvent evt) {
        evt.enqueueWork(() -> {
            MenuScreens.register(ContainerRegistrar.TOPDOWNGUI_CONTAINER.get(), TopdownGui::new);
            ItemBlockRenderTypes.setRenderLayer(
                    BlockRegistrar.UNEXTINGUISHABLE_SOUL_FIRE.get(),
                    RenderType.cutout()
            );
        });
        evt.enqueueWork(() -> {
            SkullBlockRenderer.SKIN_BY_TYPE.put(
                    SkullTypes.DROWNED,
                    ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/zombie/drowned.png")
            );
        });
        evt.enqueueWork(() -> {
            SkullBlockRenderer.SKIN_BY_TYPE.put(
                    SkullTypes.HUSK,
                    ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/zombie/husk.png")
            );
        });
        evt.enqueueWork(() -> {
            SkullBlockRenderer.SKIN_BY_TYPE.put(
                    SkullTypes.STRAY,
                    ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/skeleton/stray.png")
            );
        });
        evt.enqueueWork(() -> {
            SkullBlockRenderer.SKIN_BY_TYPE.put(
                    SkullTypes.BOGGED,
                    ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/entities/bogged_overlay.png")
            );
        });

        BlockEntityType.SKULL.validBlocks = new HashSet<>(BlockEntityType.SKULL.validBlocks);
        BlockEntityType.SKULL.validBlocks.add(BlockRegistrar.DROWNED_HEAD.get());
        BlockEntityType.SKULL.validBlocks.add(BlockRegistrar.HUSK_HEAD.get());
        BlockEntityType.SKULL.validBlocks.add(BlockRegistrar.STRAY_SKULL.get());
        BlockEntityType.SKULL.validBlocks.add(BlockRegistrar.BOGGED_SKULL.get());
        BlockEntityType.SKULL.validBlocks.add(BlockRegistrar.DROWNED_WALL_HEAD.get());
        BlockEntityType.SKULL.validBlocks.add(BlockRegistrar.HUSK_WALL_HEAD.get());
        BlockEntityType.SKULL.validBlocks.add(BlockRegistrar.STRAY_WALL_SKULL.get());
        BlockEntityType.SKULL.validBlocks.add(BlockRegistrar.BOGGED_WALL_SKULL.get());
    }

    @SubscribeEvent
    public static void onCreateSkullModels(EntityRenderersEvent.CreateSkullModels evt) {
        EntityModelSet modelSet = evt.getEntityModelSet();
        evt.registerSkullModel(
                SkullTypes.DROWNED,
                new SkullModel(modelSet.bakeLayer(ModelLayers.ZOMBIE_HEAD))
        );
        evt.registerSkullModel(
                SkullTypes.HUSK,
                new SkullModel(modelSet.bakeLayer(ModelLayers.ZOMBIE_HEAD))
        );
        evt.registerSkullModel(
                SkullTypes.STRAY,
                new SkullModel(modelSet.bakeLayer(ModelLayers.SKELETON_SKULL))
        );
        evt.registerSkullModel(
                SkullTypes.BOGGED,
                new SkullModel(modelSet.bakeLayer(ModelLayers.SKELETON_SKULL))
        );
    }

    @SubscribeEvent
    public static void registerBlockEntityRenderers(EntityRenderersEvent.RegisterRenderers evt) {
        evt.registerBlockEntityRenderer(BlockEntityRegistrar.INVISIBLE_BLOCK_ENTITY.get(), InvisibleBlockRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(VillagerUnitModel.LAYER_LOCATION, VillagerUnitModel::createBodyLayer);
        event.registerLayerDefinition(RoyalGuardModel.LAYER_LOCATION, RoyalGuardModel::createBodyLayer);
        event.registerLayerDefinition(NecromancerModel.LAYER_LOCATION, NecromancerModel::createBodyLayer);
        event.registerLayerDefinition(PiglinMerchantModel.LAYER_LOCATION, PiglinMerchantModel::createBodyLayer);
        event.registerLayerDefinition(WitherbornModel.LAYER_LOCATION, WitherbornModel::createBodyLayer);
        event.registerLayerDefinition(SkeletonVanguardModel.LAYER_LOCATION, SkeletonVanguardModel::createBodyLayer);
        event.registerLayerDefinition(MarauderModel.LAYER_LOCATION, MarauderModel::createBodyLayer);
        event.registerLayerDefinition(GolemSmithModel.LAYER_LOCATION, GolemSmithModel::createBodyLayer);
        event.registerLayerDefinition(CobbleGolemModel.LAYER_LOCATION, CobbleGolemModel::createBodyLayer);
        event.registerLayerDefinition(PlankGolemModel.LAYER_LOCATION, PlankGolemModel::createBodyLayer);
        event.registerLayerDefinition(CobbleColossusModel.LAYER_LOCATION, CobbleColossusModel::createBodyLayer);
        event.registerLayerDefinition(HammerProjectileModel.LAYER_LOCATION, HammerProjectileModel::createBodyLayer);
        event.registerLayerDefinition(RockProjectileModel.LAYER_LOCATION, RockProjectileModel::createBodyLayer);
        event.registerLayerDefinition(EnchanterBookProjectileModel.LAYER_LOCATION, EnchanterBookProjectileModel::createBodyLayer);
        event.registerLayerDefinition(ArmouredHoglinUnitModel.LAYER_LOCATION, ArmouredHoglinUnitModel::createBodyLayer);
        event.registerLayerDefinition(MagicProjectileModel.LAYER_LOCATION, MagicProjectileModel::createBodyLayer);
        event.registerLayerDefinition(EnchanterModel.LAYER_LOCATION, EnchanterModel::createBodyLayer);
        event.registerLayerDefinition(WretchedWraithModel.LAYER_LOCATION, WretchedWraithModel::createBodyLayer);
        event.registerLayerDefinition(SculkGrovetenderModel.LAYER_LOCATION, SculkGrovetenderModel::createBodyLayer);
        event.registerLayerDefinition(SculkRootDrillModel.LAYER_LOCATION, SculkRootDrillModel::createBodyLayer);
        event.registerLayerDefinition(SculkTurretBarbModel.LAYER_LOCATION, SculkTurretBarbModel::createBodyLayer);
        event.registerLayerDefinition(WildfireModel.LAYER_LOCATION, WildfireModel::createBodyLayer);
        event.registerLayerDefinition(WindcallerModel.LAYER_LOCATION, WindcallerModel::createBodyLayer);
        event.registerLayerDefinition(WraithModel.LAYER_LOCATION, WraithModel::createBodyLayer);
        event.registerLayerDefinition(TotemOfRegenerationModel.LAYER_LOCATION, TotemOfRegenerationModel::createBodyLayer);
        event.registerLayerDefinition(TotemOfCastingModel.LAYER_LOCATION, TotemOfCastingModel::createBodyLayer);
        event.registerLayerDefinition(TotemOfShieldingModel.LAYER_LOCATION, TotemOfShieldingModel::createBodyLayer);
        event.registerLayerDefinition(TotemOfProtectionModel.LAYER_LOCATION, TotemOfProtectionModel::createBodyLayer);
        event.registerLayerDefinition(AbstractVillagerUnitRenderer.VILLAGER_ARMOR_OUTER_LAYER, IllagerArmorModel::createOuterArmorLayer);
        event.registerLayerDefinition(AbstractVillagerUnitRenderer.VILLAGER_ARMOR_INNER_LAYER, IllagerArmorModel::createInnerArmorLayer);
    }

    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public static void registerParticles(RegisterParticleProvidersEvent evt) {
        evt.registerSpriteSet(
                ParticleRegistrar.BIG_ENCHANT.get(),
                BigEnchantParticle.Provider::new
        );
        evt.registerSpriteSet(
                ParticleRegistrar.BIG_ENCHANT_FAST.get(),
                BigEnchantParticle.FastProvider::new
        );
        evt.registerSpecial(
                ParticleRegistrar.NONE.get(),
                (type, level, x, y, z, xSpeed, ySpeed, zSpeed) -> null
        );
        evt.registerSpriteSet(
                ParticleRegistrar.BIG_SOUL_FLAME.get(),
                BigSoulFlameParticle.Provider::new
        );
        evt.registerSpriteSet(
                ParticleRegistrar.LEVEL_UP.get(),
                LevelUpParticle.Provider::new
        );
        evt.registerSpriteSet(
                ParticleRegistrar.FLOATING_CRIT.get(),
                AbstractFloatingParticle.Provider::new
        );
        evt.registerSpriteSet(
                ParticleRegistrar.FLOATING_HEART.get(),
                FloatingHeartParticle.Provider::new
        );
        evt.registerSpriteSet(
                ParticleRegistrar.MANA.get(),
                ManaParticle.Provider::new
        );
        evt.registerSpriteSet(
                ParticleRegistrar.GREEN_WITCH.get(),
                GreenWitchParticle.Provider::new
        );
        evt.registerSpriteSet(
                ParticleRegistrar.BLACK_WITCH.get(),
                BlackWitchParticle.Provider::new
        );
        evt.registerSpriteSet(
                ParticleRegistrar.BIG_VIBRATION.get(),
                BigVibrationParticle.Provider::new
        );
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES.getValues()) {
            LivingEntityRenderer living;
            try {
                living = event.getRenderer((EntityType) type);
            } catch (ClassCastException e) {
                continue; // not a living entity renderer
            }
            if (living != null) {
                living.addLayer(new GlintLayer(living));
            }
        }
        // Players use separate renderers
        for (String skin : event.getSkins()) {
            LivingEntityRenderer player = event.getSkin(skin);
            if (player != null) player.addLayer(new GlintLayer(player));
        }
    }
}

