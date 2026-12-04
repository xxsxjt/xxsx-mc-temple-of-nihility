package com.templenihility.ritual;

/**
 * Pure deterministic policy for the Zeroing Altar's 4-stage Stripping Ritual
 * ("四阶剥离仪式：失序 → 归寂 → 虚空 → 虚无").
 */
public final class AltarStrippingRitualPolicy {

    public static final double VOID_STAGE_STASIS_RADIUS = 6.0;
    public static final int VOID_STAGE_STASIS_REFRESH_TICKS = 24;
    public static final double QUIESCENCE_EXTINGUISH_RADIUS = 7.0;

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

    public static int totalDurationTicks() {
        return StrippingStage.DISORDER.durationTicks()
            + StrippingStage.QUIESCENCE.durationTicks()
            + StrippingStage.VOID_STASIS.durationTicks()
            + StrippingStage.NIHILITY.durationTicks();
    }
}
