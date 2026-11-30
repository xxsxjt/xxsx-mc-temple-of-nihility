package com.templenihility.entity;

/** Pure detection policy; callers supply each guard's individual line of sight. */
public final class ContainerGuardPolicy {
    public static double detectionRadius(boolean isVault, boolean isBreaking, boolean sneaking,
                                         boolean hasHiddenPhase, boolean hasFullPhase,
                                         boolean hasLineOfSight) {
        if (hasFullPhase) {
            return isVault ? (hasLineOfSight ? 16.0 : 10.0) : 0.0;
        }
        if (hasHiddenPhase) {
            if (isVault) return hasLineOfSight ? 12.0 : 6.0;
            if (isBreaking) return hasLineOfSight ? 10.0 : 5.0;
            return hasLineOfSight ? 5.0 : 0.0;
        }
        if (sneaking) {
            if (isVault) return hasLineOfSight ? 18.0 : 12.0;
            if (isBreaking) return hasLineOfSight ? 16.0 : 9.0;
            return hasLineOfSight ? 11.0 : 5.5;
        }
        return isVault || isBreaking ? (hasLineOfSight ? 24.0 : 16.0)
            : (hasLineOfSight ? 20.0 : 12.0);
    }

    public static boolean shouldAlert(double distanceSq, double radius) {
        return Double.isFinite(distanceSq) && Double.isFinite(radius)
            && distanceSq >= 0.0 && radius > 0.0 && distanceSq <= radius * radius;
    }

    private ContainerGuardPolicy() {
    }
}
