package com.templenihility.client;

import com.templenihility.config.ModConfig;
import com.templenihility.config.SpatialPostMode;
import com.templenihility.effect.CombatFeedbackPolicy;
import com.templenihility.effect.CombatFeedbackPolicy.ToastEntry;
import com.templenihility.energy.NegativeEntropyPolicy;
import com.templenihility.stasis.VoidStasisManager;
import com.templenihility.stasis.VoidStasisPolicy;
import java.util.List;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Compact Nihility Energy HUD anchored right of the hotbar + coalesced non-spam
 * combat micro-toasts and soft feathered peripheral cues for Void Stasis / Phase Dodge.
 * Fully bilingual (en_us / zh_cn) and respects vanilla Hotbar Attack Indicator spacing.
 */
public final class NihilityHudOverlay {
    private static final int BAR_WIDTH = 94;
    private static final int BAR_HEIGHT = 21;
    private static final int FEATHER_LAYERS = 6;

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || player.isSpectator()) {
            return;
        }
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        float partialTick = deltaTracker != null ? deltaTracker.getGameTimeDeltaPartialTick(false) : 0.0F;

        // 1. Subtle 2px peripheral screen-edge shimmer on Phase Dodge / Aegis / Death Save
        int edgeTicks = NihilityHudState.edgeFlashTicks();
        if (edgeTicks > 0) {
            float ratio = Math.max(0.0F, (edgeTicks - partialTick) / 9.0F);
            int edgeAlpha = (int) (ratio * ratio * 104.0F);
            if (edgeAlpha > 0) {
                int edgeCol = withAlpha(NihilityHudState.edgeFlashColor(), edgeAlpha);
                graphics.fill(0, 0, w, 2, edgeCol);
                graphics.fill(0, h - 2, w, h, edgeCol);
                graphics.fill(0, 2, 2, h - 2, edgeCol);
                graphics.fill(w - 2, 2, w, h - 2, edgeCol);
            }
        }

        // 1b. Soft multi-layer feathered achromatic vignette inside Void Stasis / Collapse
        var zones = ClientStasisZoneState.activeZones();
        if (!zones.isEmpty()) {
            var eye = player.getEyePosition();
            float intensity = SpatialDistortionPolicy.computeProximityIntensity(eye.x, eye.y, eye.z, zones);
            if (intensity > 0.02F) {
                boolean collapse = SpatialDistortionPolicy.isNearCollapseZone(eye.x, eye.y, eye.z, zones);
                boolean postOff = ModConfig.SPATIAL_POST_MODE.get() == SpatialPostMode.OFF;
                float frameIntensity = postOff
                    ? 0.0F
                    : SpatialPostEffectPolicy.effectiveHudIntensity(
                        intensity,
                        ModConfig.SPATIAL_POST_STRENGTH.get().floatValue(),
                        SpatialPostEffectRenderer.isFallbackActive());
                if (frameIntensity > SpatialPostEffectPolicy.ACTIVATION_THRESHOLD) {
                    int veilRgb = collapse ? 0x07090D : 0x161B22;
                    int layerThickness = collapse ? 4 : 3;
                    for (int layer = 0; layer < FEATHER_LAYERS; layer++) {
                        int layerAlpha = SpatialPostEffectPolicy.featheredVignetteLayerAlpha(
                            frameIntensity, collapse, layer, FEATHER_LAYERS);
                        if (layerAlpha <= 0) {
                            continue;
                        }
                        int inset = layer * layerThickness;
                        if (inset * 2 >= w || inset * 2 >= h) {
                            break;
                        }
                        int nextInset = inset + layerThickness;
                        int layerCol = withAlpha(veilRgb, layerAlpha);
                        // Non-overlapping concentric strips prevent corner double-darkening.
                        graphics.fill(inset, inset, w - inset, Math.min(nextInset, h - inset), layerCol);
                        graphics.fill(inset, Math.max(nextInset, h - nextInset), w - inset, h - inset, layerCol);
                        int innerTop = Math.min(nextInset, h - inset);
                        int innerBottom = Math.max(innerTop, h - nextInset);
                        if (innerBottom > innerTop) {
                            graphics.fill(inset, innerTop, Math.min(nextInset, w - inset), innerBottom, layerCol);
                            graphics.fill(Math.max(nextInset, w - nextInset), innerTop, w - inset, innerBottom, layerCol);
                        }
                    }

                    // Restrained silver optical-refraction hairline + subtle corner brackets
                    int lineAlpha = Math.round(frameIntensity * (collapse ? 64.0F : 42.0F));
                    if (lineAlpha > 2) {
                        int lineCol = withAlpha(collapse ? 0xE2E8F0 : 0xCBD5E1, lineAlpha);
                        int inset = 5;
                        int corner = 12;
                        graphics.fill(inset, inset, inset + corner, inset + 1, lineCol);
                        graphics.fill(inset, inset + 1, inset + 1, inset + corner, lineCol);
                        graphics.fill(w - inset - corner, inset, w - inset, inset + 1, lineCol);
                        graphics.fill(w - inset - 1, inset + 1, w - inset, inset + corner, lineCol);
                        graphics.fill(inset, h - inset - 1, inset + corner, h - inset, lineCol);
                        graphics.fill(inset, h - inset - corner, inset + 1, h - inset - 1, lineCol);
                        graphics.fill(w - inset - corner, h - inset - 1, w - inset, h - inset, lineCol);
                        graphics.fill(w - inset - 1, h - inset - corner, w - inset, h - inset - 1, lineCol);

                        int midY = h / 2;
                        int tickW = collapse ? 6 : 4;
                        graphics.fill(inset, midY, inset + tickW, midY + 1, lineCol);
                        graphics.fill(w - inset - tickW, midY, w - inset, midY + 1, lineCol);
                    }
                }

                // Minimal top-left achromatic vacuum-domain indicator with smooth fade-in from 0
                // (strictly outside frameIntensity gate so SPATIAL_POST_MODE=OFF preserves Law/Authority HUD)
                float tagAlpha = SpatialPostEffectPolicy.vacuumTagAlpha(intensity);
                if (tagAlpha > 0.01F) {
                    byte dominantKind = SpatialDistortionPolicy.dominantZoneKind(eye.x, eye.y, eye.z, zones);
                    if (dominantKind >= 0) {
                        Font domeFont = mc.font;
                        VoidStasisPolicy.DomainType lawType = VoidStasisPolicy.domainTypeForKind(dominantKind);
                        int domainTier = VoidStasisPolicy.defaultDomainTierForKind(dominantKind, false);
                        int playerTier = VoidStasisManager.resolvePlayerAuthorityTier(player);
                        String tag = Component.translatable(SpatialDistortionPolicy.domainTagKey(dominantKind)).getString();
                        String lawSub = Component.translatable(VoidStasisPolicy.domainLawSubtitleKey(lawType)).getString()
                            + "  |  " + Component.translatable("hud.templenihility.authority_compare", playerTier, domainTier).getString();
                        int tw = Math.max(domeFont.width(tag), domeFont.width(lawSub));
                        int tx = 14;
                        int ty = 10;
                        int bgAlpha = Math.round(tagAlpha * 196.0F);
                        if (bgAlpha > 0) {
                            graphics.fill(tx - 5, ty - 2, tx + tw + 6, ty + 21,
                                withAlpha(collapse ? 0x05070B : 0x080B10, bgAlpha));
                        }
                        int barAlpha = Math.round(tagAlpha * 238.0F);
                        if (barAlpha > 0) {
                            graphics.fill(tx - 5, ty - 2, tx - 3, ty + 21,
                                withAlpha(lawType == VoidStasisPolicy.DomainType.EXISTENCE_ERASURE ? 0xFFFFFF
                                    : (lawType == VoidStasisPolicy.DomainType.TIME_STASIS ? 0xE2E8F0 : 0x94A3B8),
                                    barAlpha));
                            graphics.fill(tx - 5, ty + 21, tx + tw + 6, ty + 22,
                                withAlpha(collapse ? 0xFFFFFF : 0xCBD5E1, Math.round(tagAlpha * 215.0F)));
                        }
                        int titleTextAlpha = Math.round(tagAlpha * 252.0F);
                        if (titleTextAlpha >= 6) {
                            graphics.text(domeFont, tag, tx, ty + 1,
                                withAlpha(0xF8FAFC, titleTextAlpha), false);
                        }
                        int subTextAlpha = Math.round(tagAlpha * 230.0F);
                        if (subTextAlpha >= 6) {
                            int subCol = playerTier >= domainTier ? 0xE2E8F0 : 0x94A3B8;
                            graphics.text(domeFont, lawSub, tx, ty + 11,
                                withAlpha(subCol, subTextAlpha), false);
                        }
                    }
                }
            }
        }

        if (!NihilityHudState.shouldRenderBar(player) && NihilityHudState.power() >= 0) {
            return;
        }

        Font font = mc.font;
        float alpha = NihilityHudState.hudAlpha();
        boolean hasHotbarIndicator = mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR;
        int x = CombatFeedbackPolicy.computeHudAnchorX(w, BAR_WIDTH, hasHotbarIndicator);
        int y = h - 23;

        int power = NihilityHudState.power();
        int maxPower = Math.max(1, NihilityHudState.maxPower());
        boolean negativeDomain = power < 0;
        boolean lowEnergy = CombatFeedbackPolicy.isLowEnergy(power, maxPower);
        boolean rewindArmed = NihilityHudState.rewindTicks() > 0;
        float flashEase = SpatialPostEffectPolicy.energyFlashEaseOut(
            NihilityHudState.energyFlashTicks(), partialTick, NihilityHudState.ENERGY_FLASH_MAX_TICKS);

        int bgCol = withAlpha(negativeDomain ? 0x050608 : 0x0A0C0F, (int) (alpha * 212.0F));
        int baseBorderRgb = lowEnergy ? 0x94A3B8 : 0x475569;
        int borderRgb = (negativeDomain || rewindArmed)
            ? 0xF8FAFC
            : SpatialPostEffectPolicy.lerpRgb(baseBorderRgb, 0xF8FAFC, flashEase);
        int borderCol = withAlpha(borderRgb, (int) (alpha * 230.0F));
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, bgCol);
        graphics.outline(x, y, BAR_WIDTH, BAR_HEIGHT, borderCol);

        if (rewindArmed) {
            graphics.fill(x + 1, y + 1, x + BAR_WIDTH - 1, y + 2, withAlpha(0xFFFFFF, (int) (alpha * 215.0F)));
        }

        // Existence Scale numeric readout + compact Authority Tier pill (achromatic monochrome)
        int authTier = VoidStasisManager.resolvePlayerAuthorityTier(player);
        String energyText = negativeDomain ? power + " / 0" : power + "/" + maxPower;
        if (authTier > 0 && !negativeDomain) {
            energyText = energyText + " T" + authTier;
        }
        int baseLabelRgb = lowEnergy ? 0xCBD5E1 : 0xE2E8F0;
        int labelRgb = negativeDomain
            ? 0xFFFFFF
            : SpatialPostEffectPolicy.lerpRgb(baseLabelRgb, 0xFFFFFF, flashEase * 0.85F);
        int labelCol = withAlpha(labelRgb, (int) (alpha * 248.0F));
        graphics.text(font, energyText, x + 5, y + 4, labelCol, false);

        // Compact active state badge (right side of bar header)
        if (rewindArmed) {
            int sec = Math.max(1, (NihilityHudState.rewindTicks() + 19) / 20);
            String tag = Component.translatable("hud.templenihility.rewind", sec).getString();
            int tw = font.width(tag);
            graphics.text(font, tag, x + BAR_WIDTH - tw - 4, y + 4,
                withAlpha(0xFFFFFF, (int) (alpha * 255.0F)), false);
        } else if (NihilityHudState.counterTicks() > 0) {
            int sec = Math.max(1, (NihilityHudState.counterTicks() + 19) / 20);
            String tag = Component.translatable("hud.templenihility.counter", sec).getString();
            int tw = font.width(tag);
            graphics.text(font, tag, x + BAR_WIDTH - tw - 4, y + 4,
                withAlpha(0xF8FAFC, (int) (alpha * 255.0F)), false);
        } else if (NihilityHudState.overdriveTicks() > 0) {
            int sec = Math.max(1, (NihilityHudState.overdriveTicks() + 19) / 20);
            String tag = Component.translatable("hud.templenihility.overdrive", sec).getString();
            int tw = font.width(tag);
            graphics.text(font, tag, x + BAR_WIDTH - tw - 4, y + 4,
                withAlpha(0xCBD5E1, (int) (alpha * 255.0F)), false);
        } else if (NihilityHudState.gauntletStacks() > 0) {
            int stacks = NihilityHudState.gauntletStacks();
            int pipBaseX = x + BAR_WIDTH - 24;
            for (int i = 0; i < 5; i++) {
                int px = pipBaseX + i * 4;
                int pc = i < stacks
                    ? withAlpha(stacks == 5 ? 0xF8FAFC : 0xCBD5E1, (int) (alpha * 255.0F))
                    : withAlpha(0x334155, (int) (alpha * 180.0F));
                graphics.fill(px, y + 6, px + 3, y + 9, pc);
            }
        } else if (NihilityHudState.soulShieldTenths() > 0) {
            int sh = Math.max(1, (NihilityHudState.soulShieldTenths() + 5) / 10);
            String tag = Component.translatable("hud.templenihility.shield", sh).getString();
            int tw = font.width(tag);
            graphics.text(font, tag, x + BAR_WIDTH - tw - 4, y + 4,
                withAlpha(0xE2E8F0, (int) (alpha * 240.0F)), false);
        } else if (NegativeEntropyPolicy.isZeroEquilibrium(power)) {
            String eqTag = Component.translatable("hud.templenihility.zero_equilibrium").getString();
            int tw = font.width(eqTag);
            graphics.text(font, eqTag, x + BAR_WIDTH - tw - 4, y + 4,
                withAlpha(0xF8FAFC, (int) (alpha * 252.0F)), false);
        } else if (negativeDomain) {
            String negTag = Component.translatable("hud.templenihility.negative_existence").getString();
            int tw = font.width(negTag);
            graphics.text(font, negTag, x + BAR_WIDTH - tw - 4, y + 4,
                withAlpha(0xCBD5E1, (int) (alpha * 245.0F)), false);
        } else if (NihilityHudState.wardCooldownTicks() == 0) {
            graphics.fill(x + BAR_WIDTH - 8, y + 6, x + BAR_WIDTH - 5, y + 9,
                withAlpha(0xE2E8F0, (int) (alpha * 230.0F)));
        }

        // Pure achromatic Existence Scale bar (zero purple / zero magic color)
        int trackX = x + 4;
        int trackY = y + BAR_HEIGHT - 6;
        int trackW = BAR_WIDTH - 8;
        graphics.fill(trackX, trackY, trackX + trackW, trackY + 3, withAlpha(0x1E293B, (int) (alpha * 225.0F)));
        if (negativeDomain) {
            float negRatio = (float) Math.min(1.0, Math.abs((double) power) / 50.0);
            int fillW = Math.max(2, (int) Math.round(trackW * negRatio));
            int startX = trackX + trackW - fillW;
            graphics.fill(startX, trackY, trackX + trackW, trackY + 3, withAlpha(0x475569, (int) (alpha * 245.0F)));
            graphics.fill(startX, trackY, trackX + trackW, trackY + 1, withAlpha(0xFFFFFF, (int) (alpha * 250.0F)));
            graphics.fill(trackX + trackW - 1, trackY - 1, trackX + trackW, trackY + 4, withAlpha(0xFFFFFF, (int) (alpha * 255.0F)));
        } else {
            float ratio = (float) Math.min(1.0, (double) power / maxPower);
            int fillW = (int) Math.round(trackW * ratio);
            if (fillW > 0) {
                int baseFillRgb = lowEnergy ? 0x64748B : 0xCBD5E1;
                int fillCore = SpatialPostEffectPolicy.lerpRgb(baseFillRgb, 0xF8FAFC, flashEase * 0.90F);
                graphics.fill(trackX, trackY, trackX + fillW, trackY + 3, withAlpha(fillCore, (int) (alpha * 245.0F)));
                graphics.fill(trackX, trackY, trackX + fillW, trackY + 1, withAlpha(0xF8FAFC, (int) (alpha * 240.0F)));
            }
            if (NegativeEntropyPolicy.isZeroEquilibrium(power)) {
                // Crisp 1px vertical zero-axis platinum notch when poised at Zero Equilibrium
                graphics.fill(trackX, trackY - 1, trackX + 1, trackY + 4, withAlpha(0xFFFFFF, (int) (alpha * 245.0F)));
            }
        }

        // 1c. Live Spatial Cut counter & Target Existential Erasure 4-stack pips
        int toastY = y - 16;
        int cuts = NihilityHudState.activeSpatialCuts();
        int tStacks = NihilityHudState.targetExistenceStacks();
        if (cuts > 0 || tStacks > 0) {
            int stripY = y - 14;
            graphics.fill(x, stripY, x + BAR_WIDTH, stripY + 12, withAlpha(0x090B0E, (int) (alpha * 208.0F)));
            graphics.outline(x, stripY, BAR_WIDTH, 12,
                withAlpha(NihilityHudState.hasCrossCut() || tStacks >= 3 ? 0xF8FAFC : 0x475569, (int) (alpha * 215.0F)));
            if (cuts > 0) {
                String cutTag = Component.translatable(
                    NihilityHudState.hasCrossCut() ? "hud.templenihility.cuts_cross" : "hud.templenihility.cuts", cuts).getString();
                graphics.text(font, cutTag, x + 4, stripY + 2,
                    withAlpha(NihilityHudState.hasCrossCut() ? 0xFFFFFF : 0xCBD5E1, (int) (alpha * 248.0F)), false);
            }
            if (tStacks > 0) {
                int pipX0 = x + BAR_WIDTH - 24;
                for (int i = 0; i < 4; i++) {
                    int px = pipX0 + i * 5;
                    int pc = i < tStacks
                        ? withAlpha(tStacks >= 3 ? 0xFFFFFF : 0xCBD5E1, (int) (alpha * 255.0F))
                        : withAlpha(0x334155, (int) (alpha * 175.0F));
                    graphics.fill(px, stripY + 4, px + 4, stripY + 8, pc);
                }
            }
            toastY = stripY - 16;
        }

        // 2. Stacked coalesced combat micro-toasts directly above the energy bar (max 3)
        List<ToastEntry> toasts = NihilityHudState.toasts();
        for (ToastEntry entry : toasts) {
            float ta = entry.alpha();
            if (ta <= 0.04F) {
                continue;
            }
            String localizedBase = Component.translatable(entry.kind().translationKey).getString();
            String label = entry.formatWithLabel(localizedBase);
            String delta = entry.energyDelta() > 0
                ? "+" + entry.energyDelta()
                : (entry.energyDelta() < 0 ? String.valueOf(entry.energyDelta()) : "");
            int neededW = font.width(label) + (delta.isEmpty() ? 10 : font.width(delta) + 14);
            int toastW = Math.min(Math.max(BAR_WIDTH, neededW), Math.max(BAR_WIDTH, w - x - 4));
            int accentRgb = entry.kind().accentArgb & 0x00FFFFFF;
            graphics.fill(x, toastY, x + toastW, toastY + 14, withAlpha(0x090B0E, (int) (ta * 215.0F)));
            graphics.fill(x, toastY, x + 2, toastY + 14, withAlpha(accentRgb, (int) (ta * 255.0F)));
            graphics.outline(x, toastY, toastW, 14, withAlpha(0x334155, (int) (ta * 170.0F)));
            graphics.text(font, label, x + 5, toastY + 3, withAlpha(0xF1F5F9, (int) (ta * 250.0F)), false);
            if (!delta.isEmpty()) {
                int dw = font.width(delta);
                int dRgb = entry.energyDelta() > 0 ? 0xF1F5F9 : 0x94A3B8;
                graphics.text(font, delta, x + toastW - dw - 4, toastY + 3,
                    withAlpha(dRgb, (int) (ta * 245.0F)), false);
            }
            toastY -= 16;
        }
    }

    private static int withAlpha(int rgb, int alpha) {
        int clamped = Math.max(0, Math.min(255, alpha));
        return (clamped << 24) | (rgb & 0x00FFFFFF);
    }

    private NihilityHudOverlay() {
    }
}
