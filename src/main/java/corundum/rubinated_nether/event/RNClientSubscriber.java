package corundum.rubinated_nether.event;

import corundum.rubinated_nether.client.render.RealmUiState;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import corundum.rubinated_nether.RubinatedNether;
import corundum.rubinated_nether.client.particles.*;
import corundum.rubinated_nether.client.render.*;
import corundum.rubinated_nether.client.render.entity.RubyLensModel;
import corundum.rubinated_nether.client.render.entity.RubyLensRenderLayer;
import corundum.rubinated_nether.content.*;
import corundum.rubinated_nether.content.effect.renderer.BronzeDiseasedEffectOverlay;
import corundum.rubinated_nether.content.entity.client.BronzeShotProjectileModel;
import corundum.rubinated_nether.content.entity.client.BronzeShotProjectileRenderer;
import corundum.rubinated_nether.content.gui.RubyLensOverlay;
import corundum.rubinated_nether.content.items.MusicBoxItem;
import corundum.rubinated_nether.content.items.WaxableBlockItem;
import corundum.rubinated_nether.content.menu.RNMenuTypes;
import corundum.rubinated_nether.content.screen.CofferScreen;
import corundum.rubinated_nether.content.screen.FreezerScreen;
import corundum.rubinated_nether.content.screen.RubinatedCofferScreen;
import corundum.rubinated_nether.content.screen.StrongboxScreen;
import corundum.rubinated_nether.content.screen.RubinationScreen;
import corundum.rubinated_nether.content.screen.VaseScreen;
import corundum.rubinated_nether.networking.CollectDiscsPayload;
import corundum.rubinated_nether.utils.RNConfig;
import corundum.rubinated_nether.utils.RubyLensHelper;
import corundum.rubinated_nether.compat.CuriosCompat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import corundum.rubinated_nether.utils.RealmFloat;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.core.component.DataComponents;
import corundum.rubinated_nether.content.items.MusicBoxData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import corundum.rubinated_nether.content.entity.client.PetrifiedBoatRenderer;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.client.renderer.Sheets;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = RubinatedNether.MODID, value = Dist.CLIENT)
public class RNClientSubscriber {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        IEventBus modBus = net.neoforged.fml.ModLoadingContext.get().getActiveContainer().getEventBus();
        RubinatedTextRenderer.register(modBus);

        event.enqueueWork(() -> Sheets.addWoodType(corundum.rubinated_nether.content.RNBlocks.PETRIFIED_WOOD_TYPE));

        if (RubyLensHelper.isCuriosLoaded()) {
            event.enqueueWork(CuriosCompat::registerRenderer);
        }

        if (net.neoforged.fml.ModList.get().isLoaded("cold_sweat")) {
            corundum.rubinated_nether.compat.ColdSweatClientCompat.init();
        }

        event.enqueueWork(() -> {
            scrambleInRealm(net.minecraft.world.item.Items.COMPASS, "angle");
            scrambleInRealm(net.minecraft.world.item.Items.RECOVERY_COMPASS, "angle");
            scrambleInRealm(net.minecraft.world.item.Items.CLOCK, "time");
        });

        event.enqueueWork(() -> ItemProperties.register(
                RNItems.MUSIC_BOX.get(),
                ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "playing"),
                (stack, level, entity, seed) ->
                        stack.getOrDefault(RNDataComponents.MUSIC_BOX_DATA.get(), MusicBoxData.EMPTY).playing() ? 1.0F : 0.0F
        ));

        event.enqueueWork(() -> ItemProperties.register(
                net.minecraft.world.item.Items.CROSSBOW,
                ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "crossbow_rod"),
                (stack, level, entity, seed) -> CrossbowRodHandler.loadedRodModelValue(stack)
        ));

        event.enqueueWork(() -> {
            for (Item box : boxItems()) {
                ItemProperties.register(
                        box,
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "generated"),
                        (stack, level, entity, seed) -> corundum.rubinated_nether.utils.BoxVariant.isGenerated(stack) ? 1.0F : 0.0F
                );
            }
        });

        event.enqueueWork(() -> {
            for (var block : RNBlocks.FLIPPABLE_BLOCKS) {
                ItemProperties.register(
                        block.asItem(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "flipped"),
                        (stack, level, entity, seed) -> entity != null && entity.getOffhandItem() == stack ? 1.0F : 0.0F
                );
            }
        });
    }

    private static void scrambleInRealm(Item item, String property) {
        corundum.rubinated_nether.compat.RealmScrambleCompat.scramble(item, ResourceLocation.withDefaultNamespace(property));
    }

    private static java.util.List<Item> boxItems() {
        java.util.List<Item> items = new java.util.ArrayList<>();
        for (DeferredBlock<?> block : new DeferredBlock<?>[]{
                RNBlocks.BRONZE_GEARBOX, RNBlocks.DISCOLORED_BRONZE_GEARBOX, RNBlocks.CORRODED_BRONZE_GEARBOX,
                RNBlocks.TARNISHED_BRONZE_GEARBOX, RNBlocks.CRYSTALLIZED_BRONZE_GEARBOX,
                RNBlocks.BRONZE_STRONGBOX, RNBlocks.DISCOLORED_BRONZE_STRONGBOX, RNBlocks.CORRODED_BRONZE_STRONGBOX,
                RNBlocks.TARNISHED_BRONZE_STRONGBOX, RNBlocks.CRYSTALLIZED_BRONZE_STRONGBOX
        }) {
            items.add(block.get().asItem());
            items.add(BuiltInRegistries.ITEM.get(RubinatedNether.id(WaxableBlockItem.getWaxableItem(block))));
        }
        return items;
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(
                BronzeShotProjectileModel.LAYER_LOCATION,
                BronzeShotProjectileModel::createBodyLayer
        );
        event.registerLayerDefinition(RNModelLayers.COFFER, CofferRenderer::createSingleBodyLayer);
        event.registerLayerDefinition(RNModelLayers.BRONZE_GEARBOX, GearboxRenderer::createSingleBodyLayer);
        event.registerLayerDefinition(RNModelLayers.BRONZE_HEAD, BronzeHeadModel::createBodyLayer);
        event.registerLayerDefinition(RubyLensModel.LAYER_LOCATION, RubyLensModel::createBodyLayer);
    }

    @SubscribeEvent
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static void registerEntityLayers(EntityRenderersEvent.AddLayers event) {
        var models = event.getEntityModels();

        for (EntityType<?> type : event.getEntityTypes()) {
            EntityRenderer<?> renderer = event.getRenderer((EntityType) type);
            if (renderer instanceof LivingEntityRenderer<?, ?> livingRenderer && livingRenderer.getModel() instanceof HeadedModel) {
                livingRenderer.addLayer(new RubyLensRenderLayer(livingRenderer, models, livingRenderer.getModel()));
            }
        }

        PlayerRenderer defaultSkin = event.getSkin(PlayerSkin.Model.WIDE);
        PlayerRenderer slimSkin = event.getSkin(PlayerSkin.Model.SLIM);
        defaultSkin.addLayer(new RubyLensRenderLayer<>(defaultSkin, models, defaultSkin.getModel()));
        slimSkin.addLayer(new RubyLensRenderLayer<>(slimSkin, models, slimSkin.getModel()));
    }

    /**
     * Hides the burning overlay while Brazier Power is active (replaces ScreenEffectRendererMixin).
     */
    @SubscribeEvent
    public static void onRenderFireOverlay(RenderBlockScreenEffectEvent event) {
        if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.FIRE
                && RubinateRealmRenderer.isActive()) {
            event.setCanceled(true);
            return;
        }
        if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.FIRE
                && RNConfig.brazierPowerDisableFireOverlay
                && event.getPlayer().hasEffect(RNEffects.BRAZIER_POWER)) {
            event.setCanceled(true);
        }
    }

    /**
     * Brazier Power lava vision (replaces FogRendererMixin). Cancelling makes NeoForge apply the
     * near/far/shape values stored on the event instead of vanilla's lava fog.
     */
    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (!RNConfig.brazierPowerLavaVision || event.getType() != FogType.LAVA) {
            return;
        }
        if (event.getCamera().getEntity() instanceof LivingEntity living && living.hasEffect(RNEffects.BRAZIER_POWER)) {
            event.setNearPlaneDistance(-8.0F);
            event.setFarPlaneDistance(RNConfig.brazierPowerViewRange * 2.0F);
            event.setFogShape(FogShape.SPHERE);
            event.setCanceled(true);
        }
    }

    private static final int SOUL_FLASH_TICKS = 10;
    private static int soulStarvedAmplifier = -1;
    private static int soulFlashTicks;

    @SubscribeEvent
    public static void onRenderSoulStarvedSandFog(ViewportEvent.RenderFog event) {
        if (event.getType() != FogType.NONE || !isCameraInSoulStarvedSand(event.getCamera())) {
            return;
        }
        if (event.getCamera().getEntity().isSpectator()) {
            event.setNearPlaneDistance(-8.0F);
            event.setFarPlaneDistance(Minecraft.getInstance().options.getEffectiveRenderDistance() * 8.0F);
        } else {
            event.setNearPlaneDistance(0.0F);
            event.setFarPlaneDistance(2.0F);
        }
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onSoulStarvedClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            soulStarvedAmplifier = -1;
            soulFlashTicks = 0;
            return;
        }
        MobEffectInstance starved = player.getEffect(RNEffects.SOUL_STARVED);
        int amplifier = starved == null ? -1 : starved.getAmplifier();
        if (amplifier > soulStarvedAmplifier) {
            soulFlashTicks = SOUL_FLASH_TICKS;
        } else if (soulFlashTicks > 0) {
            soulFlashTicks--;
        }
        soulStarvedAmplifier = amplifier;
    }

    @SubscribeEvent
    public static void onComputeSoulStarvedSandFogColor(ViewportEvent.ComputeFogColor event) {
        if (event.getCamera().getFluidInCamera() != FogType.NONE || !isCameraInSoulStarvedSand(event.getCamera())) {
            return;
        }
        float flash = Mth.clamp((soulFlashTicks - (float) event.getPartialTick()) / SOUL_FLASH_TICKS, 0.0F, 1.0F);
        event.setRed(Mth.lerp(flash, 0.32F, 0.106F));
        event.setGreen(Mth.lerp(flash, 0.245F, 0.278F));
        event.setBlue(Mth.lerp(flash, 0.2F, 0.271F));
    }

    private static boolean isCameraInSoulStarvedSand(Camera camera) {
        Entity entity = camera.getEntity();
        return entity != null && entity.level().getBlockState(camera.getBlockPosition()).is(RNBlocks.SOUL_STARVED_SAND.get());
    }

    @SubscribeEvent
    public static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(RNMenuTypes.FREEZER_MENU.get(), FreezerScreen::new);
        event.register(RNMenuTypes.RUBINATION_MENU.get(), RubinationScreen::new);
        event.register(RNMenuTypes.COFFER_MENU.get(), CofferScreen::new);
        event.register(RNMenuTypes.RUBINATED_COFFER_MENU.get(), RubinatedCofferScreen::new);
        event.register(RNMenuTypes.VASE_MENU.get(), VaseScreen::new);
        event.register(RNMenuTypes.STRONGBOX_MENU.get(), StrongboxScreen::new);
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws java.io.IOException {
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "altar_overload"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                corundum.rubinated_nether.client.render.AltarOverload::setShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "realm_veil"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                corundum.rubinated_nether.client.render.RealmVeil::setShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "realm_veil"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                corundum.rubinated_nether.client.render.RealmVeil::setShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "primordial_null_fab"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                RNRenderTypes::setPrimordialNullFabShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "primordial_null_fancy"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                RNRenderTypes::setPrimordialNullFancyShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "primordial_null_fast"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                RNRenderTypes::setPrimordialNullFastShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "primordial_rubinate_fab"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                RNRenderTypes::setPrimordialRubinateFabShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "primordial_rubinate_fancy"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                RNRenderTypes::setPrimordialRubinateFancyShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "primordial_rubinate_depth"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                RNRenderTypes::setPrimordialRubinateDepthShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "primordial_rubinate_fast"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                RNRenderTypes::setPrimordialRubinateFastShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "rubinate_realm_fab"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                RubinateRealmRenderer::setFabShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "rubinate_realm_fancy"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                RubinateRealmRenderer::setFancyShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "rubinate_realm_fast"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                RubinateRealmRenderer::setFastShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "realm_upscale"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                RubinateRealmRenderer::setUpscaleShader
        );
        event.registerShader(
                new net.minecraft.client.renderer.ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(RubinatedNether.MODID, "rubinate_realm_fallback"),
                        com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION
                ),
                RubinateRealmRenderer::setFallbackShader
        );
    }

    @SubscribeEvent
    public static void registerTooltipComponents(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(corundum.rubinated_nether.content.items.SextantTooltip.class, ClientSextantTooltip::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(RNBlockEntities.COFFER.get(), CofferRenderer::new);
        event.registerBlockEntityRenderer(RNBlockEntities.RUBINATED_COFFER.get(), CofferRenderer::new);
        event.registerBlockEntityRenderer(RNBlockEntities.BRONZE_GEARBOX.get(), GearboxRenderer::new);
        event.registerBlockEntityRenderer(RNBlockEntities.BRONZE_LASER.get(), BronzeLaserRenderer::new);
        event.registerBlockEntityRenderer(RNBlockEntities.BRONZE_HEAD.get(), BronzeHeadRenderer::new);
        event.registerBlockEntityRenderer(RNBlockEntities.BRONZE_VASE.get(), VaseBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(RNBlockEntities.BRONZE_STRONGBOX.get(), StrongboxRenderer::new);
        event.registerBlockEntityRenderer(RNBlockEntities.PRIMORDIAL_RUBINATE.get(), PrimordialRubinateRenderer::new);
        event.registerBlockEntityRenderer(RNBlockEntities.RUBINATION_ALTAR.get(), RubinationAltarRenderer::new);
        event.registerBlockEntityRenderer(RNBlockEntities.RUBINATE_ESSENCE.get(), RubinateEssenceRenderer::new);
        event.registerBlockEntityRenderer(RNBlockEntities.NULL_ABSENCE.get(), NullAbsenceRenderer::new);
        event.registerBlockEntityRenderer(RNBlockEntities.WAYSTONE.get(), WaystoneRenderer::new);
        if (corundum.rubinated_nether.compat.vista.VistaCompat.isLoaded()) {
            corundum.rubinated_nether.compat.vista.VistaClientCompat.registerRenderers(event);
        }
        event.registerEntityRenderer(RNEntityCreator.BRONZE_SHOT.get(), BronzeShotProjectileRenderer::new);
        event.<Boat>registerEntityRenderer(RNEntityCreator.PETRIFIED_BOAT.get(), context -> new PetrifiedBoatRenderer(context, false));
        event.<Boat>registerEntityRenderer(RNEntityCreator.PETRIFIED_CHEST_BOAT.get(), context -> new PetrifiedBoatRenderer(context, true));
    }

    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(VaseEngravingAtlas.INSTANCE);
        event.registerReloadListener(corundum.rubinated_nether.client.render.SextantWorldNumbers.INSTANCE);
        event.registerReloadListener(corundum.rubinated_nether.client.particles.RippleTextures.INSTANCE);
    }

    @SubscribeEvent
    public static void registerRenderBuffers(RegisterRenderBuffersEvent event) {
        event.registerRenderBuffer(RNRenderTypes.RUBINATED_GLINT);
        event.registerRenderBuffer(RNRenderTypes.RUBINATED_ENTITY_GLINT);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiLayersEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        event.registerAbove(
                VanillaGuiLayers.DEMO_OVERLAY,
                RubinatedNether.id("ruby_lens_overlay"),
                (guiGraphics, deltaTracker) -> RubyLensOverlay.renderHud(minecraft.gui, guiGraphics)
        );
        event.registerAbove(
                VanillaGuiLayers.HOTBAR,
                RubinatedNether.id("sextant_hud"),
                (guiGraphics, deltaTracker) -> SextantHud.render(guiGraphics)
        );
        event.registerBelowAll(
                RubinatedNether.id("bronze_overlay"),
                (guiGraphics, deltaTracker) -> BronzeDiseasedEffectOverlay.renderHud(minecraft.gui, guiGraphics)
        );
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(RNParticleTypes.BLOOD_DRIP.get(), BloodDripParticle.Provider::new);
        event.registerSpriteSet(RNParticleTypes.STEAM.get(), sprites -> new SteamParticle.Provider(sprites, SteamParticle.Tint.NEUTRAL));
        event.registerSpriteSet(RNParticleTypes.STEAM_HOT.get(), sprites -> new SteamParticle.Provider(sprites, SteamParticle.Tint.HOT));
        event.registerSpriteSet(RNParticleTypes.STEAM_COLD.get(), sprites -> new SteamParticle.Provider(sprites, SteamParticle.Tint.COLD));
        event.registerSpriteSet(RNParticleTypes.STEAM_HOT_HIGH.get(), sprites -> new SteamParticle.Provider(sprites, SteamParticle.Tint.HOT_HIGH));
        event.registerSpriteSet(RNParticleTypes.STEAM_COLD_HIGH.get(), sprites -> new SteamParticle.Provider(sprites, SteamParticle.Tint.COLD_HIGH));
        event.registerSpriteSet(RNParticleTypes.STEAM_CRYSTALLIZED.get(), sprites -> new SteamParticle.Provider(sprites, SteamParticle.Tint.CRYSTALLIZED));
        event.registerSpriteSet(RNParticleTypes.RUBY_AURA.get(), RubyAuraParticle.Provider::new);
        event.registerSpriteSet(RNParticleTypes.RUBY_SPIRIT.get(), RubySpiritParticle.Provider::new);
        event.registerSpriteSet(RNParticleTypes.RUBINOUS_OMEN_SPIRIT.get(), RubinousOmenSpiritParticle.Provider::new);
        event.registerSpriteSet(RNParticleTypes.RUBINATE.get(), RubinationAltarParticle.Provider::new);
        event.registerSpriteSet(RNParticleTypes.BRONZE_SCRAPE.get(), RubinationAltarParticle.Provider::new);
        event.registerSpriteSet(RNParticleTypes.RUBIN_GLYPH.get(), RubinGlyphParticle.Provider::new);
        event.registerSpecial(RNParticleTypes.RIPPLE.get(), new corundum.rubinated_nether.client.particles.RippleParticle.Provider());
    }

    @SubscribeEvent
    public static void registerRealmSkyEffects(net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent event) {
        // Wrap the vanilla dimensions so the sky, clouds and weather are skipped while a realm covers the screen
        event.register(net.minecraft.world.level.dimension.BuiltinDimensionTypes.OVERWORLD_EFFECTS,
                new corundum.rubinated_nether.client.render.RealmSkyEffects(new net.minecraft.client.renderer.DimensionSpecialEffects.OverworldEffects()));
        event.register(net.minecraft.world.level.dimension.BuiltinDimensionTypes.NETHER_EFFECTS,
                new corundum.rubinated_nether.client.render.RealmSkyEffects(new net.minecraft.client.renderer.DimensionSpecialEffects.NetherEffects()));
        event.register(net.minecraft.world.level.dimension.BuiltinDimensionTypes.END_EFFECTS,
                new corundum.rubinated_nether.client.render.RealmSkyEffects(new net.minecraft.client.renderer.DimensionSpecialEffects.EndEffects()));
    }

    @SubscribeEvent
    public static void onRenderRubinateRealm(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            corundum.rubinated_nether.client.render.PrimordialRubinateRenderer.updateFrame();
        }
        RubinateRealmRenderer.render(event);
    }

    @SubscribeEvent
    public static void onRubinateRealmHighlight(RenderHighlightEvent.Block event) {
        if (RubinateRealmRenderer.isActive()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRubinateRealmParticles(ClientTickEvent.Post event) {
        RubinateRealmRenderer.purgeParticles();
        RubinateRealmRenderer.tickMenu();
        corundum.rubinated_nether.client.render.RealmChunkThrottle.tick();
        corundum.rubinated_nether.client.render.RealmShaderPackSwitch.tick();
    }

    @SubscribeEvent
    public static void onSextantAttack(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        net.minecraft.world.item.ItemStack held = mc.player.getMainHandItem();
        if (held.getItem() instanceof corundum.rubinated_nether.content.items.SextantItem
                && !corundum.rubinated_nether.content.items.SextantItem.dataOf(held).bound().isEmpty()) {
            PacketDistributor.sendToServer(new corundum.rubinated_nether.networking.SextantCyclePayload());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onNullAbsenceUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator()
                || !corundum.rubinated_nether.utils.RealmFloat.isClientFloating()
                || !corundum.rubinated_nether.client.render.RealmAbsences.isAimedAt(mc.player)) {
            return;
        }
        PacketDistributor.sendToServer(new corundum.rubinated_nether.networking.NullAbsencePayload());
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRubinateRealmSound(net.neoforged.neoforge.client.event.sound.PlaySoundEvent event) {
        if (event.getSound() != null && RubinateRealmRenderer.shouldMute(event.getSound())) {
            event.setSound(null);
        }
    }

    @SubscribeEvent
    public static void onRubinateRealmLeftClick(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel().isClientSide() && RubinateRealmRenderer.isActive()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRubinateRealmRightClick(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() && RubinateRealmRenderer.isActive()) {
            event.setUseItem(net.neoforged.neoforge.common.util.TriState.FALSE);
        }
    }

    @SubscribeEvent
    public static void onRubinateRealmRightClickItem(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()
                && event.getItemStack().getItem() instanceof net.minecraft.world.item.BlockItem
                && RubinateRealmRenderer.isActive()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRubinateRealmLogin(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn event) {
        // Keep the realmed menu going through the loading screens; tickMenu() ends it once the player is in the world.
    }

    @SubscribeEvent
    public static void onRubinateRealmLogout(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        net.minecraft.client.multiplayer.ClientLevel level = Minecraft.getInstance().level;
        if (level == null && event.getPlayer() != null && event.getPlayer().level() instanceof net.minecraft.client.multiplayer.ClientLevel playerLevel) {
            level = playerLevel;
        }
        corundum.rubinated_nether.client.render.RealmChunkThrottle.restore();
        corundum.rubinated_nether.client.render.RealmShaderPackSwitch.restore();
        RubinateRealmRenderer.enterMenu(level, event.getPlayer());
        RubinateRealmRenderer.clear();
    }

    @SubscribeEvent
    public static void onRubinateTitleSplash(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof net.minecraft.client.gui.screens.TitleScreen title && RubinateRealmRenderer.menuPanoramaActive()) {
            net.minecraft.client.gui.components.SplashRenderer splash = RubinateMenuSplash.pick(title);
            if (splash != null) {
                title.splash = splash;
            }
        }
    }

    @SubscribeEvent
    public static void onRubyIndicatorTick(ClientTickEvent.Post event) {
        RubyIndicator.tick();
    }

    @SubscribeEvent
    public static void onRenderWorldOverlay(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        ResourceLocation overlay = BronzeDiseasedEffectOverlay.getOverlay(player);
        if (overlay == null) return;

        RenderSystem.enableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.5F);
        RenderSystem.setShaderTexture(0, overlay);

        blitFullScreen(overlay);

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private static void blitFullScreen(ResourceLocation overlay) {
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics guiGraphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        guiGraphics.blit(overlay, 0, 0, 0, 0.0F, 0.0F, screenWidth, screenHeight, screenWidth, screenHeight);
        guiGraphics.flush();
    }

    @SubscribeEvent
    public static void addLegacyTooltip(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event) {
        Item item = event.getItemStack().getItem();
        if (item == RNBlocks.NETHER_RUBY_ORE.get().asItem() || item == RNBlocks.RUBINATED_BLACKSTONE.get().asItem()) {
            event.getToolTip().add(net.minecraft.network.chat.Component.translatable("tooltip.rubinated_nether.legacy")
                    .withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC));
        }
        if (isGeneratedBox(event.getItemStack())) {
            event.getToolTip().add(net.minecraft.network.chat.Component.translatable("tooltip.rubinated_nether.generated")
                    .withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC));
        }
    }

    private static boolean isGeneratedBox(net.minecraft.world.item.ItemStack stack) {
        if (!(stack.getItem() instanceof net.minecraft.world.item.BlockItem blockItem)) {
            return false;
        }
        net.minecraft.world.level.block.Block block = blockItem.getBlock();
        if (!(block instanceof corundum.rubinated_nether.content.blocks.BronzeStrongboxBlock)
                && !(block instanceof corundum.rubinated_nether.content.blocks.GearboxBlock)) {
            return false;
        }
        net.minecraft.world.item.component.BlockItemStateProperties properties = stack.get(net.minecraft.core.component.DataComponents.BLOCK_STATE);
        return properties != null && "true".equals(properties.properties().get("natural"));
    }

    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        BronzeHeadItemRenderer.setWearer(event.getEntity());
    }

    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        BronzeHeadItemRenderer.setWearer(null);
    }

    @SubscribeEvent
    public static void registerItemExtensions(RegisterClientExtensionsEvent event) {
        IClientItemExtensions headExtensions = new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return BronzeHeadItemRenderer.INSTANCE;
            }
        };
        event.registerItem(headExtensions, RNBlocks.BRONZE_HEAD.get().asItem());
        event.registerItem(headExtensions, RNBlocks.DISCOLORED_BRONZE_HEAD.get().asItem());
        event.registerItem(headExtensions, RNBlocks.CORRODED_BRONZE_HEAD.get().asItem());
        event.registerItem(headExtensions, RNBlocks.TARNISHED_BRONZE_HEAD.get().asItem());
        event.registerItem(headExtensions, RNBlocks.CRYSTALLIZED_BRONZE_HEAD.get().asItem());
        event.registerItem(headExtensions, BuiltInRegistries.ITEM.get(RubinatedNether.id(WaxableBlockItem.getWaxableItem(RNBlocks.BRONZE_HEAD.get().asItem()))));
        event.registerItem(headExtensions, BuiltInRegistries.ITEM.get(RubinatedNether.id(WaxableBlockItem.getWaxableItem(RNBlocks.DISCOLORED_BRONZE_HEAD.get().asItem()))));
        event.registerItem(headExtensions, BuiltInRegistries.ITEM.get(RubinatedNether.id(WaxableBlockItem.getWaxableItem(RNBlocks.CORRODED_BRONZE_HEAD.get().asItem()))));
        event.registerItem(headExtensions, BuiltInRegistries.ITEM.get(RubinatedNether.id(WaxableBlockItem.getWaxableItem(RNBlocks.TARNISHED_BRONZE_HEAD.get().asItem()))));
        event.registerItem(headExtensions, BuiltInRegistries.ITEM.get(RubinatedNether.id(WaxableBlockItem.getWaxableItem(RNBlocks.CRYSTALLIZED_BRONZE_HEAD.get().asItem()))));

        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return corundum.rubinated_nether.client.render.PrimordialRubinateItemRenderer.INSTANCE;
            }
        }, RNBlocks.PRIMORDIAL_RUBINATE.get().asItem(), RNBlocks.PRIMORDIAL_NULL.get().asItem());

        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return corundum.rubinated_nether.client.render.PrimordialRubinateItemRenderer.END_GATEWAY_INSTANCE;
            }
        }, corundum.rubinated_nether.content.RNItems.END_GATEWAY.get());

        IClientItemExtensions gearboxExtensions = new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return corundum.rubinated_nether.client.render.GearboxItemRenderer.INSTANCE;
            }
        };
        for (DeferredBlock<?> gearbox : new DeferredBlock<?>[]{
                RNBlocks.BRONZE_GEARBOX, RNBlocks.DISCOLORED_BRONZE_GEARBOX, RNBlocks.CORRODED_BRONZE_GEARBOX,
                RNBlocks.TARNISHED_BRONZE_GEARBOX, RNBlocks.CRYSTALLIZED_BRONZE_GEARBOX
        }) {
            event.registerItem(gearboxExtensions, gearbox.get().asItem());
            event.registerItem(gearboxExtensions, BuiltInRegistries.ITEM.get(RubinatedNether.id(WaxableBlockItem.getWaxableItem(gearbox))));
        }

        IClientItemExtensions strongboxExtensions = new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return corundum.rubinated_nether.client.render.StrongboxItemRenderer.INSTANCE;
            }
        };
        for (DeferredBlock<?> strongbox : new DeferredBlock<?>[]{
                RNBlocks.BRONZE_STRONGBOX, RNBlocks.DISCOLORED_BRONZE_STRONGBOX, RNBlocks.CORRODED_BRONZE_STRONGBOX,
                RNBlocks.TARNISHED_BRONZE_STRONGBOX, RNBlocks.CRYSTALLIZED_BRONZE_STRONGBOX
        }) {
            event.registerItem(strongboxExtensions, strongbox.get().asItem());
            event.registerItem(strongboxExtensions, BuiltInRegistries.ITEM.get(RubinatedNether.id(WaxableBlockItem.getWaxableItem(strongbox))));
        }

        IClientItemExtensions vaseExtensions = new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return VaseItemRenderer.INSTANCE;
            }
        };

        DeferredBlock<?>[] vaseBlocks = new DeferredBlock<?>[] {
                RNBlocks.BRONZE_VASE,
                RNBlocks.DISCOLORED_BRONZE_VASE,
                RNBlocks.CORRODED_BRONZE_VASE,
                RNBlocks.TARNISHED_BRONZE_VASE,
                RNBlocks.CRYSTALLIZED_BRONZE_VASE
        };

        for (DeferredBlock<?> vaseBlock : vaseBlocks) {
            event.registerItem(vaseExtensions, vaseBlock.get().asItem());

            ResourceLocation waxedId = RubinatedNether.id(WaxableBlockItem.getWaxableItem(vaseBlock));
            Item waxedItem = BuiltInRegistries.ITEM.get(waxedId);
            event.registerItem(vaseExtensions, waxedItem);
        }
    }

    @SubscribeEvent
    public static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
        for (String name : new String[]{
                "bronze_vase", "discolored_bronze_vase", "corroded_bronze_vase",
                "tarnished_bronze_vase", "crystallized_bronze_vase"
        }) {
            event.register(ModelResourceLocation.standalone(RubinatedNether.id("item/" + name + "_base")));
        }
        for (String stage : new String[]{"bronze", "discolored_bronze", "corroded_bronze", "tarnished_bronze", "crystallized_bronze"}) {
            event.register(ModelResourceLocation.standalone(RubinatedNether.id("block/" + stage + "_strongbox_open")));
            event.register(ModelResourceLocation.standalone(RubinatedNether.id("block/" + stage + "_strongbox_key_0")));
        }
    }

    public static void handlePocketwatchSave() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;

        if (player == null) {
            return;
        }

        PocketwatchSaveAnimation.start();
        RubinateRealmRenderer.startPocketwatch();
        player.playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 1.0F, 1.0F);
    }

    private static long musicBoxLastClick = 0;
    private static boolean musicBoxSuppressRelease = false;

    @SubscribeEvent
    public static void onMusicBoxClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() != 0 || !(event.getScreen() instanceof AbstractContainerScreen<?> screen)) {
            return;
        }
        musicBoxSuppressRelease = false;

        long now = System.currentTimeMillis();
        boolean holdingBox = screen.getMenu().getCarried().getItem() instanceof MusicBoxItem;

        if (holdingBox && now - musicBoxLastClick <= 300) {
            if (screen instanceof CreativeModeInventoryScreen creative) {
                if (!creative.isInventoryOpen()) {
                    musicBoxLastClick = now;
                    return;
                }
                collectDiscsCreative();
            } else {
                PacketDistributor.sendToServer(new CollectDiscsPayload());
            }
            musicBoxLastClick = 0;
            musicBoxSuppressRelease = true;
            event.setCanceled(true);
        } else {
            musicBoxLastClick = now;
        }
    }

    private static long musicBoxLastAnnounced = 0;

    @SubscribeEvent
    public static void onMusicBoxNowPlaying(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            musicBoxLastAnnounced = 0;
            return;
        }

        MusicBoxData playing = null;
        ItemStack playingBox = ItemStack.EMPTY;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!(stack.getItem() instanceof MusicBoxItem)) continue;
            MusicBoxData data = stack.getOrDefault(RNDataComponents.MUSIC_BOX_DATA.get(), MusicBoxData.EMPTY);
            if (data.playing()) {
                playing = data;
                playingBox = stack;
                break;
            }
        }

        if (playing == null) {
            musicBoxLastAnnounced = 0;
            return;
        }
        if (playing.songEndTick() == musicBoxLastAnnounced) return;
        musicBoxLastAnnounced = playing.songEndTick();

        BundleContents contents = playingBox.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
        if (playing.current() < 0 || playing.current() >= contents.size()) return;
        JukeboxSong.fromStack(mc.level.registryAccess(), contents.getItemUnsafe(playing.current()))
                .ifPresent(holder -> mc.gui.setNowPlaying(holder.value().description()));
    }

    @SubscribeEvent
    public static void onMusicBoxRelease(ScreenEvent.MouseButtonReleased.Pre event) {
        if (musicBoxSuppressRelease && event.getButton() == 0) {
            musicBoxSuppressRelease = false;
            event.setCanceled(true);
        }
    }

    private static void collectDiscsCreative() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null) return;

        var menu = player.inventoryMenu;
        ItemStack carried = menu.getCarried();
        if (!(carried.getItem() instanceof MusicBoxItem)) return;

        List<ItemStack> before = new ArrayList<>();
        for (var slot : menu.slots) {
            before.add(slot.getItem().copy());
        }

        MusicBoxItem.collectDiscs(carried, menu.slots, player);

        for (int i = 0; i < menu.slots.size(); i++) {
            ItemStack now = menu.slots.get(i).getItem();
            if (!ItemStack.matches(before.get(i), now)) {
                mc.gameMode.handleCreativeModeItemAdd(now, i);
            }
        }
    }
}