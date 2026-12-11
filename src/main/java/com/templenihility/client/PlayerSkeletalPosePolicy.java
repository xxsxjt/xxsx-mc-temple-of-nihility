package com.templenihility.client;

/**
 * Pure-math full-body skeletal pose solver for Temple of Nihility player combat choreography.
 * Computes additive & target joint rotations (radians) for body, head, rightArm, leftArm,
 * rightLeg, and leftLeg across every Nihility weapon class, active skill, charge stance,
 * and 3-hit martial melee combo. All outputs are finite and strictly bounded.
 */
public final class PlayerSkeletalPosePolicy {
    public enum WeaponClass {
        NONE,
        SWORD,
        GREATSWORD,
        DAGGER,
        AXE,
        ARTIFACT
    }

    public enum SkillKind {
        NONE,
        BOUNDARY_BREAK,
        ZERO_THRUST,
        ZERO_SLASH_RELEASE,
        MISSING_STEP,
        AXE_SHATTER,
        RIFT_CUT,
        ARTIFACT_CAST
    }

    /**
     * Full 6-bone delta/target pose in radians.
     * blend in [0, 1] indicates how strongly the martial pose overrides vanilla gait arms/torso.
     */
    public record BonePose(
        float blend,
        float bodyX, float bodyY, float bodyZ,
        float rightArmX, float rightArmY, float rightArmZ,
        float leftArmX, float leftArmY, float leftArmZ,
        float legStrideSplit,
        float crouchDip
    ) {
        public static final BonePose NEUTRAL = new BonePose(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    private PlayerSkeletalPosePolicy() {
    }

    public static BonePose solvePose(WeaponClass weapon, SkillKind skill, float skillAge,
                                     boolean chargingSword, float chargeTicks,
                                     float swingProgress, int comboIndex,
                                     boolean sprinting, float walkSpeed, float ageInTicks) {
        if (weapon == null || weapon == WeaponClass.NONE) {
            return BonePose.NEUTRAL;
        }
        float breath = (float) Math.sin(ageInTicks * 0.085F) * 0.028F;

        // 1) Active Skill Full-Body Choreography (highest priority)
        if (skill != null && skill != SkillKind.NONE && skillAge >= 0.0F) {
            return switch (skill) {
                case BOUNDARY_BREAK -> solveBoundaryBreak(skillAge);
                case ZERO_THRUST -> solveZeroThrust(skillAge);
                case ZERO_SLASH_RELEASE -> solveZeroSlashRelease(skillAge);
                case MISSING_STEP -> solveMissingStep(skillAge);
                case AXE_SHATTER -> solveAxeShatter(skillAge);
                case RIFT_CUT -> solveRiftCut(skillAge);
                case ARTIFACT_CAST -> solveArtifactCast(skillAge);
                default -> BonePose.NEUTRAL;
            };
        }

        // 2) Blade of Zero Charge Stance (authentic iaido / fencer draw coil)
        if (weapon == WeaponClass.SWORD && chargingSword) {
            float c = AnimationCurvePolicy.easeOutExpo(clamp01(chargeTicks / 18.0F));
            float tremor = (float) Math.sin(chargeTicks * 1.15F) * 0.025F * c;
            return new BonePose(
                0.85F * c + 0.15F,
                0.14F * c, -0.52F * c, -0.05F * c,
                -0.68F * c + tremor, -0.42F * c, 0.24F * c,
                -1.08F * c, 0.56F * c, -0.18F * c,
                0.38F * c, 0.22F * c
            );
        }

        // 3) Left-Click 3-Hit Martial Melee Combos with Full-Torso Twist!
        if (swingProgress > 0.001F) {
            int combo = Math.floorMod(comboIndex, 3);
            return switch (weapon) {
                case GREATSWORD -> solveGreatswordMelee(swingProgress, combo & 1);
                case SWORD -> solveSwordMelee(swingProgress, combo);
                case DAGGER -> solveDaggerMelee(swingProgress, combo);
                case AXE -> solveAxeMelee(swingProgress, combo & 1);
                case ARTIFACT -> solveArtifactCast(swingProgress * 9.0F);
                default -> BonePose.NEUTRAL;
            };
        }

        // 4) Distinctive Martial Idle / Sprint Stances per Weapon Class
        float sp = sprinting ? clamp01(walkSpeed * 1.35F) : 0.0F;
        return switch (weapon) {
            case GREATSWORD -> new BonePose(
                // Two-handed greatsword poise: right hand holds hilt, left arm actively grips pommel across chest!
                0.78F,
                0.06F + 0.16F * sp, -0.22F - 0.10F * sp, -0.03F,
                -0.78F + 0.16F * sp + breath, -0.34F, 0.14F,
                -0.96F + 0.12F * sp + breath, 0.62F, -0.18F,
                0.0F, 0.04F * sp
            );
            case SWORD -> new BonePose(
                // Sleek fencer / iaido ready stance
                0.52F,
                0.04F + 0.14F * sp, -0.14F - 0.12F * sp, 0.0F,
                -0.36F + 0.24F * sp + breath, -0.16F, 0.12F + 0.12F * sp,
                -0.22F - 0.18F * sp - breath, 0.18F, -0.12F,
                0.0F, 0.02F * sp
            );
            case DAGGER -> new BonePose(
                // Predatory low assassin crouch-ready carry
                0.58F,
                0.10F + 0.20F * sp, -0.18F, 0.0F,
                -0.28F + 0.42F * sp + breath, -0.18F, 0.24F + 0.14F * sp,
                -0.58F + 0.18F * sp - breath, 0.34F, -0.16F,
                0.0F, 0.08F + 0.08F * sp
            );
            case AXE -> new BonePose(
                // Grounded heavy vanguard battleaxe stance
                0.62F,
                0.05F + 0.14F * sp, -0.16F, 0.02F,
                -0.54F + 0.22F * sp + breath, -0.22F, 0.16F,
                -0.46F + 0.15F * sp + breath, 0.32F, -0.14F,
                0.0F, 0.04F * sp
            );
            case ARTIFACT -> new BonePose(
                // Ceremonial focus poise
                0.45F,
                -0.02F, 0.04F, 0.0F,
                -0.68F + breath * 1.4F, -0.12F, 0.10F,
                -0.26F - breath, 0.22F, -0.10F,
                0.0F, 0.0F
            );
            default -> BonePose.NEUTRAL;
        };
    }

    private static BonePose solveBoundaryBreak(float t) {
        if (t < 15.0F) {
            float p = AnimationCurvePolicy.easeOutExpo(t / 15.0F);
            // Deep braced two-handed right-shoulder coil
            return new BonePose(
                0.96F,
                0.24F * p, -0.72F * p, -0.08F * p,
                lerp(p, -0.78F, -2.35F), lerp(p, -0.34F, -0.52F), lerp(p, 0.14F, 0.46F),
                lerp(p, -0.96F, -2.05F), lerp(p, 0.62F, 0.68F), lerp(p, -0.18F, -0.26F),
                0.44F * p, 0.35F * p
            );
        } else if (t < 21.0F) {
            float p = AnimationCurvePolicy.easeOutExpo((t - 15.0F) / 6.0F);
            // Wave 1: crushing horizontal right-to-left torso whip
            return new BonePose(
                1.0F,
                lerp(p, 0.24F, 0.32F), lerp(p, -0.72F, 0.84F), lerp(p, -0.08F, 0.12F),
                lerp(p, -2.35F, -1.05F), lerp(p, -0.52F, 0.78F), lerp(p, 0.46F, -0.62F),
                lerp(p, -2.05F, -1.12F), lerp(p, 0.68F, 0.92F), lerp(p, -0.26F, 0.24F),
                lerp(p, 0.44F, -0.36F), 0.28F
            );
        } else if (t < 27.0F) {
            float p = AnimationCurvePolicy.easeOutExpo((t - 21.0F) / 6.0F);
            // Wave 2: reverse rising diagonal backhand sweep
            return new BonePose(
                1.0F,
                lerp(p, 0.32F, -0.06F), lerp(p, 0.84F, -0.78F), lerp(p, 0.12F, -0.14F),
                lerp(p, -1.05F, -2.42F), lerp(p, 0.78F, -0.45F), lerp(p, -0.62F, 0.58F),
                lerp(p, -1.12F, -2.18F), lerp(p, 0.92F, 0.42F), lerp(p, 0.24F, -0.32F),
                lerp(p, -0.36F, 0.42F), lerp(p, 0.28F, 0.08F)
            );
        } else if (t < 35.0F) {
            float p = AnimationCurvePolicy.easeOutExpo((t - 27.0F) / 8.0F);
            // Wave 3: final overhead tectonic slam
            return new BonePose(
                1.0F,
                lerp(p, -0.06F, 0.46F), lerp(p, -0.78F, 0.26F), lerp(p, -0.14F, 0.06F),
                lerp(p, -2.42F, -0.18F), lerp(p, -0.45F, 0.34F), lerp(p, 0.58F, -0.18F),
                lerp(p, -2.18F, -0.42F), lerp(p, 0.42F, 0.64F), lerp(p, -0.32F, 0.16F),
                0.52F * p, 0.45F * p
            );
        } else {
            float p = AnimationCurvePolicy.easeInOutCubic(clamp01((t - 35.0F) / 4.0F));
            return new BonePose(
                lerp(p, 1.0F, 0.78F),
                lerp(p, 0.46F, 0.06F), lerp(p, 0.26F, -0.22F), lerp(p, 0.06F, -0.03F),
                lerp(p, -0.18F, -0.78F), lerp(p, 0.34F, -0.34F), lerp(p, -0.18F, 0.14F),
                lerp(p, -0.42F, -0.96F), lerp(p, 0.64F, 0.62F), lerp(p, 0.16F, -0.18F),
                lerp(p, 0.52F, 0.0F), lerp(p, 0.45F, 0.0F)
            );
        }
    }

    private static BonePose solveZeroThrust(float t) {
        if (t < 1.8F) {
            float p = AnimationCurvePolicy.easeOutExpo(t / 1.8F);
            return new BonePose(
                0.95F,
                0.14F * p, -0.58F * p, -0.06F * p,
                lerp(p, -0.36F, -0.95F), lerp(p, -0.16F, -0.42F), 0.26F * p,
                lerp(p, -0.22F, -0.82F), 0.46F * p, -0.22F * p,
                0.30F * p, 0.22F * p
            );
        } else if (t < 5.0F) {
            float p = AnimationCurvePolicy.easeOutExpo((t - 1.8F) / 3.2F);
            // Explosive fencer lunge: dead-straight piercing right arm, left arm counter-whipped back!
            return new BonePose(
                1.0F,
                lerp(p, 0.14F, 0.36F), lerp(p, -0.58F, 0.38F), lerp(p, -0.06F, 0.08F),
                lerp(p, -0.95F, -1.64F), lerp(p, -0.42F, 0.14F), lerp(p, 0.26F, -0.08F),
                lerp(p, -0.82F, 0.58F), lerp(p, 0.46F, -0.32F), lerp(p, -0.22F, -0.48F),
                lerp(p, 0.30F, 0.62F), lerp(p, 0.22F, 0.34F)
            );
        } else {
            float p = AnimationCurvePolicy.easeInOutCubic(clamp01((t - 5.0F) / 3.0F));
            return new BonePose(
                lerp(p, 1.0F, 0.52F),
                lerp(p, 0.36F, 0.04F), lerp(p, 0.38F, -0.14F), lerp(p, 0.08F, 0.0F),
                lerp(p, -1.64F, -0.36F), lerp(p, 0.14F, -0.16F), lerp(p, -0.08F, 0.12F),
                lerp(p, 0.58F, -0.22F), lerp(p, -0.32F, 0.18F), lerp(p, -0.48F, -0.12F),
                lerp(p, 0.62F, 0.0F), lerp(p, 0.34F, 0.0F)
            );
        }
    }

    private static BonePose solveZeroSlashRelease(float t) {
        if (t < 5.5F) {
            float p = AnimationCurvePolicy.easeOutExpo(t / 5.5F);
            // Full-torso iaido horizontal crescent release
            return new BonePose(
                1.0F,
                lerp(p, 0.18F, 0.26F), lerp(p, -0.62F, 0.88F), lerp(p, -0.08F, 0.12F),
                lerp(p, -1.42F, -1.18F), lerp(p, -0.58F, 0.96F), lerp(p, 0.68F, -0.88F),
                lerp(p, -0.95F, 0.38F), lerp(p, 0.52F, -0.42F), lerp(p, -0.22F, -0.46F),
                lerp(p, 0.36F, -0.42F), 0.24F
            );
        } else {
            float p = AnimationCurvePolicy.easeInOutCubic(clamp01((t - 5.5F) / 6.5F));
            return new BonePose(
                lerp(p, 1.0F, 0.52F),
                lerp(p, 0.26F, 0.04F), lerp(p, 0.88F, -0.14F), lerp(p, 0.12F, 0.0F),
                lerp(p, -1.18F, -0.36F), lerp(p, 0.96F, -0.16F), lerp(p, -0.88F, 0.12F),
                lerp(p, 0.38F, -0.22F), lerp(p, -0.42F, 0.18F), lerp(p, -0.46F, -0.12F),
                lerp(p, -0.42F, 0.0F), lerp(p, 0.24F, 0.0F)
            );
        }
    }

    private static BonePose solveMissingStep(float t) {
        if (t < 3.0F) {
            float p = AnimationCurvePolicy.easeOutExpo(t / 3.0F);
            // Low predatory coil before phase-blink
            return new BonePose(
                0.96F,
                0.38F * p, -0.42F * p, 0.0F,
                lerp(p, -0.28F, 0.52F), -0.24F * p, 0.42F * p,
                lerp(p, -0.58F, -1.05F), 0.48F * p, -0.24F * p,
                0.42F * p, 0.48F * p
            );
        } else if (t < 8.5F) {
            float p = AnimationCurvePolicy.easeOutExpo((t - 3.0F) / 5.5F);
            // Explosive scissor cross-backstab plunge behind target
            return new BonePose(
                1.0F,
                lerp(p, 0.38F, 0.44F), lerp(p, -0.42F, 0.64F), lerp(p, 0.0F, 0.10F),
                lerp(p, 0.52F, -1.58F), lerp(p, -0.24F, 0.54F), lerp(p, 0.42F, -0.52F),
                lerp(p, -1.05F, -1.42F), lerp(p, 0.48F, -0.44F), lerp(p, -0.24F, 0.48F),
                lerp(p, 0.42F, -0.48F), 0.36F
            );
        } else {
            float p = AnimationCurvePolicy.easeInOutCubic(clamp01((t - 8.5F) / 3.5F));
            return new BonePose(
                lerp(p, 1.0F, 0.58F),
                lerp(p, 0.44F, 0.10F), lerp(p, 0.64F, -0.18F), lerp(p, 0.10F, 0.0F),
                lerp(p, -1.58F, -0.28F), lerp(p, 0.54F, -0.18F), lerp(p, -0.52F, 0.24F),
                lerp(p, -1.42F, -0.58F), lerp(p, -0.44F, 0.34F), lerp(p, 0.48F, -0.16F),
                lerp(p, -0.48F, 0.0F), lerp(p, 0.36F, 0.08F)
            );
        }
    }

    private static BonePose solveAxeShatter(float t) {
        if (t < 4.5F) {
            float p = AnimationCurvePolicy.easeOutExpo(t / 4.5F);
            // Two-handed high overhead heave
            return new BonePose(
                0.98F,
                -0.22F * p, -0.28F * p, 0.0F,
                lerp(p, -0.54F, -2.62F), lerp(p, -0.22F, -0.24F), 0.22F * p,
                lerp(p, -0.46F, -2.48F), lerp(p, 0.32F, 0.38F), -0.22F * p,
                0.32F * p, 0.0F
            );
        } else if (t < 10.0F) {
            float p = AnimationCurvePolicy.easeOutExpo((t - 4.5F) / 5.5F);
            // Tectonic overhead earth-split slam
            return new BonePose(
                1.0F,
                lerp(p, -0.22F, 0.48F), lerp(p, -0.28F, 0.32F), 0.06F * p,
                lerp(p, -2.62F, -0.14F), lerp(p, -0.24F, 0.32F), lerp(p, 0.22F, -0.22F),
                lerp(p, -2.48F, -0.32F), lerp(p, 0.38F, 0.56F), lerp(p, -0.22F, 0.18F),
                0.50F * p, 0.44F * p
            );
        } else {
            float p = AnimationCurvePolicy.easeInOutCubic(clamp01((t - 10.0F) / 4.0F));
            return new BonePose(
                lerp(p, 1.0F, 0.62F),
                lerp(p, 0.48F, 0.05F), lerp(p, 0.32F, -0.16F), lerp(p, 0.06F, 0.02F),
                lerp(p, -0.14F, -0.54F), lerp(p, 0.32F, -0.22F), lerp(p, -0.22F, 0.16F),
                lerp(p, -0.32F, -0.46F), lerp(p, 0.56F, 0.32F), lerp(p, 0.18F, -0.14F),
                lerp(p, 0.50F, 0.0F), lerp(p, 0.44F, 0.0F)
            );
        }
    }

    private static BonePose solveRiftCut(float t) {
        return solveZeroSlashRelease(t * 1.15F);
    }

    private static BonePose solveArtifactCast(float t) {
        if (t < 5.0F) {
            float p = AnimationCurvePolicy.easeOutExpo(t / 5.0F);
            return new BonePose(
                0.90F,
                -0.08F * p, 0.18F * p, 0.0F,
                lerp(p, -0.68F, -1.68F), lerp(p, -0.12F, 0.22F), lerp(p, 0.10F, -0.16F),
                lerp(p, -0.26F, -0.92F), lerp(p, 0.22F, 0.62F), -0.14F * p,
                0.16F * p, 0.0F
            );
        } else {
            float p = AnimationCurvePolicy.easeInOutCubic(clamp01((t - 5.0F) / 6.0F));
            return new BonePose(
                lerp(p, 0.90F, 0.45F),
                lerp(p, -0.08F, -0.02F), lerp(p, 0.18F, 0.04F), 0.0F,
                lerp(p, -1.68F, -0.68F), lerp(p, 0.22F, -0.12F), lerp(p, -0.16F, 0.10F),
                lerp(p, -0.92F, -0.26F), lerp(p, 0.62F, 0.22F), lerp(p, -0.14F, -0.10F),
                lerp(p, 0.16F, 0.0F), 0.0F
            );
        }
    }

    private static BonePose solveSwordMelee(float swing, int combo) {
        float env = AnimationCurvePolicy.combatSwingEnvelope(swing);
        if (combo == 0) {
            // Forehand diagonal full-torso cleave
            return new BonePose(
                0.95F,
                0.18F * env, 0.68F * env, 0.08F * env,
                -0.65F - 0.95F * env, 0.72F * env, -0.58F * env,
                -0.30F + 0.42F * env, -0.25F * env, -0.32F * env,
                0.32F * env, 0.12F * Math.max(0.0F, env)
            );
        } else if (combo == 1) {
            // Rising reverse backhand sweep
            return new BonePose(
                0.95F,
                0.08F * env, -0.64F * env, -0.09F * env,
                -1.10F - 0.85F * env, -0.68F * env, 0.64F * env,
                -0.35F + 0.35F * env, 0.28F * env, -0.26F * env,
                -0.28F * env, 0.08F * Math.max(0.0F, env)
            );
        } else {
            // 3rd hit: center-line fencer piercing thrust!
            float pos = Math.max(0.0F, env);
            return new BonePose(
                0.96F,
                0.28F * pos, 0.32F * pos, 0.04F * pos,
                -0.45F - 1.18F * pos, 0.12F * pos, -0.08F * pos,
                -0.20F + 0.65F * pos, -0.30F * pos, -0.38F * pos,
                0.48F * pos, 0.20F * pos
            );
        }
    }

    private static BonePose solveGreatswordMelee(float swing, int alt) {
        float env = AnimationCurvePolicy.combatSwingEnvelope(swing);
        float dir = (alt == 0) ? 1.0F : -1.0F;
        return new BonePose(
            0.98F,
            0.26F * env, 0.74F * dir * env, 0.10F * dir * env,
            -1.15F - 0.88F * env, 0.68F * dir * env, -0.46F * dir * env,
            -1.22F - 0.74F * env, 0.62F + 0.42F * dir * env, -0.24F * env,
            0.38F * dir * env, 0.22F * Math.max(0.0F, env)
        );
    }

    private static BonePose solveDaggerMelee(float swing, int combo) {
        float env = AnimationCurvePolicy.combatSwingEnvelope(swing);
        float dir = (combo == 1) ? -1.0F : 1.0F;
        return new BonePose(
            0.94F,
            0.22F * Math.max(0.0F, env) + 0.10F, 0.52F * dir * env, 0.06F * dir * env,
            -0.55F - 1.05F * env, 0.56F * dir * env, -0.52F * dir * env,
            -0.78F - 0.42F * env, -0.36F * dir * env, 0.30F * dir * env,
            0.34F * env, 0.18F * Math.max(0.0F, env)
        );
    }

    private static BonePose solveAxeMelee(float swing, int alt) {
        float env = AnimationCurvePolicy.combatSwingEnvelope(swing);
        if (alt == 0) {
            return new BonePose(
                0.96F,
                0.32F * env, 0.46F * env, 0.08F * env,
                -1.35F + 1.05F * Math.max(0.0F, env) - 0.95F * Math.max(0.0F, -env), 0.42F * env, -0.32F * env,
                -1.10F + 0.72F * Math.max(0.0F, env), 0.48F * env, -0.18F * env,
                0.36F * env, 0.24F * Math.max(0.0F, env)
            );
        } else {
            return new BonePose(
                0.96F,
                0.18F * env, -0.62F * env, -0.08F * env,
                -0.88F - 0.78F * env, -0.58F * env, 0.54F * env,
                -0.72F + 0.36F * env, 0.36F * env, -0.22F * env,
                -0.30F * env, 0.14F * Math.max(0.0F, env)
            );
        }
    }

    private static float clamp01(float v) {
        return Math.max(0.0F, Math.min(1.0F, v));
    }

    private static float lerp(float t, float a, float b) {
        return a + (b - a) * clamp01(t);
    }
}
