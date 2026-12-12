package com.templenihility.client;

import com.templenihility.client.PlayerSkeletalPosePolicy.BonePose;
import com.templenihility.client.PlayerSkeletalPosePolicy.SkillKind;
import com.templenihility.client.PlayerSkeletalPosePolicy.WeaponClass;
import com.templenihility.item.AshenAxe;
import com.templenihility.item.AshenSword;
import com.templenihility.item.NihilityAxe;
import com.templenihility.item.NihilityDagger;
import com.templenihility.item.NihilityGreatsword;
import com.templenihility.item.NihilitySword;
import com.templenihility.item.RiftAxe;
import com.templenihility.item.RiftBlade;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Full-body third-person player skeletal animator (6-bone torso/arm/leg martial choreography
 * with per-entity exponential pose damping) + subtle bounded first-person camera combat feel
 * (micro roll kick, pitch recoil, and dash FOV pulse).
 */
public final class NihilityPlayerAnimator {
    private static final Map<Integer, SmoothedBonePose> POSE_CACHE = new HashMap<>();

    // Strictly bounded tactile camera impulse state (decays to 0 within ~0.25s)
    private static float camRollDeg = 0.0F;
    private static float camPitchDeg = 0.0F;
    private static float camFovBoost = 0.0F;
    private static long lastCamNanos = 0L;

    private NihilityPlayerAnimator() {
    }

    public static void triggerCameraKick(float rollDeg, float pitchDeg, float fovBoost) {
        camRollDeg = Mth.clamp(camRollDeg + rollDeg, -3.2F, 3.2F);
        camPitchDeg = Mth.clamp(camPitchDeg + pitchDeg, -2.4F, 2.4F);
        camFovBoost = Mth.clamp(camFovBoost + fovBoost, -0.04F, 0.065F);
    }

    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        long now = System.nanoTime();
        float dt = lastCamNanos == 0L ? 0.016F : Math.min(0.05F, Math.max(0.0F, (now - lastCamNanos) * 1.0E-9F));
        lastCamNanos = now;

        if (Math.abs(camRollDeg) > 0.01F || Math.abs(camPitchDeg) > 0.01F) {
            event.setRoll(event.getRoll() + camRollDeg);
            event.setPitch(Mth.clamp(event.getPitch() + camPitchDeg, -90.0F, 90.0F));
            camRollDeg = AnimationCurvePolicy.damp(camRollDeg, 0.0F, 14.0F, dt);
            camPitchDeg = AnimationCurvePolicy.damp(camPitchDeg, 0.0F, 15.0F, dt);
        } else {
            camRollDeg = 0.0F;
            camPitchDeg = 0.0F;
        }
        if (Math.abs(camFovBoost) > 0.0005F) {
            camFovBoost = AnimationCurvePolicy.damp(camFovBoost, 0.0F, 11.0F, dt);
        } else {
            camFovBoost = 0.0F;
        }
    }

    public static void onComputeFovModifier(ComputeFovModifierEvent event) {
        if (Math.abs(camFovBoost) > 0.0005F) {
            event.setNewFovModifier(event.getNewFovModifier() * (1.0F + camFovBoost));
        }
    }

    public static void applyFullBodyPose(PlayerModel model, AvatarRenderState state) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || state.isSpectator || state.swimAmount > 0.1F || state.isPassenger || !Float.isFinite(state.ageInTicks)) {
            return;
        }
        if (!(mc.level.getEntity(state.id) instanceof Player player)) {
            return;
        }
        ItemStack mainStack = player.getMainHandItem();
        WeaponClass weapon = classifyItem(mainStack.getItem());
        if (weapon == WeaponClass.NONE) {
            POSE_CACHE.remove(state.id);
            return;
        }

        boolean isLocal = mc.player != null && player.getId() == mc.player.getId();
        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        SkillKind skill = isLocal ? NihilityWeaponAnimation.currentSkillKind() : SkillKind.NONE;
        float skillAge = isLocal ? NihilityWeaponAnimation.currentSkillAge(partialTick) : -1.0F;
        boolean chargingSword = weapon == WeaponClass.SWORD
            && mainStack.getItem() instanceof NihilitySword
            && player.isUsingItem()
            && player.getUsedItemHand() == InteractionHand.MAIN_HAND;
        float chargeTicks = chargingSword ? player.getTicksUsingItem(partialTick) : 0.0F;
        int combo = isLocal ? NihilityWeaponAnimation.currentMeleeCombo() : 0;

        BonePose target = PlayerSkeletalPosePolicy.solvePose(
            weapon, skill, skillAge,
            chargingSword, chargeTicks,
            state.attackTime, combo,
            player.isSprinting(), state.walkAnimationSpeed, state.ageInTicks
        );

        // Exponential per-player bone smoothing eliminates ALL popping across stance & combo transitions!
        BonePose smooth = smoothPose(state.id, target, state.ageInTicks,
            skill != SkillKind.NONE || state.attackTime > 0.001F);

        if (smooth.blend() <= 0.01F) {
            return;
        }
        float b = smooth.blend();
        float mirror = (state.mainArm == HumanoidArm.LEFT) ? -1.0F : 1.0F;

        // Torso rotation (subtle lean + dramatic martial twist)
        model.body.xRot = Mth.lerp(b, model.body.xRot, model.body.xRot + smooth.bodyX());
        model.body.yRot = Mth.lerp(b, model.body.yRot, smooth.bodyY() * mirror);
        model.body.zRot = Mth.lerp(b, model.body.zRot, smooth.bodyZ() * mirror);

        // Physically anchor shoulder pivots to twisted torso so arms never detach in 3rd-person
        float sinBody = Mth.sin(model.body.yRot);
        float cosBody = Mth.cos(model.body.yRot);
        model.rightArm.z = sinBody * 5.0F;
        model.rightArm.x = -cosBody * 5.0F;
        model.leftArm.z = -sinBody * 5.0F;
        model.leftArm.x = cosBody * 5.0F;

        // Subtle counter-stability on head so eyes remain locked onto target while torso twists!
        model.head.yRot -= smooth.bodyY() * mirror * 0.25F * b;

        // Dominant & offhand arm full martial kinematics (mirrored cleanly for left-handed players)
        if (mirror > 0.0F) {
            model.rightArm.xRot = Mth.lerp(b, model.rightArm.xRot, smooth.rightArmX());
            model.rightArm.yRot = Mth.lerp(b, model.rightArm.yRot, smooth.rightArmY());
            model.rightArm.zRot = Mth.lerp(b, model.rightArm.zRot, smooth.rightArmZ());

            model.leftArm.xRot = Mth.lerp(b, model.leftArm.xRot, smooth.leftArmX());
            model.leftArm.yRot = Mth.lerp(b, model.leftArm.yRot, smooth.leftArmY());
            model.leftArm.zRot = Mth.lerp(b, model.leftArm.zRot, smooth.leftArmZ());
        } else {
            model.leftArm.xRot = Mth.lerp(b, model.leftArm.xRot, smooth.rightArmX());
            model.leftArm.yRot = Mth.lerp(b, model.leftArm.yRot, -smooth.rightArmY());
            model.leftArm.zRot = Mth.lerp(b, model.leftArm.zRot, -smooth.rightArmZ());

            model.rightArm.xRot = Mth.lerp(b, model.rightArm.xRot, smooth.leftArmX());
            model.rightArm.yRot = Mth.lerp(b, model.rightArm.yRot, -smooth.leftArmY());
            model.rightArm.zRot = Mth.lerp(b, model.rightArm.zRot, -smooth.leftArmZ());
        }

        // Dynamic leg lunge split & grounded knee brace during heavy skills/thrusts!
        if (Math.abs(smooth.legStrideSplit()) > 0.01F) {
            float split = smooth.legStrideSplit() * mirror * b;
            model.rightLeg.xRot += split * 0.65F;
            model.leftLeg.xRot -= split * 0.65F;
        }
        if (smooth.crouchDip() > 0.01F && !state.isCrouching) {
            float dip = smooth.crouchDip() * b;
            model.body.y += dip * 1.4F;
            model.head.y += dip * 1.4F;
            model.rightArm.y += dip * 1.4F;
            model.leftArm.y += dip * 1.4F;
            model.rightLeg.z += dip * 1.2F;
            model.leftLeg.z -= dip * 0.8F;
        }
    }

    public static void reset() {
        POSE_CACHE.clear();
        camRollDeg = 0.0F;
        camPitchDeg = 0.0F;
        camFovBoost = 0.0F;
        lastCamNanos = 0L;
    }

    private static WeaponClass classifyItem(Item item) {
        if (item instanceof NihilityGreatsword) return WeaponClass.GREATSWORD;
        if (item instanceof NihilitySword || item instanceof RiftBlade || item instanceof AshenSword) return WeaponClass.SWORD;
        if (item instanceof NihilityDagger) return WeaponClass.DAGGER;
        if (item instanceof NihilityAxe || item instanceof RiftAxe || item instanceof AshenAxe) return WeaponClass.AXE;
        if (NihilityWeaponAnimation.shouldRegisterClientExtension(item)) return WeaponClass.ARTIFACT;
        return WeaponClass.NONE;
    }

    private static BonePose smoothPose(int id, BonePose target, float age, boolean fastCombat) {
        if (POSE_CACHE.size() > 128) {
            POSE_CACHE.clear();
        }
        SmoothedBonePose s = POSE_CACHE.get(id);
        if (s == null || age < s.lastAge || age - s.lastAge > 20.0F) {
            s = new SmoothedBonePose(target, age);
            POSE_CACHE.put(id, s);
            return target;
        }
        float dt = Math.max(0.0F, (age - s.lastAge) * 0.05F);
        if (dt <= 1.0E-5F) {
            return s.current;
        }
        float lambda = fastCombat ? 28.0F : 14.0F;
        BonePose c = s.current;
        BonePose next = new BonePose(
            AnimationCurvePolicy.damp(c.blend(), target.blend(), lambda, dt),
            AnimationCurvePolicy.damp(c.bodyX(), target.bodyX(), lambda, dt),
            AnimationCurvePolicy.damp(c.bodyY(), target.bodyY(), lambda, dt),
            AnimationCurvePolicy.damp(c.bodyZ(), target.bodyZ(), lambda, dt),
            AnimationCurvePolicy.damp(c.rightArmX(), target.rightArmX(), lambda, dt),
            AnimationCurvePolicy.damp(c.rightArmY(), target.rightArmY(), lambda, dt),
            AnimationCurvePolicy.damp(c.rightArmZ(), target.rightArmZ(), lambda, dt),
            AnimationCurvePolicy.damp(c.leftArmX(), target.leftArmX(), lambda, dt),
            AnimationCurvePolicy.damp(c.leftArmY(), target.leftArmY(), lambda, dt),
            AnimationCurvePolicy.damp(c.leftArmZ(), target.leftArmZ(), lambda, dt),
            AnimationCurvePolicy.damp(c.legStrideSplit(), target.legStrideSplit(), lambda, dt),
            AnimationCurvePolicy.damp(c.crouchDip(), target.crouchDip(), lambda, dt)
        );
        s.current = next;
        s.lastAge = age;
        return next;
    }

    private static final class SmoothedBonePose {
        BonePose current;
        float lastAge;

        SmoothedBonePose(BonePose init, float age) {
            this.current = init;
            this.lastAge = age;
        }
    }
}
