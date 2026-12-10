package com.templenihility.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.templenihility.client.ClientLineVfxState;
import com.templenihility.client.ClientLineVfxState.ActiveBurst;
import com.templenihility.network.LineVfxPayload;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/**
 * Renders pure-Nihility 3D geometric erasure lines (bleached silver-white, pale ash, and hairline dark shadow)
 * for weapon skills, backstab vectors, thrust lances, crescent arcs, stasis damage banking, and boss summons.
 */
public final class NihilityLineVfxRenderer {
    // Strictly achromatic "Nihility" palette (bleached pale paper-white, cold ash, hairline erasure ink)
    private static final int PALE_R = 238, PALE_G = 241, PALE_B = 245;
    private static final int ASH_R = 186, ASH_G = 192, ASH_B = 200;
    private static final int INK_R = 28, INK_G = 31, INK_B = 36;

    private NihilityLineVfxRenderer() {
    }

    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double currentTick = event.getLevelRenderState().gameTime + pt;
        List<ActiveBurst> bursts = ClientLineVfxState.snapshotAndPrune(currentTick);
        if (bursts.isEmpty()) {
            return;
        }
        Vec3 camPos = event.getLevelRenderState().cameraRenderState.pos;
        if (camPos == null) {
            return;
        }
        PoseStack poseStack = event.getPoseStack();
        SubmitNodeCollector collector = event.getSubmitNodeCollector();

        for (ActiveBurst b : bursts) {
            float progress = b.progress(currentTick);
            if (progress >= 1.0F) {
                continue;
            }
            double midX = (b.x0() + b.x1()) * 0.5 - camPos.x;
            double midY = (b.y0() + b.y1()) * 0.5 - camPos.y;
            double midZ = (b.z0() + b.z1()) * 0.5 - camPos.z;
            if (midX * midX + midY * midY + midZ * midZ > 84.0 * 84.0) {
                continue;
            }

            // Crisp fast-appear, clean linear-quartic fade out ("erasure into silence")
            float alphaFactor = (1.0F - progress) * (1.0F - progress * 0.45F);
            int primaryA = Math.max(12, Math.min(245, Math.round(240.0F * alphaFactor)));
            int secondaryA = Math.max(8, Math.min(200, Math.round(175.0F * alphaFactor)));
            int inkA = Math.max(8, Math.min(180, Math.round(150.0F * alphaFactor)));

            Vec3 p0 = new Vec3(b.x0() - camPos.x, b.y0() - camPos.y, b.z0() - camPos.z);
            Vec3 p1 = new Vec3(b.x1() - camPos.x, b.y1() - camPos.y, b.z1() - camPos.z);

            collector.order(4).submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, consumer) -> {
                switch (b.kind()) {
                    case LineVfxPayload.KIND_DAGGER_BACKSTAB ->
                        renderDaggerBackstab(pose, consumer, p0, p1, b.radius(), progress, primaryA, secondaryA, inkA);
                    case LineVfxPayload.KIND_DAGGER_DASH ->
                        renderDaggerDash(pose, consumer, p0, p1, b.radius(), progress, primaryA, secondaryA, inkA);
                    case LineVfxPayload.KIND_SWORD_THRUST ->
                        renderSwordThrust(pose, consumer, p0, p1, b.radius(), progress, primaryA, secondaryA, inkA);
                    case LineVfxPayload.KIND_SWORD_CRESCENT ->
                        renderSwordCrescent(pose, consumer, p0, p1, b.radius(), b.variant(), progress, primaryA, secondaryA, inkA);
                    case LineVfxPayload.KIND_GREATSWORD_CLEAVE ->
                        renderGreatswordCleave(pose, consumer, p0, p1, b.radius(), b.variant(), progress, primaryA, secondaryA, inkA);
                    case LineVfxPayload.KIND_RIFT_SLASH ->
                        renderRiftSlash(pose, consumer, p0, p1, b.radius(), b.variant(), progress, primaryA, secondaryA, inkA);
                    case LineVfxPayload.KIND_STASIS_CUT ->
                        renderStasisCut(pose, consumer, p0, b.radius(), progress, primaryA, secondaryA, inkA);
                    case LineVfxPayload.KIND_STASIS_RELEASE ->
                        renderStasisRelease(pose, consumer, p0, b.radius(), progress, primaryA, secondaryA, inkA);
                    case LineVfxPayload.KIND_SUMMON_RITUAL ->
                        renderSummonRitual(pose, consumer, p0, b.radius(), b.variant(), progress, primaryA, secondaryA, inkA);
                    default ->
                        renderStasisCut(pose, consumer, p0, b.radius(), progress, primaryA, secondaryA, inkA);
                }
            });
        }
    }

    /** Dagger Auto-Lock Backstab: dashed shadow-warp line + sharp X laceration + vanishing zero-ring at target back. */
    private static void renderDaggerBackstab(PoseStack.Pose pose, VertexConsumer c,
                                             Vec3 start, Vec3 targetBack, float radius, float t,
                                             int a1, int a2, int aInk) {
        Vec3 delta = targetBack.subtract(start);
        double len = delta.length();
        Vec3 dir = len > 1e-4 ? delta.scale(1.0 / len) : new Vec3(0, 0, 1);
        Vec3 right = perpRight(dir);
        Vec3 up = right.cross(dir).normalize();

        // 1) Broken vanishing dash trace from origin to behind target
        int dashes = Math.max(4, Math.min(12, (int) Math.ceil(len * 1.6)));
        for (int i = 0; i < dashes; i++) {
            double f0 = (i + t * 0.25) / dashes;
            double f1 = Math.min(1.0, f0 + 0.45 / dashes);
            if (f0 >= 1.0) continue;
            Vec3 s0 = start.add(delta.scale(f0));
            Vec3 s1 = start.add(delta.scale(f1));
            emitLine(pose, c, s0, s1, ASH_R, ASH_G, ASH_B, a2, 1.4F);
            // Offset hairline dark shadow ribbon
            Vec3 off = up.scale(0.08);
            emitLine(pose, c, s0.add(off), s1.add(off), INK_R, INK_G, INK_B, aInk, 1.0F);
        }

        // 2) Sharp expanding X cross-cut right across the backstabbed target
        double cutLen = radius * (0.85 + 0.55 * easeOutExpo(t));
        Vec3 d1 = right.scale(cutLen).add(up.scale(cutLen * 0.72));
        Vec3 d2 = right.scale(cutLen).subtract(up.scale(cutLen * 0.72));
        emitLine(pose, c, targetBack.subtract(d1), targetBack.add(d1), PALE_R, PALE_G, PALE_B, a1, 2.8F);
        emitLine(pose, c, targetBack.subtract(d2), targetBack.add(d2), PALE_R, PALE_G, PALE_B, a1, 2.4F);
        // Hairline dark counter-edge right beside the pale cut for unmistakable Nihility contrast
        Vec3 micro = dir.scale(0.05);
        emitLine(pose, c, targetBack.subtract(d1).add(micro), targetBack.add(d1).add(micro), INK_R, INK_G, INK_B, aInk, 1.4F);

        // 3) Crisp hollow zero-ring (∅) + erasure square frame around the wound
        double ringR = radius * (0.55 + 0.35 * t);
        emitOrientedRing(pose, c, targetBack, right, up, ringR, 20, PALE_R, PALE_G, PALE_B, a2, 1.5F);
        emitDiamondFrame(pose, c, targetBack, right, up, ringR * 1.18, ASH_R, ASH_G, ASH_B, a2, 1.1F);
    }

    /** Free 3D Dagger Blink Dash: thin vector trajectory + 2 vanishing gate frames. */
    private static void renderDaggerDash(PoseStack.Pose pose, VertexConsumer c,
                                         Vec3 start, Vec3 end, float radius, float t,
                                         int a1, int a2, int aInk) {
        Vec3 delta = end.subtract(start);
        double len = delta.length();
        Vec3 dir = len > 1e-4 ? delta.scale(1.0 / len) : new Vec3(0, 0, 1);
        Vec3 right = perpRight(dir);
        Vec3 up = right.cross(dir).normalize();

        emitLine(pose, c, start, end, PALE_R, PALE_G, PALE_B, a1, 1.9F);
        emitLine(pose, c, start.add(up.scale(0.14)), end.add(up.scale(0.14)), ASH_R, ASH_G, ASH_B, a2, 1.1F);
        emitLine(pose, c, start.subtract(up.scale(0.14)), end.subtract(up.scale(0.14)), INK_R, INK_G, INK_B, aInk, 1.1F);

        double gateR = radius * (0.65 - 0.25 * t);
        emitDiamondFrame(pose, c, start.add(delta.scale(0.15)), right, up, gateR, ASH_R, ASH_G, ASH_B, a2, 1.3F);
        emitDiamondFrame(pose, c, start.add(delta.scale(0.85)), right, up, gateR * 0.78, PALE_R, PALE_G, PALE_B, a1, 1.6F);
    }

    /** Blade of Zero 3D Piercing Thrust: multi-strand lance beam + 3 shrinking spatial cut-plane diamonds. */
    private static void renderSwordThrust(PoseStack.Pose pose, VertexConsumer c,
                                          Vec3 start, Vec3 end, float radius, float t,
                                          int a1, int a2, int aInk) {
        Vec3 delta = end.subtract(start);
        double len = delta.length();
        Vec3 dir = len > 1e-4 ? delta.scale(1.0 / len) : new Vec3(0, 0, 1);
        Vec3 right = perpRight(dir);
        Vec3 up = right.cross(dir).normalize();

        // Central bleached piercing needle + 4 converging shear rails
        emitLine(pose, c, start, end.add(dir.scale(0.6)), PALE_R, PALE_G, PALE_B, a1, 3.0F);
        double baseSpread = radius * (0.48 + 0.16 * t);
        for (int i = 0; i < 4; i++) {
            double ang = (Math.PI * 0.5 * i) + t * 0.85;
            Vec3 radial = right.scale(Math.cos(ang)).add(up.scale(Math.sin(ang)));
            Vec3 r0 = start.add(radial.scale(baseSpread));
            Vec3 r1 = end.add(radial.scale(baseSpread * 0.16));
            emitLine(pose, c, r0, r1, i % 2 == 0 ? PALE_R : ASH_R, i % 2 == 0 ? PALE_G : ASH_G, i % 2 == 0 ? PALE_B : ASH_B, a2, 1.5F);
        }
        // Dark ink counter-needle slightly offset for crisp readability in daylight
        emitLine(pose, c, start.subtract(up.scale(0.06)), end.subtract(up.scale(0.06)), INK_R, INK_G, INK_B, aInk, 1.3F);

        // 3 progressive spatial cut-plane diamond rings along the thrust corridor
        double[] fracs = { 0.22, 0.56, 0.88 };
        for (int i = 0; i < fracs.length; i++) {
            Vec3 center = start.add(delta.scale(fracs[i]));
            double frameR = radius * (0.95 - i * 0.20) * (0.75 + 0.35 * easeOutExpo(t));
            emitDiamondFrame(pose, c, center, right, up, frameR, PALE_R, PALE_G, PALE_B, a1, 1.9F - i * 0.25F);
            emitOrientedRing(pose, c, center, right, up, frameR * 0.62, 16, ASH_R, ASH_G, ASH_B, a2, 1.1F);
        }
    }

    /** Blade of Zero Charged Crescent Wave: razor-sharp double-chord 3D geometric slash arc. */
    private static void renderSwordCrescent(PoseStack.Pose pose, VertexConsumer c,
                                            Vec3 center, Vec3 dirPoint, float radius, byte variant, float t,
                                            int a1, int a2, int aInk) {
        Vec3 dir = dirPoint.subtract(center);
        Vec3 fwd = dir.lengthSqr() > 1e-5 ? dir.normalize() : new Vec3(0, 0, 1);
        Vec3 right = perpRight(fwd);
        Vec3 up = right.cross(fwd).normalize();

        double tilt = (variant % 2 == 0) ? 0.30 : -0.28;
        int segs = 16;
        Vec3 prevOuter = null;
        Vec3 prevInner = null;
        double outerR = radius * (1.0 + 0.14 * t);
        double innerR = outerR * 0.72;
        for (int i = 0; i <= segs; i++) {
            double u = (i / (double) segs) * 2.0 - 1.0;
            double ang = u * 1.18;
            double cosA = Math.cos(ang);
            double sinA = Math.sin(ang);
            Vec3 outer = center.add(fwd.scale(cosA * outerR * 0.62))
                .add(right.scale(sinA * outerR))
                .add(up.scale(sinA * outerR * tilt));
            Vec3 inner = center.add(fwd.scale((cosA * innerR * 0.62) - 0.28))
                .add(right.scale(sinA * innerR * 0.92))
                .add(up.scale(sinA * innerR * tilt * 0.92));
            if (prevOuter != null) {
                emitLine(pose, c, prevOuter, outer, PALE_R, PALE_G, PALE_B, a1, 2.6F);
                emitLine(pose, c, prevInner, inner, ASH_R, ASH_G, ASH_B, a2, 1.4F);
                if (i % 4 == 0) {
                    emitLine(pose, c, inner, outer, INK_R, INK_G, INK_B, aInk, 1.1F);
                }
            }
            prevOuter = outer;
            prevInner = inner;
        }
    }

    /** Greatsword Boundary Break: fan-shaped ground/air spatial fracture lattice + vertical erasure shear walls. */
    private static void renderGreatswordCleave(PoseStack.Pose pose, VertexConsumer c,
                                               Vec3 origin, Vec3 dirPoint, float radius, byte wave, float t,
                                               int a1, int a2, int aInk) {
        Vec3 dir = dirPoint.subtract(origin);
        Vec3 fwd = new Vec3(dir.x, 0.0, dir.z);
        fwd = fwd.lengthSqr() > 1e-5 ? fwd.normalize() : new Vec3(0, 0, 1);
        Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x);

        double dist = 2.3 + wave * 2.55;
        double halfW = radius;
        int ribs = 7 + wave * 2;
        Vec3 prevBase = null;
        Vec3 prevTop = null;
        double shearH = (1.35 + wave * 0.48) * (1.0 - t * 0.35);
        for (int i = 0; i <= ribs; i++) {
            double u = (i / (double) ribs) * 2.0 - 1.0;
            double fwdOff = dist - (u * u) * (1.05 + wave * 0.25);
            Vec3 base = origin.add(fwd.scale(fwdOff)).add(right.scale(u * halfW)).add(0.0, 0.12, 0.0);
            double colH = shearH * (1.0 - Math.abs(u) * 0.45);
            Vec3 top = base.add(0.0, colH, 0.0);
            emitLine(pose, c, base, top, PALE_R, PALE_G, PALE_B, a1, 2.1F);
            emitLine(pose, c, base.add(fwd.scale(0.08)), top.add(fwd.scale(0.08)), INK_R, INK_G, INK_B, aInk, 1.2F);
            if (prevBase != null) {
                emitLine(pose, c, prevBase, base, ASH_R, ASH_G, ASH_B, a2, 1.8F);
                emitLine(pose, c, prevTop, top, PALE_R, PALE_G, PALE_B, a1, 2.2F);
            }
            prevBase = base;
            prevTop = top;
        }
    }

    /** Rift Blade / Axe clean twin-rail horizontal/diagonal geometric cut arc. */
    private static void renderRiftSlash(PoseStack.Pose pose, VertexConsumer c,
                                        Vec3 origin, Vec3 dirPoint, float radius, byte variant, float t,
                                        int a1, int a2, int aInk) {
        Vec3 dir = dirPoint.subtract(origin);
        Vec3 fwd = dir.lengthSqr() > 1e-5 ? dir.normalize() : new Vec3(0, 0, 1);
        Vec3 right = perpRight(fwd);
        Vec3 up = right.cross(fwd).normalize();
        double tilt = variant == 0 ? 0.22 : -0.35;
        int segs = 12;
        Vec3 prevA = null, prevB = null;
        for (int i = 0; i <= segs; i++) {
            double u = (i / (double) segs) * 2.0 - 1.0;
            double ang = u * 1.15;
            Vec3 ptA = origin.add(fwd.scale(Math.cos(ang) * radius))
                .add(right.scale(Math.sin(ang) * radius))
                .add(up.scale(Math.sin(ang) * radius * tilt));
            Vec3 ptB = origin.add(fwd.scale(Math.cos(ang) * radius * 0.80))
                .add(right.scale(Math.sin(ang) * radius * 0.80))
                .add(up.scale(Math.sin(ang) * radius * tilt * 0.80 + 0.08));
            if (prevA != null) {
                emitLine(pose, c, prevA, ptA, PALE_R, PALE_G, PALE_B, a1, 2.3F);
                emitLine(pose, c, prevB, ptB, ASH_R, ASH_G, ASH_B, a2, 1.3F);
                if (i == segs / 2) {
                    emitLine(pose, c, ptB, ptA, INK_R, INK_G, INK_B, aInk, 1.2F);
                }
            }
            prevA = ptA;
            prevB = ptB;
        }
    }

    /** Crisp vanishing cross-cut & hollow erasure square for hits & banked stasis damage. */
    private static void renderStasisCut(PoseStack.Pose pose, VertexConsumer c,
                                        Vec3 center, float radius, float t,
                                        int a1, int a2, int aInk) {
        double r = radius * (0.65 + 0.55 * easeOutExpo(t));
        Vec3 xAxis = new Vec3(1, 0, 0);
        Vec3 yAxis = new Vec3(0, 1, 0);
        Vec3 zAxis = new Vec3(0, 0, 1);
        emitLine(pose, c, center.add(-r, -r * 0.65, 0), center.add(r, r * 0.65, 0), PALE_R, PALE_G, PALE_B, a1, 2.2F);
        emitLine(pose, c, center.add(0, -r * 0.65, -r), center.add(0, r * 0.65, r), PALE_R, PALE_G, PALE_B, a1, 2.0F);
        emitLine(pose, c, center.add(-r * 0.85, 0, 0), center.add(r * 0.85, 0, 0), INK_R, INK_G, INK_B, aInk, 1.2F);
        emitDiamondFrame(pose, c, center, xAxis, zAxis, r * 0.78, ASH_R, ASH_G, ASH_B, a2, 1.4F);
        emitDiamondFrame(pose, c, center, xAxis, yAxis, r * 0.58, ASH_R, ASH_G, ASH_B, a2, 1.1F);
    }

    /** Explosive delayed-damage shatter when a Time Stasis entity thaws and receives banked hits at once! */
    private static void renderStasisRelease(PoseStack.Pose pose, VertexConsumer c,
                                            Vec3 center, float radius, float t,
                                            int a1, int a2, int aInk) {
        double r = radius * (0.45 + 1.15 * easeOutExpo(t));
        emitOrientedRing(pose, c, center, new Vec3(1, 0, 0), new Vec3(0, 0, 1), r, 24, PALE_R, PALE_G, PALE_B, a1, 2.6F);
        emitOrientedRing(pose, c, center, new Vec3(0.707, 0.707, 0), new Vec3(0, 0, 1), r * 0.82, 20, ASH_R, ASH_G, ASH_B, a2, 1.8F);
        for (int i = 0; i < 8; i++) {
            double ang = (Math.PI * 2.0 * i) / 8.0;
            Vec3 dir = new Vec3(Math.cos(ang), (i % 2 == 0 ? 0.35 : -0.35), Math.sin(ang)).normalize();
            emitLine(pose, c, center.add(dir.scale(r * 0.35)), center.add(dir.scale(r * 1.25)),
                i % 2 == 0 ? PALE_R : INK_R, i % 2 == 0 ? PALE_G : INK_G, i % 2 == 0 ? PALE_B : INK_B,
                i % 2 == 0 ? a1 : aInk, 2.0F);
        }
    }

    /** Boss Summon Ritual: rising bleached vertical erasure needles + expanding hollow octagon rings. */
    private static void renderSummonRitual(PoseStack.Pose pose, VertexConsumer c,
                                           Vec3 base, float radius, byte saintFlag, float t,
                                           int a1, int a2, int aInk) {
        double r = radius * (0.35 + 0.80 * easeOutExpo(t));
        double pillarH = (saintFlag != 0 ? 9.5 : 6.5) * (0.5 + 0.5 * easeOutExpo(t));
        int sides = 8;
        for (int i = 0; i < sides; i++) {
            double a0 = (Math.PI * 2.0 * i) / sides + t * 0.6;
            double a1Ang = (Math.PI * 2.0 * (i + 1)) / sides + t * 0.6;
            Vec3 v0 = base.add(Math.cos(a0) * r, 0.15, Math.sin(a0) * r);
            Vec3 v1 = base.add(Math.cos(a1Ang) * r, 0.15, Math.sin(a1Ang) * r);
            emitLine(pose, c, v0, v1, PALE_R, PALE_G, PALE_B, a1, 2.4F);
            emitLine(pose, c, v0, v0.add(0.0, pillarH, 0.0), ASH_R, ASH_G, ASH_B, a2, 1.6F);
            if (i % 2 == 0) {
                emitLine(pose, c, v0.add(0.0, pillarH * 0.5, 0.0), base.add(0.0, pillarH * 0.85, 0.0),
                    INK_R, INK_G, INK_B, aInk, 1.3F);
            }
        }
        emitOrientedRing(pose, c, base.add(0.0, pillarH * 0.35, 0.0), new Vec3(1, 0, 0), new Vec3(0, 0, 1),
            r * 0.72, 24, PALE_R, PALE_G, PALE_B, a2, 1.8F);
    }

    private static Vec3 perpRight(Vec3 dir) {
        Vec3 upRef = Math.abs(dir.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 r = dir.cross(upRef);
        return r.lengthSqr() > 1e-6 ? r.normalize() : new Vec3(1, 0, 0);
    }

    private static void emitDiamondFrame(PoseStack.Pose pose, VertexConsumer c, Vec3 center,
                                         Vec3 axisA, Vec3 axisB, double r,
                                         int cr, int cg, int cb, int a, float lw) {
        Vec3 top = center.add(axisB.scale(r));
        Vec3 bot = center.subtract(axisB.scale(r));
        Vec3 lft = center.subtract(axisA.scale(r));
        Vec3 rgt = center.add(axisA.scale(r));
        emitLine(pose, c, top, rgt, cr, cg, cb, a, lw);
        emitLine(pose, c, rgt, bot, cr, cg, cb, a, lw);
        emitLine(pose, c, bot, lft, cr, cg, cb, a, lw);
        emitLine(pose, c, lft, top, cr, cg, cb, a, lw);
    }

    private static void emitOrientedRing(PoseStack.Pose pose, VertexConsumer c, Vec3 center,
                                         Vec3 axisA, Vec3 axisB, double r, int segs,
                                         int cr, int cg, int cb, int a, float lw) {
        for (int i = 0; i < segs; i++) {
            double ang0 = (Math.PI * 2.0 * i) / segs;
            double ang1 = (Math.PI * 2.0 * (i + 1)) / segs;
            Vec3 q0 = center.add(axisA.scale(Math.cos(ang0) * r)).add(axisB.scale(Math.sin(ang0) * r));
            Vec3 q1 = center.add(axisA.scale(Math.cos(ang1) * r)).add(axisB.scale(Math.sin(ang1) * r));
            emitLine(pose, c, q0, q1, cr, cg, cb, a, lw);
        }
    }

    private static void emitLine(PoseStack.Pose pose, VertexConsumer consumer,
                                 Vec3 p0, Vec3 p1, int r, int g, int b, int a, float lineWidth) {
        float x0 = (float) p0.x, y0 = (float) p0.y, z0 = (float) p0.z;
        float x1 = (float) p1.x, y1 = (float) p1.y, z1 = (float) p1.z;
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float nx = len > 1e-5F ? dx / len : 0.0F;
        float ny = len > 1e-5F ? dy / len : 1.0F;
        float nz = len > 1e-5F ? dz / len : 0.0F;
        consumer.addVertex(pose, x0, y0, z0).setColor(r, g, b, a).setNormal(pose, nx, ny, nz).setLineWidth(lineWidth);
        consumer.addVertex(pose, x1, y1, z1).setColor(r, g, b, a).setNormal(pose, nx, ny, nz).setLineWidth(lineWidth);
    }

    private static float easeOutExpo(float x) {
        float clamped = Math.max(0.0F, Math.min(1.0F, x));
        return clamped >= 1.0F ? 1.0F : 1.0F - (float) Math.pow(2.0, -8.0 * clamped);
    }
}
