package com.templenihility.client;

import com.templenihility.TempleNihilityMod;
import com.templenihility.client.model.NihilityCreatureModel;
import com.templenihility.client.model.NihilityFlowModel;
import com.templenihility.client.model.VoidSpellModel;
import com.templenihility.client.particle.NihilityParticle;
import com.templenihility.client.renderer.NihilityAltarBlockEntityRenderer;
import com.templenihility.client.renderer.NihilityEnergyPrismBlockEntityRenderer;
import com.templenihility.client.renderer.NihilityCreatureRenderer;
import com.templenihility.client.renderer.NihilityLineVfxRenderer;
import com.templenihility.client.renderer.SpatialDistortionRenderer;
import com.templenihility.client.renderer.VoidSpellRenderer;
import com.templenihility.client.screen.NihilityAltarScreen;
import com.templenihility.client.screen.NihilityEnergyScreen;
import com.templenihility.client.screen.NihilityTerminalScreen;
import com.templenihility.client.screen.NihilityTransportCoreScreen;
import com.templenihility.client.screen.NihilityTradeScreen;
import com.templenihility.effect.VoidPhaseEvents;
import com.templenihility.init.ModBlockEntities;
import com.templenihility.init.ModEntities;
import com.templenihility.init.ModItems;
import com.templenihility.init.ModMenus;
import com.templenihility.init.ModParticles;
import com.templenihility.item.NihilityAxe;
import com.templenihility.item.NihilityDagger;
import com.templenihility.item.NihilityGreatsword;
import com.templenihility.item.NihilitySword;
import com.templenihility.network.NihilityNetwork;
import com.templenihility.network.OpenTerminalPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;

public class ModClientEvents {
    private static net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> lastClientDimension;
    private static final KeyMapping.Category CATEGORY =
        new KeyMapping.Category(Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "controls"));
    private static final KeyMapping OPEN_TERMINAL = new KeyMapping(
        "key.templenihility.open_terminal",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_O,
        CATEGORY
    );

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ModClientEvents::registerLayerDefinitions);
        modEventBus.addListener(ModClientEvents::registerRenderers);
        modEventBus.addListener(ModClientEvents::registerKeyMappings);
        modEventBus.addListener(ModClientEvents::registerMenuScreens);
        modEventBus.addListener(ModClientEvents::registerParticleProviders);
        modEventBus.addListener(ModClientEvents::registerClientExtensions);
        modEventBus.addListener(ModClientEvents::registerGuiLayers);
        modEventBus.addListener(SpatialPostEffectRenderer::registerReloadListener);
        NihilityNetwork.setClientHudHandler(NihilityHudState::applyHudSync);
        NihilityNetwork.setClientFeedbackHandler(NihilityHudState::applyCombatFeedback);
        NihilityNetwork.setClientStasisZonesHandler(ClientStasisZoneState::applySync);
        NihilityNetwork.setClientLineVfxHandler(ClientLineVfxState::add);
        NihilityNetwork.setClientSpatialCutsHandler(ClientSpatialCutState::applySync);
        NihilityNetwork.setClientVaultCountsHandler(payload -> {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player != null
                && mc.player.containerMenu instanceof com.templenihility.menu.NihilityTerminalMenu menu
                && menu.containerId == payload.containerId()) {
                menu.applySyncedCounts(payload.visibleCounts(), payload.storedItemCount());
            }
        });
        NeoForge.EVENT_BUS.addListener(ModClientEvents::clientTick);
        NeoForge.EVENT_BUS.addListener(SpatialDistortionRenderer::onSubmitCustomGeometry);
        NeoForge.EVENT_BUS.addListener(SpatialPostEffectRenderer::onRenderLevelAfter);
        NeoForge.EVENT_BUS.addListener(NihilityLineVfxRenderer::onSubmitCustomGeometry);
        NeoForge.EVENT_BUS.addListener(VacuumSilenceHandler::onPlaySound);
        NeoForge.EVENT_BUS.addListener(NihilityWeaponAnimation::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(NihilityWeaponAnimation::onUseItemStop);
        NeoForge.EVENT_BUS.addListener(NihilityWeaponAnimation::renderPlayerPre);
        NeoForge.EVENT_BUS.addListener(NihilityPlayerAnimator::onComputeCameraAngles);
        NeoForge.EVENT_BUS.addListener(NihilityPlayerAnimator::onComputeFovModifier);
        com.templenihility.action.PlayerWeaponActions.setClientSkillListener(NihilityWeaponAnimation::handleClientSkillCallback);
        NeoForge.EVENT_BUS.addListener(NihilityClientRecipes::recipesReceived);
        NeoForge.EVENT_BUS.addListener(NihilityClientRecipes::loggingOut);
        NeoForge.EVENT_BUS.addListener(ModClientEvents::onLoggingOut);
    }

    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        var animated = ModItems.ITEMS.getEntries().stream()
            .map(entry -> entry.get())
            .filter(NihilityWeaponAnimation::shouldRegisterClientExtension)
            .toArray(net.minecraft.world.item.Item[]::new);
        event.registerItem(NihilityWeaponAnimation.WEAPON_EXTENSIONS, animated);
    }

    private static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(
            VanillaGuiLayers.HOTBAR,
            Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "nihility_hud"),
            NihilityHudOverlay::render
        );
    }

    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        lastClientDimension = null;
        NihilityHudState.reset();
        ClientStasisZoneState.reset();
        ClientLineVfxState.reset();
        ClientSpatialCutState.reset();
        NihilityBossMusicHandler.reset();
        NihilityPlayerAnimator.reset();
        NihilityWeaponAnimation.reset();
        SpatialPostEffectRenderer.reset();
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(OPEN_TERMINAL);
    }

    private static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.NIHILITY_TERMINAL.get(), NihilityTerminalScreen::new);
        event.register(ModMenus.NIHILITY_TRADE.get(), NihilityTradeScreen::new);
        event.register(ModMenus.NIHILITY_ALTAR.get(), NihilityAltarScreen::new);
        event.register(ModMenus.NIHILITY_TRANSPORT_CORE.get(), NihilityTransportCoreScreen::new);
        event.register(ModMenus.NIHILITY_ENERGY.get(), NihilityEnergyScreen::new);
    }

    private static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.NIHILITY_MOTE.get(),
            sprites -> new NihilityParticle.Provider(sprites, NihilityParticle.Style.MOTE));
        event.registerSpriteSet(ModParticles.NIHILITY_RIPPLE.get(),
            sprites -> new NihilityParticle.Provider(sprites, NihilityParticle.Style.RIPPLE));
        event.registerSpriteSet(ModParticles.NIHILITY_SHARD.get(),
            sprites -> new NihilityParticle.Provider(sprites, NihilityParticle.Style.SHARD));
        event.registerSpriteSet(ModParticles.ABYSS_EMBER.get(),
            sprites -> new NihilityParticle.Provider(sprites, NihilityParticle.Style.ABYSS));
        event.registerSpriteSet(ModParticles.CHAOS_GLINT.get(),
            sprites -> new NihilityParticle.Provider(sprites, NihilityParticle.Style.CHAOS));
        event.registerSpriteSet(ModParticles.VOID_SLASH.get(),
            sprites -> new NihilityParticle.Provider(sprites, NihilityParticle.Style.VOID_SLASH));
        event.registerSpriteSet(ModParticles.ZERO_SIGIL.get(),
            sprites -> new NihilityParticle.Provider(sprites, NihilityParticle.Style.ZERO_SIGIL));
    }

    private static void clientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            var dim = minecraft.level.dimension();
            if (lastClientDimension != null && !lastClientDimension.equals(dim)) {
                ClientStasisZoneState.reset();
                ClientLineVfxState.reset();
                ClientSpatialCutState.reset();
                NihilityBossMusicHandler.reset();
            }
            lastClientDimension = dim;
        }
        while (OPEN_TERMINAL.consumeClick()) {
            if (minecraft.getConnection() != null) {
                ClientPacketDistributor.sendToServer(OpenTerminalPayload.INSTANCE);
            }
        }
        if (!minecraft.isPaused() && minecraft.player != null && minecraft.level != null) {
            NihilityHudState.clientTick();
            NihilityWeaponAnimation.clientTick(minecraft);
            NihilityBossMusicHandler.clientTick(minecraft);
        }
    }

    private static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(NihilityCreatureModel.LAYER_LOCATION, NihilityCreatureModel::createBodyLayer);
        event.registerLayerDefinition(NihilityFlowModel.LAYER_LOCATION, NihilityFlowModel::createBodyLayer);
        event.registerLayerDefinition(VoidSpellModel.LAYER_LOCATION, VoidSpellModel::createBodyLayer);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        Identifier[] textures = {
            Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "textures/entity/nihility_believer.png"),
            Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "textures/entity/nihility_follower.png"),
            Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "textures/entity/nihility_envoy.png"),
            Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "textures/entity/nihility_grand_envoy.png"),
            Identifier.fromNamespaceAndPath(TempleNihilityMod.MOD_ID, "textures/entity/nihility_saint.png"),
        };

        event.registerEntityRenderer(ModEntities.NIHILITY_BELIEVER.get(), ctx -> new NihilityCreatureRenderer<>(ctx, textures[0]));
        event.registerEntityRenderer(ModEntities.NIHILITY_FOLLOWER.get(), ctx -> new NihilityCreatureRenderer<>(ctx, textures[1]));
        event.registerEntityRenderer(ModEntities.NIHILITY_ENVOY.get(), ctx -> new NihilityCreatureRenderer<>(ctx, textures[2]));
        event.registerEntityRenderer(ModEntities.NIHILITY_GRAND_ENVOY.get(), ctx -> new NihilityCreatureRenderer<>(ctx, textures[3]));
        event.registerEntityRenderer(ModEntities.NIHILITY_SAINT.get(), ctx -> new NihilityCreatureRenderer<>(ctx, textures[4]));
        event.registerEntityRenderer(ModEntities.VOID_SPELL.get(), VoidSpellRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.NIHILITY_ALTAR.get(), NihilityAltarBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.NIHILITY_ENERGY_PRISM.get(), NihilityEnergyPrismBlockEntityRenderer::new);
    }
}
