package com.templenihility.ritual;

/**
 * Pure deterministic policy for the Zeroing Altar's 4-stage Stripping Ritual
 * ("四阶剥离仪式：失序 → 归寂 → 虚空 → 虚无").
 */
public final class AltarStrippingRitualPolicy {

    public static final double VOID_STAGE_STASIS_RADIUS = 6.0;
    public static final int VOID_STAGE_STASIS_REFRESH_TICKS = 24;
    public static final double QUIESCENCE_EXTINGUISH_RADIUS = 7.0;
    public static final int ZERO_STATE_IMPRINT_ALTAR_TIER = 3;
    public static final int ZERO_STATE_IMPRINT_ENERGY_COST = 60;

    public enum StrippingTarget {
        ZERO_PENDULUM(0, 0, 0),
        ZERO_STATE_IMPRINT(1, ZERO_STATE_IMPRINT_ALTAR_TIER, ZERO_STATE_IMPRINT_ENERGY_COST);

        private final int index;
        private final int requiredAltarTier;
        private final int energyCost;

        StrippingTarget(int index, int requiredAltarTier, int energyCost) {
            this.index = index;
            this.requiredAltarTier = requiredAltarTier;
            this.energyCost = energyCost;
        }

        public int index() {
            return index;
        }

        public int requiredAltarTier() {
            return requiredAltarTier;
        }

        public int energyCost() {
            return energyCost;
        }

        public static StrippingTarget byIndex(int idx) {
            for (StrippingTarget target : values()) {
                if (target.index == idx) {
                    return target;
                }
            }
            return ZERO_PENDULUM;
        }
    }

    public static boolean canStartStripping(boolean idle, int altarTier, int playerPower,
                                            boolean instabuild, StrippingTarget target) {
        if (!idle || target == null) {
            return false;
        }
        if (altarTier < target.requiredAltarTier()) {
            return false;
        }
        return instabuild || playerPower >= target.energyCost();
    }

    public enum StrippingStage {
        IDLE(0, 0, "idle"),
        DISORDER(1, 40, "disorder"),
        QUIESCENCE(2, 40, "quiescence"),
        VOID_STASIS(3, 60, "void"),
        NIHILITY(4, 40, "nihility");

        private final int index;
        private final int durationTicks;
        private final String keySuffix;

        StrippingStage(int index, int durationTicks, String keySuffix) {
            this.index = index;
            this.durationTicks = durationTicks;
            this.keySuffix = keySuffix;
        }

        public int index() {
            return index;
        }

        public int durationTicks() {
            return durationTicks;
        }

        public String messageKey() {
            return "message.templenihility.stripping_stage_" + keySuffix;
        }

        public static StrippingStage byIndex(int idx) {
            for (StrippingStage stage : values()) {
                if (stage.index == idx) {
                    return stage;
                }
            }
            return IDLE;
        }
    }

    private AltarStrippingRitualPolicy() {
    }

    public static StrippingStage nextStage(StrippingStage current) {
        return switch (current) {
            case IDLE -> StrippingStage.DISORDER;
            case DISORDER -> StrippingStage.QUIESCENCE;
            case QUIESCENCE -> StrippingStage.VOID_STASIS;
            case VOID_STASIS -> StrippingStage.NIHILITY;
            case NIHILITY -> StrippingStage.IDLE;
        };
    }

    public static boolean isCompleteTransition(StrippingStage current, int stageElapsedTicks) {
        return current == StrippingStage.NIHILITY && stageElapsedTicks >= current.durationTicks();
    }

    public static boolean shouldAdvanceStage(StrippingStage current, int stageElapsedTicks) {
        return current != StrippingStage.IDLE && stageElapsedTicks >= current.durationTicks();
    }

    public static StrippingStage computeRollbackStage(StrippingStage current) {
        return switch (current) {
            case IDLE, DISORDER -> StrippingStage.IDLE;
            case QUIESCENCE -> StrippingStage.DISORDER;
            case VOID_STASIS -> StrippingStage.QUIESCENCE;
            case NIHILITY -> StrippingStage.VOID_STASIS;
        };
    }

    /**
     * Synchronized 3D spatial refraction dome radius for each stripping stage:
     * expands from Matter (3.2m) -> Heat (5.0m) -> Void Stasis (6.8m), then implodes
     * inward into a 4.2m obsidian vacuum singularity during Pure Nihility.
     */
    public static double domeRadiusForStage(StrippingStage stage) {
        return switch (stage) {
            case DISORDER -> 3.2;
            case QUIESCENCE -> 5.0;
            case VOID_STASIS -> 6.8;
            case NIHILITY -> 4.2;
            case IDLE -> 0.0;
        };
    }

    /**
     * Spatial distortion shell kind for each stripping stage (matches SpatialDistortionPolicy constants):
     * 2 = KIND_RITUAL alabaster shell, 0 = KIND_ANCHOR refractive quartz stasis, 3 = KIND_COLLAPSE obsidian vacuum.
     */
    public static byte domeKindForStage(StrippingStage stage) {
        return switch (stage) {
            case DISORDER, QUIESCENCE -> (byte) 2;
            case VOID_STASIS -> (byte) 0;
            case NIHILITY -> (byte) 3;
            case IDLE -> (byte) -1;
        };
    }

    public static int totalDurationTicks() {
        return StrippingStage.DISORDER.durationTicks()
            + StrippingStage.QUIESCENCE.durationTicks()
            + StrippingStage.VOID_STASIS.durationTicks()
            + StrippingStage.NIHILITY.durationTicks();
    }
}
