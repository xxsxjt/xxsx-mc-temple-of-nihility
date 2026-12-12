package com.templenihility.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.templenihility.action.PlayerWeaponActions;
import com.templenihility.item.AshenAxe;
import com.templenihility.item.AshenSword;
import com.templenihility.item.NihilityAxe;
import com.templenihility.item.NihilityDagger;
import com.templenihility.item.NihilityGreatsword;
import com.templenihility.item.NihilitySword;
import com.templenihility.item.RiftAxe;
import com.templenihility.item.RiftBlade;
import com.templenihility.item.BossSummonItem;
import com.templenihility.item.CollapseSigilItem;
import com.templenihility.item.LawVesselItem;
import com.templenihility.item.NihilityEffectItem;
import com.templenihility.item.NihilityZeroingSealItem;
import com.templenihility.item.StasisLensItem;
import com.templenihility.item.ZeroPendulumItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import com.templenihility.effect.VoidPhaseEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class NihilityWeaponAnimation {
    private enum ClientSkill {
        NONE,
        ZERO_THRUST,
        ZERO_SLASH_RELEASE,
        BOUNDARY_BREAK,
        MISSING_STEP,
        AXE_SHATTER,
        RIFT_CUT,
        ARTIFACT_CAST
    }

    private static ClientSkill activeSkill = ClientSkill.NONE;
    private static InteractionHand activeHand = InteractionHand.MAIN_HAND;
    private static long skillStartTick = -1L;
    private static int skillDurationTicks = 0;

    private static float prevSwingProgress = 0.0F;
    private static int meleeComboIndex = 0;
    private static float lastFrameClock = -1.0F;
    private static float lastCamYaw = 0.0F;
    private static float lastCamPitch = 0.0F;
    private static float swayYawPos = 0.0F;
    private static float swayYawVel = 0.0F;
    private static float swayPitchPos = 0.0F;
    private static float swayPitchVel = 0.0F;
    private static float airLagPos = 0.0F;
    private static float airLagVel = 0.0F;
    private static float walkBobAmp = 0.0F;

    public static final IClientItemExtensions WEAPON_EXTENSIONS = new IClientItemExtensions() {
        @Override
        public boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm,
                                               ItemStack itemInHand, float partialTick,
                                               float equipProcess, float swingProcess) {
            return applyFirstPersonTransform(poseStack, player, arm, itemInHand, partialTick, equipProcess, swingProcess);
        }

        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
            Minecraft mc = Minecraft.getInstance();
            if (entity != mc.player || mc.level == null) {
                return null;
            }
            if (stack.getItem() instanceof NihilitySword && entity.isUsingItem() && entity.getUsedItemHand() == hand) {
                return HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }
            float skillAge = getActiveSkillAge(mc, hand, 0.0F);
            if (skillAge >= 0.0F) {
                if (activeSkill == ClientSkill.BOUNDARY_BREAK && skillAge < 16.0F) {
                    return HumanoidModel.ArmPose.CROSSBOW_CHARGE;
                }
                if (activeSkill == ClientSkill.MISSING_STEP && skillAge < 3.5F) {
                    return HumanoidModel.ArmPose.ITEM;
                }
                if (activeSkill == ClientSkill.AXE_SHATTER && skillAge < 4.0F) {
                    return HumanoidModel.ArmPose.CROSSBOW_CHARGE;
                }
                if (activeSkill == ClientSkill.ARTIFACT_CAST) {
                    return HumanoidModel.ArmPose.BRUSH;
                }
            }
            return null;
        }
    };

    /** Trigger client-side skill choreography on right-click for Greatsword & Dagger (persists after button release!). */
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide()) return;
        Minecraft mc = Minecraft.getInstance();
        if (event.getEntity() != mc.player || mc.level == null) return;
        ItemStack stack = event.getItemStack();
        if (mc.player.getCooldowns().isOnCooldown(stack)) return;
        Item item = stack.getItem();
        if (item instanceof NihilityGreatsword) {
            startSkill(ClientSkill.BOUNDARY_BREAK, event.getHand(), PlayerWeaponActions.BOUNDARY_BREAK_DURATION, mc.level.getGameTime());
        } else if (item instanceof NihilityDagger) {
            startSkill(ClientSkill.MISSING_STEP, event.getHand(), PlayerWeaponActions.MISSING_STEP_DURATION, mc.level.getGameTime());
        }
    }

    /** Trigger explosive iaijutsu cross-slash when releasing a charged Blade of Zero! */
    public static void onUseItemStop(LivingEntityUseItemEvent.Stop event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getEntity() != mc.player || mc.level == null) return;
        ItemStack stack = event.getItem();
        if (!(stack.getItem() instanceof NihilitySword)) return;
        int chargeTicks = stack.getUseDuration(mc.player) - event.getDuration();
        if (chargeTicks >= 8) {
            startSkill(ClientSkill.ZERO_SLASH_RELEASE, mc.player.getUsedItemHand(), 12, mc.level.getGameTime());
        } else {
            startSkill(ClientSkill.ZERO_THRUST, mc.player.getUsedItemHand(), 8, mc.level.getGameTime());
        }
    }

    public static void handleClientSkillCallback(net.minecraft.world.entity.player.Player player, InteractionHand hand, String skillName) {
        Minecraft mc = Minecraft.getInstance();
        if (player != mc.player || mc.level == null) return;
        long now = mc.level.getGameTime();
        switch (skillName) {
            case "BOUNDARY_BREAK" -> startSkill(ClientSkill.BOUNDARY_BREAK, hand, PlayerWeaponActions.BOUNDARY_BREAK_DURATION, now);
            case "MISSING_STEP" -> startSkill(ClientSkill.MISSING_STEP, hand, PlayerWeaponActions.MISSING_STEP_DURATION, now);
            case "ZERO_THRUST" -> startSkill(ClientSkill.ZERO_THRUST, hand, 8, now);
            case "ZERO_SLASH_RELEASE" -> startSkill(ClientSkill.ZERO_SLASH_RELEASE, hand, 12, now);
            case "AXE_SHATTER" -> startSkill(ClientSkill.AXE_SHATTER, hand, 14, now);
            case "RIFT_CUT" -> startSkill(ClientSkill.RIFT_CUT, hand, 10, now);
            case "ARTIFACT_CAST" -> startSkill(ClientSkill.ARTIFACT_CAST, hand, 11, now);
            default -> {}
        }
    }

    public static PlayerSkeletalPosePolicy.SkillKind currentSkillKind() {
        return switch (activeSkill) {
            case BOUNDARY_BREAK -> PlayerSkeletalPosePolicy.SkillKind.BOUNDARY_BREAK;
            case ZERO_THRUST -> PlayerSkeletalPosePolicy.SkillKind.ZERO_THRUST;
            case ZERO_SLASH_RELEASE -> PlayerSkeletalPosePolicy.SkillKind.ZERO_SLASH_RELEASE;
            case MISSING_STEP -> PlayerSkeletalPosePolicy.SkillKind.MISSING_STEP;
            case AXE_SHATTER -> PlayerSkeletalPosePolicy.SkillKind.AXE_SHATTER;
            case RIFT_CUT -> PlayerSkeletalPosePolicy.SkillKind.RIFT_CUT;
            case ARTIFACT_CAST -> PlayerSkeletalPosePolicy.SkillKind.ARTIFACT_CAST;
            default -> PlayerSkeletalPosePolicy.SkillKind.NONE;
        };
    }

    public static float currentSkillAge(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        return getActiveSkillAge(mc, activeHand, partialTick);
    }

    public static int currentMeleeCombo() {
        return meleeComboIndex;
    }

    /** Perspective-independent melee combo & camera-kick tracking so F5 3rd-person matches 1st-person! */
    public static void clientTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            prevSwingProgress = 0.0F;
            return;
        }
        Item item = mc.player.getMainHandItem().getItem();
        if (!isAnimatedWeapon(item)) {
            prevSwingProgress = mc.player.getAttackAnim(0.0F);
            return;
        }
        float swing = mc.player.getAttackAnim(0.0F);
        if (swing > 0.0F && prevSwingProgress == 0.0F) {
            meleeComboIndex = (meleeComboIndex + 1) % 3;
            float dir = (meleeComboIndex == 1) ? -1.0F : 1.0F;
            float w = weaponWeight(item);
            NihilityPlayerAnimator.triggerCameraKick(dir * 0.72F * w, 0.32F * w, 0.010F * w);
        } else if (swing > 0.0F && swing < prevSwingProgress - 0.35F) {
            meleeComboIndex = (meleeComboIndex + 1) % 3;
        }
        prevSwingProgress = swing;
    }

    public static void reset() {
        activeSkill = ClientSkill.NONE;
        skillStartTick = -1L;
        skillDurationTicks = 0;
        prevSwingProgress = 0.0F;
        meleeComboIndex = 0;
    }

    private static void startSkill(ClientSkill skill, InteractionHand hand, int duration, long gameTime) {
        activeSkill = skill;
        activeHand = hand;
        skillDurationTicks = duration;
        skillStartTick = gameTime;
        switch (skill) {
            case BOUNDARY_BREAK -> NihilityPlayerAnimator.triggerCameraKick(1.9F, -1.1F, 0.032F);
            case ZERO_THRUST -> NihilityPlayerAnimator.triggerCameraKick(0.9F, -0.5F, 0.048F);
            case ZERO_SLASH_RELEASE -> NihilityPlayerAnimator.triggerCameraKick(-1.7F, 0.4F, 0.038F);
            case MISSING_STEP -> NihilityPlayerAnimator.triggerCameraKick(-1.3F, -0.7F, 0.055F);
            case AXE_SHATTER -> NihilityPlayerAnimator.triggerCameraKick(1.6F, 1.4F, 0.028F);
            case RIFT_CUT -> NihilityPlayerAnimator.triggerCameraKick(-1.2F, 0.3F, 0.025F);
            case ARTIFACT_CAST -> NihilityPlayerAnimator.triggerCameraKick(0.45F, -0.45F, 0.016F);
            default -> {}
        }
    }

    private static float getActiveSkillAge(Minecraft mc, InteractionHand hand, float partialTick) {
        if (activeSkill == ClientSkill.NONE || mc.level == null || activeHand != hand) {
            return -1.0F;
        }
        float age = (float) (mc.level.getGameTime() - skillStartTick) + partialTick;
        if (age < 0.0F || age > skillDurationTicks) {
            activeSkill = ClientSkill.NONE;
            return -1.0F;
        }
        return age;
    }

    /** Third-person arm & torso swing synchronization so all weapon skills visibly animate on the player avatar! */
    public static void renderPlayerPre(RenderPlayerEvent.Pre<?> event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (mc.level.getEntity(event.getRenderState().id) instanceof Player renderedPlayer) {
            if (VoidPhaseEvents.hasAnyPhase(renderedPlayer)
                    || (renderedPlayer.isInvisible() && !renderedPlayer.hasEffect(MobEffects.INVISIBILITY))) {
                event.setCanceled(true);
                return;
            }
        }
        if (mc.player == null || event.getRenderState().id != mc.player.getId()) return;
        var state = event.getRenderState();
        float partialTick = event.getPartialTick();
        ItemStack mainStack = mc.player.getMainHandItem();

        if (mc.player.isUsingItem() && mc.player.getUsedItemHand() == InteractionHand.MAIN_HAND
                && mainStack.getItem() instanceof NihilitySword) {
            state.rightArmPose = HumanoidModel.ArmPose.CROSSBOW_HOLD;
            return;
        }

        float t = getActiveSkillAge(mc, InteractionHand.MAIN_HAND, partialTick);
        if (t < 0.0F) {
            // Two-handed greatsword poise in third-person idle/sprint
            if (mainStack.getItem() instanceof NihilityGreatsword) {
                state.rightArmPose = HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }
            return;
        }

        switch (activeSkill) {
            case BOUNDARY_BREAK -> {
                if (t < 15.0F) {
                    state.rightArmPose = HumanoidModel.ArmPose.CROSSBOW_CHARGE;
                    state.attackTime = 0.0F;
                } else if (t < 21.0F) {
                    state.rightArmPose = HumanoidModel.ArmPose.ITEM;
                    state.attackTime = Mth.clamp((t - 15.0F) / 6.0F, 0.08F, 0.96F);
                } else if (t < 27.0F) {
                    state.rightArmPose = HumanoidModel.ArmPose.ITEM;
                    state.attackTime = Mth.clamp((t - 21.0F) / 6.0F, 0.08F, 0.96F);
                } else if (t < 35.0F) {
                    state.rightArmPose = HumanoidModel.ArmPose.ITEM;
                    state.attackTime = Mth.clamp((t - 27.0F) / 8.0F, 0.08F, 0.98F);
                }
            }
            case ZERO_THRUST -> {
                // Crisp lunging rapier-thrust without trident arm lift
                state.rightArmPose = HumanoidModel.ArmPose.ITEM;
                state.attackTime = Mth.clamp(t / 7.0F, 0.14F, 0.98F);
            }
            case ZERO_SLASH_RELEASE -> {
                state.rightArmPose = HumanoidModel.ArmPose.ITEM;
                state.attackTime = Mth.clamp(t / 10.0F, 0.08F, 0.98F);
            }
            case MISSING_STEP -> {
                state.rightArmPose = HumanoidModel.ArmPose.ITEM;
                if (t >= 3.0F) {
                    state.attackTime = Mth.clamp((t - 3.0F) / 7.5F, 0.12F, 0.98F);
                }
            }
            case AXE_SHATTER -> {
                if (t < 4.0F) {
                    state.rightArmPose = HumanoidModel.ArmPose.CROSSBOW_CHARGE;
                    state.attackTime = 0.0F;
                } else if (t < 11.5F) {
                    state.rightArmPose = HumanoidModel.ArmPose.ITEM;
                    state.attackTime = Mth.clamp((t - 4.0F) / 7.5F, 0.08F, 0.98F);
                }
            }
            case RIFT_CUT -> {
                state.rightArmPose = HumanoidModel.ArmPose.ITEM;
                state.attackTime = Mth.clamp(t / 9.0F, 0.08F, 0.98F);
            }
            case ARTIFACT_CAST -> {
                state.rightArmPose = HumanoidModel.ArmPose.BRUSH;
                state.attackTime = Mth.clamp(t / 11.0F, 0.04F, 0.72F);
            }
            default -> {}
        }
    }

    public static boolean shouldRegisterClientExtension(Item item) {
        return isAnimatedWeapon(item) || isAnimatedArtifact(item);
    }

    private static boolean isAnimatedWeapon(Item item) {
        return item instanceof NihilitySword
            || item instanceof NihilityGreatsword
            || item instanceof NihilityDagger
            || item instanceof NihilityAxe
            || item instanceof RiftBlade
            || item instanceof RiftAxe
            || item instanceof AshenSword
            || item instanceof AshenAxe;
    }

    private static boolean isAnimatedArtifact(Item item) {
        return item instanceof StasisLensItem
            || item instanceof ZeroPendulumItem
            || item instanceof CollapseSigilItem
            || item instanceof NihilityZeroingSealItem
            || item instanceof NihilityEffectItem
            || item instanceof LawVesselItem
            || item instanceof BossSummonItem;
    }

    /** Complete First-Person weapon grip, charge, skill & alternating melee swing choreography. */
    private static boolean applyFirstPersonTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm,
                                                     ItemStack stack, float partialTick,
                                                     float equipProcess, float swingProcess) {
        Item item = stack.getItem();
        boolean artifact = isAnimatedArtifact(item);
        if (!isAnimatedWeapon(item) && !artifact) {
            return false;
        }

        Minecraft mc = Minecraft.getInstance();
        InteractionHand hand = (arm == player.getMainArm()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        float side = (arm == HumanoidArm.RIGHT) ? 1.0F : -1.0F;

        // Melee combo & camera kick are tracked in clientTick() for both 1st-person and F5!

        float weight = weaponWeight(item);
        float clock = (player.tickCount + partialTick) * 0.05F;
        updateInertialSprings(player, partialTick, clock, weight);

        // Smooth equip curve (cubic settle instead of linear drop)
        float equipEase = equipProcess * equipProcess * (3.0F - 2.0F * equipProcess);
        poseStack.translate(side * 0.56F, -0.52F + equipEase * -0.58F, -0.72F);

        // Apply spring-damped camera inertia, airborne vertical lag, figure-8 gait bob & subtle idle breath!
        applyProceduralInertia(poseStack, player, side, partialTick, weight);

        // 1) Active Right-Click Skill Choreography (takes priority over vanilla swing)
        float skillAge = getActiveSkillAge(mc, hand, partialTick);
        if (skillAge >= 0.0F) {
            if (activeSkill == ClientSkill.ZERO_THRUST && item instanceof NihilitySword) {
                applyZeroThrustFirstPerson(poseStack, side, skillAge);
                return true;
            }
            if (activeSkill == ClientSkill.ZERO_SLASH_RELEASE && item instanceof NihilitySword) {
                applyZeroSlashRelease(poseStack, side, skillAge);
                return true;
            }
            if (activeSkill == ClientSkill.BOUNDARY_BREAK && item instanceof NihilityGreatsword) {
                applyBoundaryBreakFirstPerson(poseStack, side, skillAge);
                return true;
            }
            if (activeSkill == ClientSkill.MISSING_STEP && item instanceof NihilityDagger) {
                applyMissingStepFirstPerson(poseStack, side, skillAge);
                return true;
            }
            if (activeSkill == ClientSkill.AXE_SHATTER && (item instanceof NihilityAxe || item instanceof RiftAxe)) {
                applyAxeShatterFirstPerson(poseStack, side, skillAge);
                return true;
            }
            if (activeSkill == ClientSkill.RIFT_CUT && item instanceof RiftBlade) {
                applyRiftCutFirstPerson(poseStack, side, skillAge);
                return true;
            }
            if (activeSkill == ClientSkill.ARTIFACT_CAST && artifact) {
                applyArtifactCastFirstPerson(poseStack, side, skillAge);
                return true;
            }
        }

        // 1b) Active Artifact Levitating Focus Idle (subtle floating poise & cast pulse)
        if (artifact) {
            float age = player.tickCount + partialTick;
            float hover = Mth.sin(age * 0.11F) * 0.022F;
            poseStack.translate(side * -0.06F, 0.03F + hover, -0.04F);
            poseStack.mulPose(Axis.YP.rotationDegrees(side * (10.0F + Mth.cos(age * 0.07F) * 4.5F)));
            poseStack.mulPose(Axis.ZP.rotationDegrees(side * (Mth.sin(age * 0.09F) * 3.5F)));
            if (swingProcess > 0.001F) {
                float env = AnimationCurvePolicy.combatSwingEnvelope(swingProcess);
                poseStack.translate(side * (-0.12F * env), 0.10F * env, -0.22F * env);
                poseStack.mulPose(Axis.XP.rotationDegrees(-32.0F * env));
            }
            return true;
        }

        // 2) Blade of Zero Charge Stance (progressive tension draw with resonant micro-tremor)
        if (item instanceof NihilitySword && player.isUsingItem() && player.getUsedItemHand() == hand) {
            float ticks = player.getTicksUsingItem(partialTick);
            float charge = AnimationCurvePolicy.easeOutExpo(Mth.clamp(ticks / 18.0F, 0.0F, 1.0F));
            float hum = Mth.sin(ticks * 0.95F) * (0.9F + 1.4F * charge) * charge;
            poseStack.translate(side * (-0.15F * charge), 0.09F * charge, -0.11F * charge);
            poseStack.mulPose(Axis.XP.rotationDegrees(-16.0F * charge + hum));
            poseStack.mulPose(Axis.YP.rotationDegrees(side * (24.0F * charge)));
            poseStack.mulPose(Axis.ZP.rotationDegrees(side * (28.0F * charge)));
            return true;
        }

        // 3) Custom Expressive 3-Hit Martial Left-Click Melee Combos per Weapon Class!
        if (swingProcess > 0.001F) {
            if (item instanceof NihilitySword || item instanceof RiftBlade || item instanceof AshenSword) {
                applySwordMeleeSwing(poseStack, side, swingProcess, meleeComboIndex);
            } else if (item instanceof NihilityGreatsword) {
                applyGreatswordMeleeSwing(poseStack, side, swingProcess);
            } else if (item instanceof NihilityDagger) {
                applyDaggerMeleeSwing(poseStack, side, swingProcess, meleeComboIndex);
            } else if (item instanceof NihilityAxe || item instanceof RiftAxe || item instanceof AshenAxe) {
                applyAxeMeleeSwing(poseStack, side, swingProcess, meleeComboIndex & 1);
            }
            return true;
        }

        return true;
    }

    private static float weaponWeight(Item item) {
        if (item instanceof NihilityDagger) return 0.68F;
        if (item instanceof NihilityGreatsword) return 1.42F;
        if (item instanceof NihilityAxe || item instanceof RiftAxe || item instanceof AshenAxe) return 1.22F;
        return 1.00F;
    }

    private static void updateInertialSprings(LocalPlayer player, float partialTick, float clock, float weight) {
        float camYaw = player.getViewYRot(partialTick);
        float camPitch = player.getViewXRot(partialTick);
        if (lastFrameClock < 0.0F || clock < lastFrameClock || clock - lastFrameClock > 0.5F) {
            lastFrameClock = clock;
            lastCamYaw = camYaw;
            lastCamPitch = camPitch;
            swayYawPos = swayYawVel = swayPitchPos = swayPitchVel = airLagPos = airLagVel = 0.0F;
            return;
        }
        float dt = Math.max(0.0F, Math.min(0.05F, clock - lastFrameClock));
        if (dt <= 1.0E-5F) {
            return;
        }
        lastFrameClock = clock;

        float dYaw = Mth.clamp(Mth.wrapDegrees(camYaw - lastCamYaw), -24.0F, 24.0F);
        float dPitch = Mth.clamp(camPitch - lastCamPitch, -24.0F, 24.0F);
        lastCamYaw = camYaw;
        lastCamPitch = camPitch;

        // Impulse into spring-damper so turning camera creates genuine weapon inertia & settle
        float stiffness = 210.0F / weight;
        float damping = 22.0F / (float) Math.sqrt(weight);
        swayYawVel = Mth.clamp(swayYawVel - dYaw * 1.35F * weight, -36.0F, 36.0F);
        swayPitchVel = Mth.clamp(swayPitchVel - dPitch * 1.15F * weight, -36.0F, 36.0F);

        float[] nextYaw = AnimationCurvePolicy.springStep(swayYawPos, swayYawVel, 0.0F, stiffness, damping, dt);
        swayYawPos = Mth.clamp(nextYaw[0], -14.0F, 14.0F);
        swayYawVel = nextYaw[1];

        float[] nextPitch = AnimationCurvePolicy.springStep(swayPitchPos, swayPitchVel, 0.0F, stiffness, damping, dt);
        swayPitchPos = Mth.clamp(nextPitch[0], -12.0F, 12.0F);
        swayPitchVel = nextPitch[1];

        float targetAir = Mth.clamp((float) -player.getDeltaMovement().y * 0.14F * weight, -0.09F, 0.11F);
        float[] nextAir = AnimationCurvePolicy.springStep(airLagPos, airLagVel, targetAir, 145.0F, 18.0F, dt);
        airLagPos = Mth.clamp(nextAir[0], -0.10F, 0.12F);
        airLagVel = nextAir[1];

        float horizSpeed = (float) Math.hypot(player.getDeltaMovement().x, player.getDeltaMovement().z);
        float targetWalk = player.onGround() ? Mth.clamp(horizSpeed * 4.4F, 0.0F, 1.25F) : 0.0F;
        walkBobAmp = AnimationCurvePolicy.damp(walkBobAmp, targetWalk, 10.0F, dt);
    }

    private static void applyProceduralInertia(PoseStack ps, LocalPlayer player, float side, float partialTick, float weight) {
        float age = player.tickCount + partialTick;
        // Organic idle breath micro-motion
        float breathY = Mth.sin(age * 0.075F) * 0.0085F;
        float breathRoll = Mth.cos(age * 0.055F) * 0.65F;

        // Figure-8 walk gait bob
        float walkPos = player.walkAnimation.position(partialTick);
        float[] bob = AnimationCurvePolicy.figureEightWalkBob(walkPos, walkBobAmp, weight);

        ps.translate(
            side * (bob[0] + swayYawPos * 0.0045F),
            bob[1] + breathY + airLagPos + swayPitchPos * 0.0038F,
            Math.abs(swayYawPos) * -0.0018F
        );
        float sprintCant = player.isSprinting() && player.onGround() ? Mth.clamp(walkBobAmp, 0.0F, 1.0F) : 0.0F;
        if (sprintCant > 0.01F) {
            ps.translate(side * (-0.08F * sprintCant), -0.04F * sprintCant, -0.05F * sprintCant);
        }
        ps.mulPose(Axis.XP.rotationDegrees(swayPitchPos * 0.72F + airLagPos * 55.0F - 14.0F * sprintCant));
        ps.mulPose(Axis.YP.rotationDegrees(swayYawPos * 0.85F + side * (16.0F * sprintCant)));
        ps.mulPose(Axis.ZP.rotationDegrees(side * (bob[2] + breathRoll + swayYawPos * 0.45F + 10.0F * sprintCant)));
    }

    /** Blade of Zero Quick-Tap: lightning-fast 3D forward rapier-lance thrust with crisp recoil settle. */
    private static void applyZeroThrustFirstPerson(PoseStack ps, float side, float t) {
        if (t < 1.8F) {
            float p = AnimationCurvePolicy.easeOutExpo(t / 1.8F);
            ps.translate(side * (-0.18F * p), 0.03F * p, 0.14F * p);
            ps.mulPose(Axis.XP.rotationDegrees(-62.0F * p));
            ps.mulPose(Axis.YP.rotationDegrees(side * (16.0F * p)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (-18.0F * p)));
        } else if (t < 4.5F) {
            float p = AnimationCurvePolicy.easeOutExpo((t - 1.8F) / 2.7F);
            ps.translate(
                side * Mth.lerp(p, -0.18F, -0.34F),
                Mth.lerp(p, 0.03F, 0.06F),
                Mth.lerp(p, 0.14F, -0.64F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -62.0F, -92.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 16.0F, 8.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, -18.0F, 24.0F)));
        } else {
            float p = AnimationCurvePolicy.easeInOutCubic(Mth.clamp((t - 4.5F) / 3.5F, 0.0F, 1.0F));
            ps.translate(
                side * Mth.lerp(p, -0.34F, 0.0F),
                Mth.lerp(p, 0.06F, 0.0F),
                Mth.lerp(p, -0.64F, 0.0F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -92.0F, 0.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 8.0F, 0.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 24.0F, 0.0F)));
        }
    }

    /** Blade of Zero: explosive wide diagonal iaijutsu draw-slash sweeping completely across the screen! */
    private static void applyZeroSlashRelease(PoseStack ps, float side, float t) {
        if (t < 3.5F) {
            float p = easeOutCubic(t / 3.5F);
            float tx = Mth.lerp(p, -0.14F, -0.74F);
            float ty = Mth.lerp(p, 0.08F, -0.22F);
            float tz = Mth.lerp(p, -0.10F, -0.34F);
            ps.translate(side * tx, ty, tz);
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -14.0F, -84.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 22.0F, 52.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 26.0F, 92.0F)));
        } else if (t < 6.0F) {
            ps.translate(side * (-0.74F), -0.22F, -0.34F);
            ps.mulPose(Axis.XP.rotationDegrees(-84.0F));
            ps.mulPose(Axis.YP.rotationDegrees(side * 52.0F));
            ps.mulPose(Axis.ZP.rotationDegrees(side * 92.0F));
        } else {
            float p = easeInOutQuad(Mth.clamp((t - 6.0F) / 6.0F, 0.0F, 1.0F));
            ps.translate(side * Mth.lerp(p, -0.74F, 0.0F), Mth.lerp(p, -0.22F, 0.0F), Mth.lerp(p, -0.34F, 0.0F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -84.0F, 0.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 52.0F, 0.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 92.0F, 0.0F)));
        }
    }

    /** Rift Blade right-click: crisp quick arc slash across center. */
    private static void applyRiftCutFirstPerson(PoseStack ps, float side, float t) {
        if (t < 2.2F) {
            float p = easeOutCubic(t / 2.2F);
            ps.translate(side * (0.10F * p), 0.14F * p, 0.06F * p);
            ps.mulPose(Axis.XP.rotationDegrees(22.0F * p));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (-26.0F * p)));
        } else if (t < 5.5F) {
            float p = easeOutCubic((t - 2.2F) / 3.3F);
            ps.translate(side * Mth.lerp(p, 0.10F, -0.66F), Mth.lerp(p, 0.14F, -0.18F), Mth.lerp(p, 0.06F, -0.32F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, 22.0F, -78.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 0.0F, 48.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, -26.0F, 82.0F)));
        } else {
            float p = easeInOutQuad(Mth.clamp((t - 5.5F) / 4.5F, 0.0F, 1.0F));
            ps.translate(side * Mth.lerp(p, -0.66F, 0.0F), Mth.lerp(p, -0.18F, 0.0F), Mth.lerp(p, -0.32F, 0.0F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -78.0F, 0.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 48.0F, 0.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 82.0F, 0.0F)));
        }
    }

    /** Boundary Greatsword: 15t overhead hoist -> Wave 1 Slam (15t) -> Wave 2 Reverse Sweep (21t) -> Wave 3 Crushing Finish (27t)! */
    private static void applyBoundaryBreakFirstPerson(PoseStack ps, float side, float t) {
        if (t < 15.0F) {
            float p = easeOutCubic(t / 15.0F);
            float tremor = Mth.sin(t * 1.4F) * 1.6F * p;
            ps.translate(side * (-0.10F * p), 0.30F * p, 0.10F * p);
            ps.mulPose(Axis.XP.rotationDegrees(44.0F * p + tremor));
            ps.mulPose(Axis.YP.rotationDegrees(side * (-16.0F * p)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (20.0F * p)));
        } else if (t < 21.0F) {
            float p = easeOutCubic((t - 15.0F) / 6.0F);
            ps.translate(side * Mth.lerp(p, -0.10F, -0.58F), Mth.lerp(p, 0.30F, -0.34F), Mth.lerp(p, 0.10F, -0.36F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, 44.0F, -98.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, -16.0F, 36.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 20.0F, 72.0F)));
        } else if (t < 27.0F) {
            float p = easeOutCubic((t - 21.0F) / 6.0F);
            ps.translate(side * Mth.lerp(p, -0.58F, 0.16F), Mth.lerp(p, -0.34F, 0.18F), Mth.lerp(p, -0.36F, -0.24F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -98.0F, -32.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 36.0F, -32.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 72.0F, -58.0F)));
        } else if (t < 33.0F) {
            float p = easeOutCubic((t - 27.0F) / 6.0F);
            ps.translate(side * Mth.lerp(p, 0.16F, -0.34F), Mth.lerp(p, 0.18F, -0.40F), Mth.lerp(p, -0.24F, -0.36F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -32.0F, -106.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, -32.0F, 24.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, -58.0F, 28.0F)));
        } else {
            float p = easeInOutQuad(Mth.clamp((t - 33.0F) / 6.0F, 0.0F, 1.0F));
            ps.translate(side * Mth.lerp(p, -0.34F, 0.0F), Mth.lerp(p, -0.40F, 0.0F), Mth.lerp(p, -0.36F, 0.0F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -106.0F, 0.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 24.0F, 0.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 28.0F, 0.0F)));
        }
    }

    /** Rift Dagger: Coiled low draw -> Razor-fast lunging stab & cross-rip! */
    private static void applyMissingStepFirstPerson(PoseStack ps, float side, float t) {
        if (t < 3.0F) {
            float p = easeOutCubic(t / 3.0F);
            ps.translate(side * (0.10F * p), -0.08F * p, 0.16F * p);
            ps.mulPose(Axis.XP.rotationDegrees(24.0F * p));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (-20.0F * p)));
        } else if (t < 7.0F) {
            float p = easeOutCubic((t - 3.0F) / 4.0F);
            ps.translate(side * Mth.lerp(p, 0.10F, -0.42F), Mth.lerp(p, -0.08F, 0.04F), Mth.lerp(p, 0.16F, -0.52F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, 24.0F, -86.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 0.0F, 34.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, -20.0F, 72.0F)));
        } else {
            float p = easeInOutQuad(Mth.clamp((t - 7.0F) / 5.0F, 0.0F, 1.0F));
            ps.translate(side * Mth.lerp(p, -0.42F, 0.0F), Mth.lerp(p, 0.04F, 0.0F), Mth.lerp(p, -0.52F, 0.0F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -86.0F, 0.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 34.0F, 0.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 72.0F, 0.0F)));
        }
    }

    /** Nihility & Rift Axe Right-Click: high shoulder windup -> armor-shattering downward-diagonal cleave -> weighty recovery! */
    private static void applyAxeShatterFirstPerson(PoseStack ps, float side, float t) {
        if (t < 3.5F) {
            float p = easeOutCubic(t / 3.5F);
            ps.translate(side * (0.14F * p), 0.24F * p, 0.10F * p);
            ps.mulPose(Axis.XP.rotationDegrees(40.0F * p));
            ps.mulPose(Axis.YP.rotationDegrees(side * (-16.0F * p)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (-22.0F * p)));
        } else if (t < 8.5F) {
            float p = easeOutCubic((t - 3.5F) / 5.0F);
            ps.translate(side * Mth.lerp(p, 0.14F, -0.52F), Mth.lerp(p, 0.24F, -0.34F), Mth.lerp(p, 0.10F, -0.38F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, 40.0F, -98.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, -16.0F, 34.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, -22.0F, 56.0F)));
        } else {
            float p = easeInOutQuad(Mth.clamp((t - 8.5F) / 5.5F, 0.0F, 1.0F));
            ps.translate(side * Mth.lerp(p, -0.52F, 0.0F), Mth.lerp(p, -0.34F, 0.0F), Mth.lerp(p, -0.38F, 0.0F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -98.0F, 0.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 34.0F, 0.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 56.0F, 0.0F)));
        }
    }

    /** Axes left-click: heavy alternating diagonal chop & rising hook cleave. */
    private static void applyAxeMeleeSwing(PoseStack ps, float side, float swing, int parity) {
        if (parity == 0) {
            // Heavy overhead diagonal chop
            if (swing < 0.24F) {
                float p = easeOutCubic(swing / 0.24F);
                ps.translate(side * (0.08F * p), 0.20F * p, 0.08F * p);
                ps.mulPose(Axis.XP.rotationDegrees(30.0F * p));
                ps.mulPose(Axis.ZP.rotationDegrees(side * (-16.0F * p)));
            } else if (swing < 0.58F) {
                float p = easeOutCubic((swing - 0.24F) / 0.34F);
                ps.translate(side * Mth.lerp(p, 0.08F, -0.46F), Mth.lerp(p, 0.20F, -0.30F), Mth.lerp(p, 0.08F, -0.32F));
                ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, 30.0F, -88.0F)));
                ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 0.0F, 28.0F)));
                ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, -16.0F, 48.0F)));
            } else {
                float p = easeInOutQuad((swing - 0.58F) / 0.42F);
                ps.translate(side * Mth.lerp(p, -0.46F, 0.0F), Mth.lerp(p, -0.30F, 0.0F), Mth.lerp(p, -0.32F, 0.0F));
                ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -88.0F, 0.0F)));
                ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 28.0F, 0.0F)));
                ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 48.0F, 0.0F)));
            }
        } else {
            // Heavy side-hook backhand cleave
            if (swing < 0.22F) {
                float p = easeOutCubic(swing / 0.22F);
                ps.translate(side * (-0.34F * p), -0.14F * p, 0.02F * p);
                ps.mulPose(Axis.XP.rotationDegrees(-20.0F * p));
                ps.mulPose(Axis.ZP.rotationDegrees(side * (56.0F * p)));
            } else if (swing < 0.58F) {
                float p = easeOutCubic((swing - 0.22F) / 0.36F);
                ps.translate(side * Mth.lerp(p, -0.34F, 0.10F), Mth.lerp(p, -0.14F, 0.14F), Mth.lerp(p, 0.02F, -0.28F));
                ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -20.0F, -64.0F)));
                ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 16.0F, -24.0F)));
                ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 56.0F, -34.0F)));
            } else {
                float p = easeInOutQuad((swing - 0.58F) / 0.42F);
                ps.translate(side * Mth.lerp(p, 0.10F, 0.0F), Mth.lerp(p, 0.14F, 0.0F), Mth.lerp(p, -0.28F, 0.0F));
                ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -64.0F, 0.0F)));
                ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, -24.0F, 0.0F)));
                ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, -34.0F, 0.0F)));
            }
        }
    }

    /** Swords left-click 3-hit fluid martial combo (Forehand Diagonal -> Rising Backhand -> Piercing Snap-Thrust). */
    private static void applySwordMeleeSwing(PoseStack ps, float side, float swing, int combo) {
        float env = AnimationCurvePolicy.combatSwingEnvelope(swing);
        if (combo == 0) {
            ps.translate(side * (-0.54F * env), -0.18F * env + 0.05F * Math.max(0.0F, -env), -0.26F * Math.max(0.0F, env));
            ps.mulPose(Axis.XP.rotationDegrees(-72.0F * env));
            ps.mulPose(Axis.YP.rotationDegrees(side * (42.0F * env)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (74.0F * env)));
        } else if (combo == 1) {
            float coil = AnimationCurvePolicy.easeInOutCubic(Mth.clamp(swing / 0.24F, 0.0F, 1.0F))
                * (1.0F - AnimationCurvePolicy.easeInOutCubic(Mth.clamp((swing - 0.56F) / 0.44F, 0.0F, 1.0F)));
            ps.translate(side * (-0.36F * coil + 0.44F * Math.max(0.0F, env)), -0.14F * coil + 0.22F * Math.max(0.0F, env), -0.26F * Math.max(0.0F, env));
            ps.mulPose(Axis.XP.rotationDegrees(-54.0F * Math.max(0.0F, env) - 18.0F * coil));
            ps.mulPose(Axis.YP.rotationDegrees(side * (-32.0F * env)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (56.0F * coil - 84.0F * Math.max(0.0F, env))));
        } else {
            // 3rd hit: crisp center-line thrust finish!
            ps.translate(side * (-0.28F * Math.max(0.0F, env)), 0.04F * env, -0.52F * env);
            ps.mulPose(Axis.XP.rotationDegrees(-88.0F * Math.max(0.0F, env) + 18.0F * Math.min(0.0F, env)));
            ps.mulPose(Axis.YP.rotationDegrees(side * (12.0F * env)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (18.0F * env)));
        }
    }

    /** Boundary Greatsword left-click: heavy overhead windup -> crashing downward cleave. */
    private static void applyGreatswordMeleeSwing(PoseStack ps, float side, float swing) {
        if (swing < 0.26F) {
            float p = easeOutCubic(swing / 0.26F);
            ps.translate(side * (-0.06F * p), 0.24F * p, 0.08F * p);
            ps.mulPose(Axis.XP.rotationDegrees(34.0F * p));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (14.0F * p)));
        } else if (swing < 0.60F) {
            float p = easeOutCubic((swing - 0.26F) / 0.34F);
            ps.translate(side * Mth.lerp(p, -0.06F, -0.38F), Mth.lerp(p, 0.24F, -0.34F), Mth.lerp(p, 0.08F, -0.32F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, 34.0F, -96.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 0.0F, 24.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 14.0F, 38.0F)));
        } else {
            float p = easeInOutQuad((swing - 0.60F) / 0.40F);
            ps.translate(side * Mth.lerp(p, -0.38F, 0.0F), Mth.lerp(p, -0.34F, 0.0F), Mth.lerp(p, -0.32F, 0.0F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -96.0F, 0.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 24.0F, 0.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 38.0F, 0.0F)));
        }
    }

    /** Rift Dagger left-click: razor-fast 3-hit assassin combo (Slash In -> Reverse Cut -> Rising Spine Stab). */
    private static void applyDaggerMeleeSwing(PoseStack ps, float side, float swing, int combo) {
        float env = AnimationCurvePolicy.combatSwingEnvelope(swing);
        if (combo == 0) {
            ps.translate(side * (-0.46F * env), -0.06F * env, -0.36F * Math.max(0.0F, env));
            ps.mulPose(Axis.XP.rotationDegrees(-74.0F * env));
            ps.mulPose(Axis.YP.rotationDegrees(side * (34.0F * env)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (76.0F * env)));
        } else if (combo == 1) {
            ps.translate(side * (-0.16F * env), 0.10F * env, -0.40F * Math.max(0.0F, env));
            ps.mulPose(Axis.XP.rotationDegrees(-80.0F * env));
            ps.mulPose(Axis.YP.rotationDegrees(side * (-28.0F * env)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (-62.0F * env)));
        } else {
            // 3rd hit: reverse-grip upward spine stab!
            ps.translate(side * (-0.24F * Math.max(0.0F, env)), 0.14F * env, -0.50F * env);
            ps.mulPose(Axis.XP.rotationDegrees(-96.0F * Math.max(0.0F, env)));
            ps.mulPose(Axis.YP.rotationDegrees(side * (10.0F * env)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (168.0F * Math.max(0.0F, env))));
        }
    }

    /** Active Artifacts (Stasis Lens, Pendulum, Collapse Sigil, Zeroing Seal): crisp ritual focal lift & snap release. */
    private static void applyArtifactCastFirstPerson(PoseStack ps, float side, float t) {
        if (t < 3.5F) {
            float p = AnimationCurvePolicy.easeOutExpo(t / 3.5F);
            ps.translate(side * (-0.16F * p), 0.14F * p, -0.18F * p);
            ps.mulPose(Axis.XP.rotationDegrees(-24.0F * p));
            ps.mulPose(Axis.YP.rotationDegrees(side * (22.0F * p)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * (-14.0F * p)));
        } else if (t < 6.5F) {
            float p = AnimationCurvePolicy.easeOutExpo((t - 3.5F) / 3.0F);
            ps.translate(
                side * Mth.lerp(p, -0.16F, -0.22F),
                Mth.lerp(p, 0.14F, 0.06F),
                Mth.lerp(p, -0.18F, -0.34F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -24.0F, -48.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 22.0F, 8.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, -14.0F, 18.0F)));
        } else {
            float p = AnimationCurvePolicy.easeInOutCubic(Mth.clamp((t - 6.5F) / 4.5F, 0.0F, 1.0F));
            ps.translate(
                side * Mth.lerp(p, -0.22F, 0.0F),
                Mth.lerp(p, 0.06F, 0.0F),
                Mth.lerp(p, -0.34F, 0.0F));
            ps.mulPose(Axis.XP.rotationDegrees(Mth.lerp(p, -48.0F, 0.0F)));
            ps.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(p, 8.0F, 0.0F)));
            ps.mulPose(Axis.ZP.rotationDegrees(side * Mth.lerp(p, 18.0F, 0.0F)));
        }
    }

    private static float easeOutCubic(float x) {
        float inv = 1.0F - Mth.clamp(x, 0.0F, 1.0F);
        return 1.0F - inv * inv * inv;
    }

    private static float easeInOutQuad(float x) {
        float c = Mth.clamp(x, 0.0F, 1.0F);
        return c < 0.5F ? 2.0F * c * c : 1.0F - (-2.0F * c + 2.0F) * (-2.0F * c + 2.0F) * 0.5F;
    }

    private NihilityWeaponAnimation() {
    }
}
