package com.xzavier0722.mc.plugin.slimeglue.module;

import java.util.Objects;

final class GuardPolicy {
    private GuardPolicy() {}

    static boolean samePlot(Object from, Object to) {
        return Objects.equals(from, to);
    }

    static boolean sameRegions(Object from, Object to, boolean denied) {
        return !denied && from.equals(to);
    }

    static int partnerX(boolean left, int facingZ) { return left ? -facingZ : facingZ; }
    static int partnerZ(boolean left, int facingX) { return left ? facingX : -facingX; }
}
