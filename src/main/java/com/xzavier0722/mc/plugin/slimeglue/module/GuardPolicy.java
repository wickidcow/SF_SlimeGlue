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

    static boolean rejectSale(boolean bulk, String expected, String actual, boolean similar) {
        if (expected == null && actual == null) return false;
        return bulk || expected == null || !expected.equals(actual) || !similar;
    }

    static int partnerX(boolean left, int facingZ) { return left ? -facingZ : facingZ; }
    static int partnerZ(boolean left, int facingX) { return left ? facingX : -facingX; }
}
