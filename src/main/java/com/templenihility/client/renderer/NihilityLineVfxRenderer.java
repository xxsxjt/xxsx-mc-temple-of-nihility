package com.templenihility.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.templenihility.client.ClientLineVfxState;
import com.templenihility.client.ClientLineVfxState.ActiveBurst;
import com.templenihility.client.ClientSpatialCutState;
import com.templenihility.network.SpatialCutSyncPayload.CutEntry;
import com.templenihility.network.LineVfxPayload;
import com.templenihility.world.NihilityVfxPolicy;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/**
 * Unified pure-Nihility 3D geometric erasure renderer (strictly achromatic: bleached paper-white,
 * cold graphite-ash, negative-space ink). Every weapon skill, boss attack, spell vector, stasis
 * lock frame, stacked banked cut, deflect plane, and artifact pulse shares one cohesive visual language.
 */
public final class NihilityLineVfxRenderer {
    // Pure Nihility achromatic palette: bleached white, cold silver-ash, sharp negative-space ink
    private static final int PALE_R = 242, PALE_G = 245, PALE_B = 249;
    private static final int ASH_R  = 188, ASH_G  = 194, ASH_B  = 202;
    private static final int INK_R  =  24, INK_G  =  27, INK_B  =  32;

    private NihilityLineVfxRenderer() {
    }

    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double currentTick = event.getLevelRenderState().gameTime + pt;
        List<ActiveBurst> bursts = ClientLineVfxState.snapshotAndPrune(currentTick);
        List<CutEntry> cuts = ClientSpatialCutState.activeCuts();
        if (bursts.isEmpty() && cuts.isEmpty()) {
            return;
        }
        Vec3 camPos = event.getLevelRenderState().cameraRenderState.pos;
        if (camPos == null) {
            return;
        }
        PoseStack poseStack = event.getPoseStack();
        SubmitNodeCollector collector = event.getSubmitNodeCollector();

        // Pass A: Persistent 3D Volumetric Spatial Severing Cut Planes (solid ink fissure + glowing sheared borders)
        if (!cuts.isEmpty()) {
            renderPersistentSpatialCuts(poseStack, collector, cuts, camPos, currentTick);
        }

        for (ActiveBurst b : bursts) {
            float progress = b.progress(currentTick);
            if (progress >= 1.0F) {
                continue;
            }
            double midX = (b.x0() + b.x1()) * 0.5 - camPos.x;
            double midY = (b.y0() + b.y1()) * 0.5 - camPos.y;
            double midZ = (b.z0() + b.z1()) * 0.5 - camPos.z;
            if (midX * midX + midY * midY + midZ * midZ > 92.0 * 92.0) {
                continue;
            }

            // Sharp instant onset, clean erasure fade
            float alphaFactor = b.kind() == LineVfxPayload.KIND_STASIS_CUT || b.kind() == LineVfxPayload.KIND_STASIS_LOCK_BOX
                ? (1.0F - progress * progress * 0.65F)
                : (1.0F - progress) * (1.0F - progress * 0.42F);
            int pA = clampAlpha(244.0F * alphaFactor);
            int sA = clampAlpha(178.0F * alphaFactor);
            int iA = clampAlpha(156.0F * alphaFactor);

            Vec3 p0 = new Vec3(b.x0() - camPos.x, b.y0() - camPos.y, b.z0() - camPos.z);
            Vec3 p1 = new Vec3(b.x1() - camPos.x, b.y1() - camPos.y, b.z1() - camPos.z);

            if (hasVolumetricPass(b.kind(), b.variant())) {
                collector.order(3).submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, q) -> {
                    renderBurstVolume(pose, q, b.kind(), p0, p1, b.radius(), progress, b.variant(), pA, sA, iA);
                });
            }
            collector.order(4).submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, c) -> {
                switch (b.kind()) {
                    case LineVfxPayload.KIND_DAGGER_BACKSTAB ->
                        renderDaggerBackstab(pose, c, p0, p1, b.radius(), progress, pA, sA, iA);
                    case LineVfxPayload.KIND_DAGGER_DASH ->
                        renderDaggerDash(pose, c, p0, p1, b.radius(), progress, pA, sA, iA);
                    case LineVfxPayload.KIND_SWORD_THRUST ->
                        renderSwordThrust(pose, c, p0, p1, b.radius(), progress, pA, sA, iA);
                    case LineVfxPayload.KIND_SWORD_CRESCENT ->
                        renderSwordCrescent(pose, c, p0, p1, b.radius(), progress, b.variant(), pA, sA, iA);
                    case LineVfxPayload.KIND_GREATSWORD_CLEAVE ->
                        renderGreatswordCleave(pose, c, p0, p1, b.radius(), progress, pA, sA, iA);
                    case LineVfxPayload.KIND_RIFT_SLASH ->
                        renderRiftSlash(pose, c, p0, p1, b.radius(), progress, pA, sA, iA);
                    case LineVfxPayload.KIND_STASIS_CUT ->
                        renderStasisCut(pose, c, p0, b.radius(), progress, b.variant(), pA, sA, iA);
                    case LineVfxPayload.KIND_STASIS_RELEASE ->
                        renderStasisRelease(pose, c, p0, b.radius(), progress, pA, sA, iA);
                    case LineVfxPayload.KIND_SUMMON_RITUAL ->
                        renderSummonRitual(pose, c, p0, p1, b.radius(), progress, b.variant(), pA, sA, iA);
                    case LineVfxPayload.KIND_AXE_SHATTER ->
                        renderAxeShatter(pose, c, p0, p1, b.radius(), progress, pA, sA, iA);
                    case LineVfxPayload.KIND_ZERO_EXECUTE ->
                        renderZeroExecute(pose, c, p0, b.radius(), progress, pA, sA, iA);
                    case LineVfxPayload.KIND_BOSS_BEAM_TELEGRAPH ->
                        renderBossBeamTelegraph(pose, c, p0, p1, b.radius(), progress, pA, sA, iA);
                    case LineVfxPayload.KIND_BOSS_BEAM_RESOLVE ->
                        renderBossBeamResolve(pose, c, p0, p1, b.radius(), progress, pA, sA, iA);
                    case LineVfxPayload.KIND_SPATIAL_SEAL_RING ->
                        renderSpatialSealRing(pose, c, p0, b.radius(), progress, b.variant(), pA, sA, iA);
                    case LineVfxPayload.KIND_DEFLECT_PLANE ->
                        renderDeflectPlane(pose, c, p0, p1, b.radius(), progress, pA, sA, iA);
                    case LineVfxPayload.KIND_STASIS_LOCK_BOX ->
                        renderStasisLockBox(pose, c, p0, p1, b.radius(), progress, pA, sA, iA);
                    case LineVfxPayload.KIND_SPELL_TRAIL ->
                        renderSpellTrail(pose, c, p0, p1, b.radius(), progress, b.variant(), pA, sA, iA);
                    case LineVfxPayload.KIND_ARTIFACT_PULSE ->
                        renderArtifactPulse(pose, c, p0, p1, b.radius(), progress, b.variant(), pA, sA, iA);
                    default -> {}
                }
            });
        }
    }

    private static void renderDaggerBackstab(PoseStack.Pose pose, VertexConsumer c,
                                             Vec3 from, Vec3 target, float radius, float progress,
                                             int pA, int sA, int iA) {
        Vec3 dir = safeNorm(target.subtract(from));
        Vec3 right = safePerp(dir);
        Vec3 up = dir.cross(right).normalize();
        double s = radius * (0.90 + progress * 0.45);
        // Bleached precision X-excision carved across target's spine
        seg(pose, c, target.add(right.scale(-s)).add(up.scale(-s * 0.72)),
            target.add(right.scale(s)).add(up.scale(s * 0.72)), PALE_R, PALE_G, PALE_B, pA);
        seg(pose, c, target.add(right.scale(-s)).add(up.scale(s * 0.72)),
            target.add(right.scale(s)).add(up.scale(-s * 0.72)), PALE_R, PALE_G, PALE_B, pA);
        // Parallel negative-space shadow cut offset slightly behind
        Vec3 off = dir.scale(-0.08);
        seg(pose, c, target.add(off).add(right.scale(-s * 0.85)).add(up.scale(-s * 0.62)),
            target.add(off).add(right.scale(s * 0.85)).add(up.scale(s * 0.62)), INK_R, INK_G, INK_B, iA);
        // Thrust vector & caliper diamond around strike point
        seg(pose, c, from, target.add(dir.scale(0.55)), ASH_R, ASH_G, ASH_B, sA);
        diamond(pose, c, target, right, up, s * 0.48, ASH_R, ASH_G, ASH_B, sA);
    }

    private static void renderDaggerDash(PoseStack.Pose pose, VertexConsumer c,
                                         Vec3 p0, Vec3 p1, float radius, float progress,
                                         int pA, int sA, int iA) {
        Vec3 delta = p1.subtract(p0);
        Vec3 dir = safeNorm(delta);
        Vec3 right = safePerp(dir);
        Vec3 up = dir.cross(right).normalize();
        double w = Math.max(0.22, radius * 0.42) * (1.0 - progress * 0.55);
        // Cropped space-fold triple hairline ribbon
        seg(pose, c, p0, p1, PALE_R, PALE_G, PALE_B, pA);
        seg(pose, c, p0.add(right.scale(w)), p1.add(right.scale(w * 0.4)), ASH_R, ASH_G, ASH_B, sA);
        seg(pose, c, p0.add(right.scale(-w)), p1.add(right.scale(-w * 0.4)), INK_R, INK_G, INK_B, iA);
        // Start/end coordinate ticks (pure Nihility excision markers)
        double tick = w * 1.1;
        seg(pose, c, p0.add(up.scale(-tick)), p0.add(up.scale(tick)), ASH_R, ASH_G, ASH_B, sA);
        seg(pose, c, p1.add(up.scale(-tick)), p1.add(up.scale(tick)), PALE_R, PALE_G, PALE_B, pA);
    }

    private static void renderSwordThrust(PoseStack.Pose pose, VertexConsumer c,
                                          Vec3 p0, Vec3 p1, float radius, float progress,
                                          int pA, int sA, int iA) {
        Vec3 delta = p1.subtract(p0);
        Vec3 dir = safeNorm(delta);
        Vec3 right = safePerp(dir);
        Vec3 up = dir.cross(right).normalize();
        // Razor central axis lance + flanking erasure filaments
        seg(pose, c, p0, p1.add(dir.scale(0.85)), PALE_R, PALE_G, PALE_B, pA);
        double spread = 0.24 * (1.0 - progress * 0.45);
        seg(pose, c, p0.add(right.scale(spread)), p1.add(dir.scale(0.55)), ASH_R, ASH_G, ASH_B, sA);
        seg(pose, c, p0.add(right.scale(-spread)), p1.add(dir.scale(0.55)), ASH_R, ASH_G, ASH_B, sA);
        seg(pose, c, p0.add(up.scale(spread)), p1.add(dir.scale(0.55)), INK_R, INK_G, INK_B, iA);
        // 3 expanding caliper rings along the thrust vector
        for (int k = 1; k <= 3; k++) {
            double t = k * 0.28;
            Vec3 center = p0.add(delta.scale(t));
            double r = radius * (0.28 + k * 0.14 + progress * 0.35);
            ringOnPlane(pose, c, center, right, up, r, 24,
                k == 3 ? PALE_R : ASH_R, k == 3 ? PALE_G : ASH_G, k == 3 ? PALE_B : ASH_B, sA);
        }
    }

    private static void renderSwordCrescent(PoseStack.Pose pose, VertexConsumer c,
                                            Vec3 center, Vec3 tip, float radius, float progress, byte variant,
                                            int pA, int sA, int iA) {
        Vec3 fwd = safeNorm(tip.subtract(center));
        Vec3 right = safePerp(fwd);
        Vec3 up = right.cross(fwd).normalize();
        double tilt = (variant % 2 == 0) ? 0.34 : -0.34;
        double r = radius * (0.95 + progress * 0.25);
        int segs = 24;
        Vec3 prevOuter = null;
        Vec3 prevInner = null;
        for (int i = 0; i <= segs; i++) {
            double u = (i / (double) segs) * 2.0 - 1.0;
            double ang = u * 1.24;
            double bulge = Math.cos(ang) * r * 0.68;
            double lat = Math.sin(ang) * r;
            double vert = lat * tilt;
            Vec3 outer = center.add(fwd.scale(bulge)).add(right.scale(lat)).add(up.scale(vert));
            Vec3 inner = center.add(fwd.scale(bulge * 0.56)).add(right.scale(lat * 0.84)).add(up.scale(vert * 0.84));
            if (prevOuter != null) {
                seg(pose, c, prevOuter, outer, PALE_R, PALE_G, PALE_B, pA);
                seg(pose, c, prevInner, inner, INK_R, INK_G, INK_B, iA);
            }
            if (i % 6 == 0) {
                seg(pose, c, inner, outer, ASH_R, ASH_G, ASH_B, sA);
            }
            prevOuter = outer;
            prevInner = inner;
        }
    }

    private static void renderGreatswordCleave(PoseStack.Pose pose, VertexConsumer c,
                                               Vec3 center, Vec3 tip, float radius, float progress,
                                               int pA, int sA, int iA) {
        Vec3 fwd = safeNorm(new Vec3(tip.x - center.x, 0.0, tip.z - center.z));
        Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x);
        double halfW = radius * (0.95 + progress * 0.20);
        double h = 1.65 * (1.0 - progress * 0.45);
        // Ground-cleaving negative-space planar frame + fractured ribs
        Vec3 leftPt = center.add(right.scale(-halfW)).add(fwd.scale(-0.65));
        Vec3 rightPt = center.add(right.scale(halfW)).add(fwd.scale(-0.65));
        Vec3 crest = center.add(fwd.scale(1.15));
        seg(pose, c, leftPt, crest, PALE_R, PALE_G, PALE_B, pA);
        seg(pose, c, crest, rightPt, PALE_R, PALE_G, PALE_B, pA);
        seg(pose, c, leftPt.add(0, h * 0.6, 0), crest.add(0, h, 0), ASH_R, ASH_G, ASH_B, sA);
        seg(pose, c, crest.add(0, h, 0), rightPt.add(0, h * 0.6, 0), ASH_R, ASH_G, ASH_B, sA);
        for (int k = -2; k <= 2; k++) {
            double frac = k * 0.42;
            Vec3 base = center.add(right.scale(frac * halfW)).add(fwd.scale((1.0 - Math.abs(frac)) * 1.1));
            double ribH = h * (1.0 - Math.abs(frac) * 0.45);
            seg(pose, c, base, base.add(0, ribH, 0), k == 0 ? PALE_R : INK_R, k == 0 ? PALE_G : INK_G, k == 0 ? PALE_B : INK_B, k == 0 ? pA : iA);
        }
    }

    private static void renderRiftSlash(PoseStack.Pose pose, VertexConsumer c,
                                        Vec3 origin, Vec3 tip, float radius, float progress,
                                        int pA, int sA, int iA) {
        Vec3 fwd = safeNorm(tip.subtract(origin));
        Vec3 right = safePerp(fwd);
        Vec3 up = right.cross(fwd).normalize();
        double r = Math.min(4.2, radius) * (0.85 + progress * 0.25);
        int segs = 24;
        Vec3 prev = null;
        for (int i = 0; i <= segs; i++) {
            double ang = ((i / (double) segs) * 2.0 - 1.0) * 1.18;
            Vec3 pt = origin.add(fwd.scale(Math.cos(ang) * r)).add(right.scale(Math.sin(ang) * r)).add(up.scale(Math.sin(ang) * 0.22));
            if (prev != null) {
                seg(pose, c, prev, pt, PALE_R, PALE_G, PALE_B, pA);
                seg(pose, c, prev.add(0, -0.14, 0), pt.add(0, -0.14, 0), INK_R, INK_G, INK_B, iA);
            }
            prev = pt;
        }
        seg(pose, c, origin, origin.add(fwd.scale(r)), ASH_R, ASH_G, ASH_B, sA);
    }

    /** Persistent 3D fracture slash hovering across a frozen target (or crisp hit cross-cut). */
    private static void renderStasisCut(PoseStack.Pose pose, VertexConsumer c,
                                        Vec3 center, float radius, float progress, byte variant,
                                        int pA, int sA, int iA) {
        double angle = (variant & 7) * 0.68 + 0.35;
        double pitch = ((variant & 3) - 1.5) * 0.42;
        Vec3 cutDir = new Vec3(Math.cos(angle) * Math.cos(pitch), Math.sin(pitch), Math.sin(angle) * Math.cos(pitch)).normalize();
        Vec3 perp = safePerp(cutDir);
        double len = radius * (1.15 + Math.min(0.35, progress * 0.25));
        // Primary bleached fracture line + micro coordinate ticks at both endpoints
        Vec3 a = center.add(cutDir.scale(-len));
        Vec3 b = center.add(cutDir.scale(len));
        seg(pose, c, a, b, PALE_R, PALE_G, PALE_B, pA);
        seg(pose, c, a.add(perp.scale(0.06)), b.add(perp.scale(0.06)), INK_R, INK_G, INK_B, iA);
        seg(pose, c, a.add(perp.scale(-0.14)), a.add(perp.scale(0.14)), ASH_R, ASH_G, ASH_B, sA);
        seg(pose, c, b.add(perp.scale(-0.14)), b.add(perp.scale(0.14)), ASH_R, ASH_G, ASH_B, sA);
    }

    private static void renderStasisRelease(PoseStack.Pose pose, VertexConsumer c,
                                            Vec3 center, float radius, float progress,
                                            int pA, int sA, int iA) {
        double r = radius * (0.45 + progress * 1.45);
        Vec3 rx = new Vec3(1, 0, 0), ry = new Vec3(0, 1, 0), rz = new Vec3(0, 0, 1);
        ringOnPlane(pose, c, center, rx, rz, r, 28, PALE_R, PALE_G, PALE_B, pA);
        ringOnPlane(pose, c, center, rx, ry, r * 0.78, 24, ASH_R, ASH_G, ASH_B, sA);
        // Shattered orthogonal erasure crossbars
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3.0 + progress * 0.35;
            Vec3 d = new Vec3(Math.cos(a), (i % 2 == 0 ? 0.45 : -0.45), Math.sin(a)).normalize();
            seg(pose, c, center.add(d.scale(r * 0.32)), center.add(d.scale(r * 1.25)),
                i % 2 == 0 ? PALE_R : INK_R, i % 2 == 0 ? PALE_G : INK_G, i % 2 == 0 ? PALE_B : INK_B, i % 2 == 0 ? pA : iA);
        }
    }

    private static void renderSummonRitual(PoseStack.Pose pose, VertexConsumer c,
                                           Vec3 base, Vec3 top, float radius, float progress, byte variant,
                                           int pA, int sA, int iA) {
        Vec3 rx = new Vec3(1, 0, 0), rz = new Vec3(0, 0, 1);
        double r = radius * (0.85 + Math.sin(progress * Math.PI) * 0.25);
        ringOnPlane(pose, c, base.add(0, 0.14, 0), rx, rz, r, 32, PALE_R, PALE_G, PALE_B, pA);
        ringOnPlane(pose, c, base.add(0, 0.16, 0), rx, rz, r * 0.65, 24, ASH_R, ASH_G, ASH_B, sA);
        double h = Math.max(2.5, top.y - base.y);
        double curY = base.y + h * (1.0 - progress * 0.35);
        ringOnPlane(pose, c, new Vec3(base.x, curY, base.z), rx, rz, r * (1.0 - progress * 0.45), 24, PALE_R, PALE_G, PALE_B, sA);
        // 4 cardinal excision pillars + inner empty-set slash
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI * 0.5 + progress * (variant > 0 ? 0.9 : 0.45);
            Vec3 foot = base.add(Math.cos(a) * r, 0.12, Math.sin(a) * r);
            seg(pose, c, foot, foot.add(0, h * (1.0 - progress * 0.3), 0),
                i % 2 == 0 ? PALE_R : INK_R, i % 2 == 0 ? PALE_G : INK_G, i % 2 == 0 ? PALE_B : INK_B, i % 2 == 0 ? pA : iA);
        }
        seg(pose, c, base.add(-r, 0.18, -r), base.add(r, 0.18, r), PALE_R, PALE_G, PALE_B, pA);
    }

    private static void renderAxeShatter(PoseStack.Pose pose, VertexConsumer c,
                                         Vec3 origin, Vec3 tip, float radius, float progress,
                                         int pA, int sA, int iA) {
        Vec3 fwd = safeNorm(new Vec3(tip.x - origin.x, 0.0, tip.z - origin.z));
        Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x);
        double reach = Math.max(2.4, radius) * (0.75 + progress * 0.35);
        // Vertical splitting plane + radiating ground fault spokes
        seg(pose, c, origin.add(0, 1.8 * (1.0 - progress * 0.6), 0), origin.add(fwd.scale(reach)), PALE_R, PALE_G, PALE_B, pA);
        seg(pose, c, origin, origin.add(fwd.scale(reach)), INK_R, INK_G, INK_B, iA);
        for (int i = -2; i <= 2; i++) {
            double ang = i * 0.34;
            Vec3 spoke = fwd.scale(Math.cos(ang)).add(right.scale(Math.sin(ang))).normalize();
            seg(pose, c, origin.add(spoke.scale(0.5)), origin.add(spoke.scale(reach * (1.0 - Math.abs(i) * 0.14))),
                i == 0 ? PALE_R : ASH_R, i == 0 ? PALE_G : ASH_G, i == 0 ? PALE_B : ASH_B, sA);
        }
        ringOnPlane(pose, c, origin.add(fwd.scale(reach * 0.55)), right, fwd, reach * 0.45, 24, ASH_R, ASH_G, ASH_B, sA);
    }

    private static void renderZeroExecute(PoseStack.Pose pose, VertexConsumer c,
                                          Vec3 center, float radius, float progress,
                                          int pA, int sA, int iA) {
        double r = radius * (0.75 + progress * 0.55);
        Vec3 rx = new Vec3(1, 0, 0), ry = new Vec3(0, 1, 0), rz = new Vec3(0, 0, 1);
        // Iconic empty-set (∅) erasure rings + diagonal excision slash
        ringOnPlane(pose, c, center, rx, rz, r, 28, PALE_R, PALE_G, PALE_B, pA);
        ringOnPlane(pose, c, center, rx, ry, r * 0.85, 24, ASH_R, ASH_G, ASH_B, sA);
        seg(pose, c, center.add(-r * 1.25, -r * 1.15, -r * 0.6), center.add(r * 1.25, r * 1.15, r * 0.6), PALE_R, PALE_G, PALE_B, pA);
        seg(pose, c, center.add(-r * 1.25, r * 1.15, -r * 0.6), center.add(r * 1.25, -r * 1.15, r * 0.6), INK_R, INK_G, INK_B, iA);
    }

    private static void renderBossBeamTelegraph(PoseStack.Pose pose, VertexConsumer c,
                                                Vec3 p0, Vec3 p1, float radius, float progress,
                                                int pA, int sA, int iA) {
        Vec3 delta = p1.subtract(p0);
        double len = delta.length();
        if (len < 1.0E-4) return;
        Vec3 dir = delta.scale(1.0 / len);
        Vec3 right = safePerp(dir);
        Vec3 up = dir.cross(right).normalize();
        // Crisp dashed caliper sightline warning before beam excision
        int dashes = Math.max(4, Math.min(20, (int) (len / 1.1)));
        for (int i = 0; i < dashes; i++) {
            double t0 = i / (double) dashes;
            double t1 = Math.min(1.0, (i + 0.58) / (double) dashes);
            seg(pose, c, p0.add(delta.scale(t0)), p0.add(delta.scale(t1)), PALE_R, PALE_G, PALE_B, pA);
        }
        // Converging side rail lines showing exact beam width
        double w = Math.max(0.4, radius) * (1.25 - progress * 0.55);
        seg(pose, c, p0.add(right.scale(w)), p1.add(right.scale(w)), ASH_R, ASH_G, ASH_B, sA);
        seg(pose, c, p0.add(right.scale(-w)), p1.add(right.scale(-w)), ASH_R, ASH_G, ASH_B, sA);
        ringOnPlane(pose, c, p0.add(delta.scale(progress)), right, up, w * 0.9, 24, INK_R, INK_G, INK_B, iA);
    }

    private static void renderBossBeamResolve(PoseStack.Pose pose, VertexConsumer c,
                                              Vec3 p0, Vec3 p1, float radius, float progress,
                                              int pA, int sA, int iA) {
        Vec3 delta = p1.subtract(p0);
        Vec3 dir = safeNorm(delta);
        Vec3 right = safePerp(dir);
        Vec3 up = dir.cross(right).normalize();
        double w = Math.max(0.55, radius) * (1.0 - progress * 0.45);
        // Core whiteout axis + 4 box-corridor rails + cross-excision rings
        seg(pose, c, p0, p1, PALE_R, PALE_G, PALE_B, pA);
        Vec3[] corners = {
            right.scale(w).add(up.scale(w)),
            right.scale(-w).add(up.scale(w)),
            right.scale(-w).add(up.scale(-w)),
            right.scale(w).add(up.scale(-w))
        };
        for (int i = 0; i < 4; i++) {
            seg(pose, c, p0.add(corners[i]), p1.add(corners[i]),
                i % 2 == 0 ? PALE_R : INK_R, i % 2 == 0 ? PALE_G : INK_G, i % 2 == 0 ? PALE_B : INK_B, i % 2 == 0 ? pA : iA);
        }
        for (int k = 1; k <= 5; k++) {
            Vec3 mid = p0.add(delta.scale(k / 6.0));
            ringOnPlane(pose, c, mid, right, up, w * (1.1 + progress * 0.35), 24, ASH_R, ASH_G, ASH_B, sA);
        }
    }

    private static void renderSpatialSealRing(PoseStack.Pose pose, VertexConsumer c,
                                              Vec3 center, float radius, float progress, byte variant,
                                              int pA, int sA, int iA) {
        Vec3 rx = new Vec3(1, 0, 0), rz = new Vec3(0, 0, 1);
        double expand = (variant & 1) == 0 ? (0.78 + progress * 0.42) : (1.15 - progress * 0.35);
        double r = radius * expand;
        ringOnPlane(pose, c, center, rx, rz, r, 32, PALE_R, PALE_G, PALE_B, pA);
        ringOnPlane(pose, c, center.add(0, 0.08, 0), rx, rz, r * 0.78, 24, INK_R, INK_G, INK_B, iA);
        // 8 compass ruler ticks around ring perimeter
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI * 0.25 + progress * 0.25;
            Vec3 dir = new Vec3(Math.cos(a), 0.0, Math.sin(a));
            seg(pose, c, center.add(dir.scale(r * 0.88)), center.add(dir.scale(r * 1.12)), ASH_R, ASH_G, ASH_B, sA);
        }
    }

    private static void renderDeflectPlane(PoseStack.Pose pose, VertexConsumer c,
                                           Vec3 center, Vec3 reflectedTip, float radius, float progress,
                                           int pA, int sA, int iA) {
        Vec3 normal = safeNorm(reflectedTip.subtract(center));
        Vec3 right = safePerp(normal);
        Vec3 up = normal.cross(right).normalize();
        double s = radius * (0.85 + progress * 0.35);
        // Angled geometric diamond barrier plane + crisp rebound vector line
        diamond(pose, c, center, right, up, s, PALE_R, PALE_G, PALE_B, pA);
        diamond(pose, c, center.add(normal.scale(0.06)), right, up, s * 0.65, INK_R, INK_G, INK_B, iA);
        seg(pose, c, center, center.add(normal.scale(s * 1.85)), ASH_R, ASH_G, ASH_B, sA);
    }

    /** Visual Time Stasis lock frame: crisp white corner brackets + stillness ruler ticks around frozen target. */
    private static void renderStasisLockBox(PoseStack.Pose pose, VertexConsumer c,
                                            Vec3 baseCenter, Vec3 topCenter, float halfWidth, float progress,
                                            int pA, int sA, int iA) {
        double hw = Math.max(0.32, halfWidth) * 1.12;
        double y0 = baseCenter.y;
        double y1 = Math.max(baseCenter.y + 0.55, topCenter.y);
        double cornerLen = Math.min(hw * 0.58, (y1 - y0) * 0.28);
        double[][] signs = { {1, 1}, {1, -1}, {-1, 1}, {-1, -1} };
        for (double[] sg : signs) {
            double sx = sg[0], sz = sg[1];
            Vec3 bCorner = new Vec3(baseCenter.x + sx * hw, y0, baseCenter.z + sz * hw);
            Vec3 tCorner = new Vec3(baseCenter.x + sx * hw, y1, baseCenter.z + sz * hw);
            // Bottom L-brackets
            seg(pose, c, bCorner, bCorner.add(-sx * cornerLen, 0, 0), PALE_R, PALE_G, PALE_B, pA);
            seg(pose, c, bCorner, bCorner.add(0, 0, -sz * cornerLen), PALE_R, PALE_G, PALE_B, pA);
            seg(pose, c, bCorner, bCorner.add(0, cornerLen, 0), ASH_R, ASH_G, ASH_B, sA);
            // Top L-brackets
            seg(pose, c, tCorner, tCorner.add(-sx * cornerLen, 0, 0), PALE_R, PALE_G, PALE_B, pA);
            seg(pose, c, tCorner, tCorner.add(0, 0, -sz * cornerLen), PALE_R, PALE_G, PALE_B, pA);
            seg(pose, c, tCorner, tCorner.add(0, -cornerLen, 0), ASH_R, ASH_G, ASH_B, sA);
        }
        // Horizontal stillness meridian ring at mid-height
        Vec3 mid = new Vec3(baseCenter.x, (y0 + y1) * 0.5, baseCenter.z);
        ringOnPlane(pose, c, mid, new Vec3(1, 0, 0), new Vec3(0, 0, 1), hw * 1.18, 24, INK_R, INK_G, INK_B, iA);
    }

    private static void renderSpellTrail(PoseStack.Pose pose, VertexConsumer c,
                                         Vec3 p0, Vec3 p1, float radius, float progress, byte variant,
                                         int pA, int sA, int iA) {
        Vec3 dir = safeNorm(p1.subtract(p0));
        Vec3 right = safePerp(dir);
        double w = Math.max(0.10, radius * 0.30) * (1.0 - progress * 0.5);
        seg(pose, c, p0, p1, PALE_R, PALE_G, PALE_B, pA);
        seg(pose, c, p0.add(right.scale(w)), p1, ASH_R, ASH_G, ASH_B, sA);
        seg(pose, c, p0.add(right.scale(-w)), p1, INK_R, INK_G, INK_B, iA);
    }

    private static void renderArtifactPulse(PoseStack.Pose pose, VertexConsumer c,
                                            Vec3 p0, Vec3 p1, float radius, float progress, byte variant,
                                            int pA, int sA, int iA) {
        double r = radius * (0.55 + progress * 0.85);
        Vec3 rx = new Vec3(1, 0, 0), ry = new Vec3(0, 1, 0), rz = new Vec3(0, 0, 1);
        ringOnPlane(pose, c, p0, rx, rz, r, 28, PALE_R, PALE_G, PALE_B, pA);
        diamond(pose, c, p0, rx, ry, r * 0.72, ASH_R, ASH_G, ASH_B, sA);
        if (p1.distanceToSqr(p0) > 0.04) {
            seg(pose, c, p0, p1, PALE_R, PALE_G, PALE_B, pA);
        } else {
            diamond(pose, c, p0, rz, ry, r * 0.52, INK_R, INK_G, INK_B, iA);
        }
    }

    private static void diamond(PoseStack.Pose pose, VertexConsumer c, Vec3 center,
                                Vec3 u, Vec3 v, double r, int cr, int cg, int cb, int ca) {
        Vec3 a = center.add(u.scale(r));
        Vec3 b = center.add(v.scale(r));
        Vec3 d = center.add(u.scale(-r));
        Vec3 e = center.add(v.scale(-r));
        seg(pose, c, a, b, cr, cg, cb, ca);
        seg(pose, c, b, d, cr, cg, cb, ca);
        seg(pose, c, d, e, cr, cg, cb, ca);
        seg(pose, c, e, a, cr, cg, cb, ca);
    }

    private static void ringOnPlane(PoseStack.Pose pose, VertexConsumer c, Vec3 center,
                                    Vec3 u, Vec3 v, double r, int segs,
                                    int cr, int cg, int cb, int ca) {
        Vec3 prev = null;
        for (int i = 0; i <= segs; i++) {
            double a = (Math.PI * 2.0 * i) / segs;
            Vec3 pt = center.add(u.scale(Math.cos(a) * r)).add(v.scale(Math.sin(a) * r));
            if (prev != null) {
                seg(pose, c, prev, pt, cr, cg, cb, ca);
            }
            prev = pt;
        }
    }

    private static void seg(PoseStack.Pose pose, VertexConsumer c, Vec3 a, Vec3 b,
                            int r, int g, int bl, int alpha) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        float nx = len > 1.0E-5 ? (float) (d.x / len) : 0.0F;
        float ny = len > 1.0E-5 ? (float) (d.y / len) : 1.0F;
        float nz = len > 1.0E-5 ? (float) (d.z / len) : 0.0F;
        float lineWidth = (r == INK_R && g == INK_G && bl == INK_B)
            ? 2.0F
            : ((r == PALE_R && g == PALE_G && bl == PALE_B) ? 1.75F : 1.25F);
        c.addVertex(pose, (float) a.x, (float) a.y, (float) a.z)
            .setColor(r, g, bl, alpha).setNormal(pose, nx, ny, nz).setLineWidth(lineWidth);
        c.addVertex(pose, (float) b.x, (float) b.y, (float) b.z)
            .setColor(r, g, bl, alpha).setNormal(pose, nx, ny, nz).setLineWidth(lineWidth);
    }

    private static Vec3 safeNorm(Vec3 v) {
        double len = v.length();
        return len > 1.0E-5 ? v.scale(1.0 / len) : new Vec3(0.0, 0.0, 1.0);
    }

    private static Vec3 safePerp(Vec3 dir) {
        Vec3 up = Math.abs(dir.y) > 0.92 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        return safeNorm(dir.cross(up));
    }

    private static int clampAlpha(float v) {
        return Math.max(10, Math.min(248, Math.round(v)));
    }

    private static boolean hasVolumetricPass(byte kind, byte variant) {
        return switch (kind) {
            case LineVfxPayload.KIND_SWORD_CRESCENT,
                 LineVfxPayload.KIND_RIFT_SLASH,
                 LineVfxPayload.KIND_GREATSWORD_CLEAVE,
                 LineVfxPayload.KIND_BOSS_BEAM_RESOLVE,
                 LineVfxPayload.KIND_SWORD_THRUST,
                 LineVfxPayload.KIND_STASIS_RELEASE,
                 LineVfxPayload.KIND_ZERO_EXECUTE,
                 LineVfxPayload.KIND_SUMMON_RITUAL,
                 LineVfxPayload.KIND_AXE_SHATTER -> true;
            case LineVfxPayload.KIND_STASIS_LOCK_BOX -> variant == 1;
            default -> false;
        };
    }

    /**
     * Renders persistent 3D Spatial Severing Cut Planes as tangible dual-pass volumetric fissures:
     * deep obsidian-ink core blade plane + twin luminous bleached-white sheared edges + high-tension closure pulse.
     */
    private static void renderPersistentSpatialCuts(PoseStack poseStack, SubmitNodeCollector collector,
                                                    List<CutEntry> cuts, Vec3 camPos, double currentTick) {
        collector.order(3).submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, q) -> {
            for (CutEntry cut : cuts) {
                Vec3 a = new Vec3(cut.x0() - camPos.x, cut.y0() - camPos.y, cut.z0() - camPos.z);
                Vec3 b = new Vec3(cut.x1() - camPos.x, cut.y1() - camPos.y, cut.z1() - camPos.z);
                Vec3 mid = a.add(b).scale(0.5);
                if (mid.lengthSqr() > 78.0 * 78.0) {
                    continue;
                }
                Vec3 dir = safeNorm(b.subtract(a));
                Vec3 norm = safeNorm(new Vec3(cut.nx(), cut.ny(), cut.nz()));
                Vec3 span = safeNorm(dir.cross(norm));
                float age = cut.ageRatio();
                // Closing snap compression in final 20% of lifetime
                float widthScale = cut.frozenInStasis()
                    ? 1.08F
                    : (age > 0.80F ? Math.max(0.18F, 1.0F - (age - 0.80F) * 4.0F) : 1.0F);
                double tremor = NihilityVfxPolicy.computeSpatialCutTremor(currentTick, age, cut.hostile(), cut.frozenInStasis());
                double w = Math.max(0.28, cut.halfWidth() * (cut.hostile() ? 0.54 : 0.42) * widthScale);
                double edgeW = w * (cut.hostile() ? 0.18 : 0.24);
                int coreAlpha = clampAlpha(cut.hostile() ? 225.0F : (cut.frozenInStasis() ? 195.0F : 178.0F * (1.0F - age * 0.25F)));
                int rimAlpha = clampAlpha(cut.hostile() ? 248.0F : (cut.frozenInStasis() ? 225.0F : (age > 0.75F ? 245.0F : 205.0F)));

                Vec3 jitter = norm.scale(tremor);
                Vec3 a0 = a.add(jitter);
                Vec3 b0 = b.add(jitter);
                // Deep negative-space obsidian-ink fissure core quad
                quadBoth(pose, q,
                    a0.add(span.scale(-w)), b0.add(span.scale(-w)),
                    b0.add(span.scale(w)), a0.add(span.scale(w)),
                    INK_R, INK_G, INK_B, coreAlpha);
                // Twin luminous bleached-white sheared edge ribbons
                quadBoth(pose, q,
                    a0.add(span.scale(w)), b0.add(span.scale(w)),
                    b0.add(span.scale(w + edgeW)), a0.add(span.scale(w + edgeW)),
                    PALE_R, PALE_G, PALE_B, rimAlpha);
                quadBoth(pose, q,
                    a0.add(span.scale(-w - edgeW)), b0.add(span.scale(-w - edgeW)),
                    b0.add(span.scale(-w)), a0.add(span.scale(-w)),
                    PALE_R, PALE_G, PALE_B, rimAlpha);
                // Center fracture light seam
                double seam = Math.max(0.035, edgeW * 0.45);
                quadBoth(pose, q,
                    a0.add(span.scale(-seam)).add(norm.scale(0.02)), b0.add(span.scale(-seam)).add(norm.scale(0.02)),
                    b0.add(span.scale(seam)).add(norm.scale(0.02)), a0.add(span.scale(seam)).add(norm.scale(0.02)),
                    PALE_R, PALE_G, PALE_B, clampAlpha(rimAlpha * 0.85F));
            }
        });

        collector.order(4).submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, c) -> {
            for (CutEntry cut : cuts) {
                Vec3 a = new Vec3(cut.x0() - camPos.x, cut.y0() - camPos.y, cut.z0() - camPos.z);
                Vec3 b = new Vec3(cut.x1() - camPos.x, cut.y1() - camPos.y, cut.z1() - camPos.z);
                Vec3 mid = a.add(b).scale(0.5);
                if (mid.lengthSqr() > 78.0 * 78.0) {
                    continue;
                }
                Vec3 dir = safeNorm(b.subtract(a));
                Vec3 norm = safeNorm(new Vec3(cut.nx(), cut.ny(), cut.nz()));
                Vec3 span = safeNorm(dir.cross(norm));
                float age = cut.ageRatio();
                float widthScale = cut.frozenInStasis()
                    ? 1.08F
                    : (age > 0.80F ? Math.max(0.18F, 1.0F - (age - 0.80F) * 4.0F) : 1.0F);
                double w = Math.max(0.32, cut.halfWidth() * 0.52 * widthScale);
                int pA = clampAlpha(cut.frozenInStasis() ? 245.0F : 232.0F);
                int sA = clampAlpha(185.0F);
                seg(pose, c, a.add(span.scale(w)), b.add(span.scale(w)), PALE_R, PALE_G, PALE_B, pA);
                seg(pose, c, a.add(span.scale(-w)), b.add(span.scale(-w)), PALE_R, PALE_G, PALE_B, pA);
                seg(pose, c, a.add(span.scale(-w)), a.add(span.scale(w)), ASH_R, ASH_G, ASH_B, sA);
                seg(pose, c, b.add(span.scale(-w)), b.add(span.scale(w)), ASH_R, ASH_G, ASH_B, sA);
                if (cut.hostile()) {
                    // Serrated inverted obsidian-ash cross-teeth along hostile Boss cuts (instant danger readability!)
                    int teeth = 6;
                    for (int t = 1; t < teeth; t++) {
                        double frac = t / (double) teeth;
                        Vec3 pt = a.lerp(b, frac);
                        double sgn = (t % 2 == 0) ? 1.0 : -1.0;
                        seg(pose, c, pt.add(span.scale(-w * 1.25)), pt.add(span.scale(w * 1.25)).add(dir.scale(0.18 * sgn)),
                            INK_R, INK_G, INK_B, 230);
                        seg(pose, c, pt.add(span.scale(-w * 1.15)).add(norm.scale(0.05)),
                            pt.add(span.scale(w * 1.15)).add(norm.scale(-0.05)), PALE_R, PALE_G, PALE_B, pA);
                    }
                }
                if (cut.frozenInStasis()) {
                    diamond(pose, c, mid, dir, span, w * 1.15, PALE_R, PALE_G, PALE_B, pA);
                }
            }
        });
    }

    private static void renderBurstVolume(PoseStack.Pose pose, VertexConsumer q, byte kind,
                                          Vec3 p0, Vec3 p1, float radius, float progress, byte variant,
                                          int pA, int sA, int iA) {
        switch (kind) {
            case LineVfxPayload.KIND_SWORD_CRESCENT, LineVfxPayload.KIND_RIFT_SLASH -> {
                Vec3 fwd = safeNorm(p1.subtract(p0));
                Vec3 right = safePerp(fwd);
                Vec3 up = right.cross(fwd).normalize();
                double rOuter = Math.min(4.8, Math.max(1.8, radius)) * (0.85 + progress * 0.28);
                double rInner = rOuter * 0.52;
                int segs = 24;
                int bladeA = clampAlpha(pA * 0.58F);
                int inkA = clampAlpha(iA * 0.72F);
                for (int i = 0; i < segs; i++) {
                    double a0 = ((i / (double) segs) * 2.0 - 1.0) * 1.18;
                    double a1 = (((i + 1) / (double) segs) * 2.0 - 1.0) * 1.18;
                    Vec3 o0 = p0.add(fwd.scale(Math.cos(a0) * rOuter)).add(right.scale(Math.sin(a0) * rOuter)).add(up.scale(Math.sin(a0) * 0.24));
                    Vec3 o1 = p0.add(fwd.scale(Math.cos(a1) * rOuter)).add(right.scale(Math.sin(a1) * rOuter)).add(up.scale(Math.sin(a1) * 0.24));
                    Vec3 n0 = p0.add(fwd.scale(Math.cos(a0) * rInner)).add(right.scale(Math.sin(a0) * rInner));
                    Vec3 n1 = p0.add(fwd.scale(Math.cos(a1) * rInner)).add(right.scale(Math.sin(a1) * rInner));
                    quadBoth(pose, q, n0, o0, o1, n1, PALE_R, PALE_G, PALE_B, bladeA);
                    quadBoth(pose, q, n0.add(0, -0.14, 0), n1.add(0, -0.14, 0), o1.add(0, -0.14, 0), o0.add(0, -0.14, 0), INK_R, INK_G, INK_B, inkA);
                }
            }
            case LineVfxPayload.KIND_GREATSWORD_CLEAVE -> {
                Vec3 fwd = safeNorm(p1.subtract(p0));
                Vec3 right = safePerp(fwd);
                double halfW = Math.max(1.6, radius * 0.92);
                double h = Math.max(1.1, radius * 0.45) * (1.0 - progress * 0.45);
                Vec3 leftPt = p0.add(right.scale(-halfW)).add(fwd.scale(-0.55));
                Vec3 rightPt = p0.add(right.scale(halfW)).add(fwd.scale(-0.55));
                Vec3 crest = p0.add(fwd.scale(1.25));
                int wallA = clampAlpha(pA * 0.48F);
                int darkA = clampAlpha(iA * 0.68F);
                quadBoth(pose, q, leftPt, crest, crest.add(0, h, 0), leftPt.add(0, h * 0.65, 0), PALE_R, PALE_G, PALE_B, wallA);
                quadBoth(pose, q, crest, rightPt, rightPt.add(0, h * 0.65, 0), crest.add(0, h, 0), PALE_R, PALE_G, PALE_B, wallA);
                quadBoth(pose, q, leftPt.add(fwd.scale(-0.22)), crest.add(fwd.scale(-0.22)),
                    crest.add(fwd.scale(-0.22)).add(0, h * 0.85, 0), leftPt.add(fwd.scale(-0.22)).add(0, h * 0.5, 0),
                    INK_R, INK_G, INK_B, darkA);
                quadBoth(pose, q, crest.add(fwd.scale(-0.22)), rightPt.add(fwd.scale(-0.22)),
                    rightPt.add(fwd.scale(-0.22)).add(0, h * 0.5, 0), crest.add(fwd.scale(-0.22)).add(0, h * 0.85, 0),
                    INK_R, INK_G, INK_B, darkA);
            }
            case LineVfxPayload.KIND_BOSS_BEAM_RESOLVE, LineVfxPayload.KIND_SWORD_THRUST -> {
                Vec3 delta = p1.subtract(p0);
                if (delta.lengthSqr() < 1.0E-4) return;
                Vec3 dir = delta.normalize();
                Vec3 right = safePerp(dir);
                Vec3 up = dir.cross(right).normalize();
                double coreR = (kind == LineVfxPayload.KIND_BOSS_BEAM_RESOLVE ? Math.max(0.28, radius * 0.65) : 0.16) * (1.0 - progress * 0.55);
                double shellR = coreR * 1.85;
                int coreA = clampAlpha(pA * 0.72F);
                int shellA = clampAlpha(iA * 0.52F);
                // Crossed volumetric beam core + negative-space outer jacket
                quadBoth(pose, q, p0.add(right.scale(-coreR)), p1.add(right.scale(-coreR)), p1.add(right.scale(coreR)), p0.add(right.scale(coreR)), PALE_R, PALE_G, PALE_B, coreA);
                quadBoth(pose, q, p0.add(up.scale(-coreR)), p1.add(up.scale(-coreR)), p1.add(up.scale(coreR)), p0.add(up.scale(coreR)), PALE_R, PALE_G, PALE_B, coreA);
                quadBoth(pose, q, p0.add(right.scale(-shellR)), p1.add(right.scale(-shellR)), p1.add(right.scale(shellR)), p0.add(right.scale(shellR)), INK_R, INK_G, INK_B, shellA);
                quadBoth(pose, q, p0.add(up.scale(-shellR)), p1.add(up.scale(-shellR)), p1.add(up.scale(shellR)), p0.add(up.scale(shellR)), INK_R, INK_G, INK_B, shellA);
            }
            case LineVfxPayload.KIND_STASIS_RELEASE, LineVfxPayload.KIND_ZERO_EXECUTE, LineVfxPayload.KIND_SUMMON_RITUAL -> {
                double rOuter = Math.max(1.2, radius) * (0.55 + progress * 1.15);
                double rInner = rOuter * 0.72;
                int discA = clampAlpha(pA * 0.42F);
                int segs = 28;
                for (int i = 0; i < segs; i++) {
                    double a0 = (Math.PI * 2.0 * i) / segs;
                    double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
                    Vec3 o0 = p0.add(Math.cos(a0) * rOuter, 0.12, Math.sin(a0) * rOuter);
                    Vec3 o1 = p0.add(Math.cos(a1) * rOuter, 0.12, Math.sin(a1) * rOuter);
                    Vec3 n0 = p0.add(Math.cos(a0) * rInner, 0.12, Math.sin(a0) * rInner);
                    Vec3 n1 = p0.add(Math.cos(a1) * rInner, 0.12, Math.sin(a1) * rInner);
                    quadBoth(pose, q, n0, o0, o1, n1, PALE_R, PALE_G, PALE_B, discA);
                }
                if (kind == LineVfxPayload.KIND_SUMMON_RITUAL || kind == LineVfxPayload.KIND_ZERO_EXECUTE) {
                    double h = Math.max(2.6, p1.y - p0.y);
                    double colW = Math.max(0.32, radius * 0.24) * (1.0 - progress * 0.5);
                    int colA = clampAlpha(pA * 0.36F);
                    quadBoth(pose, q, p0.add(-colW, 0, 0), p0.add(colW, 0, 0), p0.add(colW, h, 0), p0.add(-colW, h, 0), PALE_R, PALE_G, PALE_B, colA);
                    quadBoth(pose, q, p0.add(0, 0, -colW), p0.add(0, 0, colW), p0.add(0, h, colW), p0.add(0, h, -colW), ASH_R, ASH_G, ASH_B, colA);
                }
            }
            case LineVfxPayload.KIND_AXE_SHATTER -> {
                Vec3 fwd = safeNorm(new Vec3(p1.x - p0.x, 0.0, p1.z - p0.z));
                Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x);
                double reach = Math.max(2.4, radius) * (0.75 + progress * 0.35);
                double h = 1.75 * (1.0 - progress * 0.55);
                quadBoth(pose, q, p0, p0.add(fwd.scale(reach)), p0.add(fwd.scale(reach)).add(0, h * 0.55, 0), p0.add(0, h, 0), PALE_R, PALE_G, PALE_B, clampAlpha(pA * 0.52F));
                quadBoth(pose, q, p0.add(right.scale(-0.45)), p0.add(right.scale(0.45)),
                    p0.add(fwd.scale(reach)).add(right.scale(0.85)), p0.add(fwd.scale(reach)).add(right.scale(-0.85)),
                    INK_R, INK_G, INK_B, clampAlpha(iA * 0.62F));
            }
            case LineVfxPayload.KIND_STASIS_LOCK_BOX -> {
                // Variant 1: Floating Octahedral Resonance Monolith Crystal (unmistakable interactive target!)
                double r = Math.max(0.65, radius * 0.72);
                double h = r * 1.45;
                Vec3 top = p0.add(0, h, 0);
                Vec3 bot = p0.add(0, -h * 0.85, 0);
                Vec3[] eq = new Vec3[]{
                    p0.add(r, 0, 0), p0.add(0, 0, r), p0.add(-r, 0, 0), p0.add(0, 0, -r)
                };
                int crystalA = clampAlpha(pA * 0.56F);
                int darkFaceA = clampAlpha(iA * 0.68F);
                for (int i = 0; i < 4; i++) {
                    Vec3 e0 = eq[i];
                    Vec3 e1 = eq[(i + 1) & 3];
                    int cr = (i % 2 == 0) ? PALE_R : INK_R;
                    int cg = (i % 2 == 0) ? PALE_G : INK_G;
                    int cb = (i % 2 == 0) ? PALE_B : INK_B;
                    int ca = (i % 2 == 0) ? crystalA : darkFaceA;
                    quadBoth(pose, q, top, e0, e1, top, cr, cg, cb, ca);
                    quadBoth(pose, q, bot, e1, e0, bot, ASH_R, ASH_G, ASH_B, clampAlpha(sA * 0.45F));
                }
            }
            default -> {}
        }
    }

    private static void quadBoth(PoseStack.Pose pose, VertexConsumer q,
                                 Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                                 int r, int g, int bl, int alpha) {
        q.addVertex(pose, (float) a.x, (float) a.y, (float) a.z).setColor(r, g, bl, alpha);
        q.addVertex(pose, (float) b.x, (float) b.y, (float) b.z).setColor(r, g, bl, alpha);
        q.addVertex(pose, (float) c.x, (float) c.y, (float) c.z).setColor(r, g, bl, alpha);
        q.addVertex(pose, (float) d.x, (float) d.y, (float) d.z).setColor(r, g, bl, alpha);

        q.addVertex(pose, (float) d.x, (float) d.y, (float) d.z).setColor(r, g, bl, alpha);
        q.addVertex(pose, (float) c.x, (float) c.y, (float) c.z).setColor(r, g, bl, alpha);
        q.addVertex(pose, (float) b.x, (float) b.y, (float) b.z).setColor(r, g, bl, alpha);
        q.addVertex(pose, (float) a.x, (float) a.y, (float) a.z).setColor(r, g, bl, alpha);
    }
}
