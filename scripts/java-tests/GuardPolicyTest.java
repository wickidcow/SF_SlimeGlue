package com.xzavier0722.mc.plugin.slimeglue.module;

import java.util.Set;

public final class GuardPolicyTest {
    public static void main(String[] args) {
        check(GuardPolicy.samePlot(null, null));
        check(GuardPolicy.samePlot("plot", "plot"));
        check(!GuardPolicy.samePlot(null, "plot"));
        check(!GuardPolicy.samePlot("plot", null));
        check(!GuardPolicy.samePlot("one", "two"));
        check(GuardPolicy.sameRegions(Set.of("a", "b"), Set.of("b", "a"), false));
        check(!GuardPolicy.sameRegions(Set.of("a"), Set.of("a", "b"), false));
        check(!GuardPolicy.sameRegions(Set.of("a"), Set.of("a"), true));
        for (boolean bulk : new boolean[]{false, true}) {
            check(!GuardPolicy.rejectSale(bulk, null, null, false));
            check(GuardPolicy.rejectSale(bulk, null, "SF", true));
            check(GuardPolicy.rejectSale(bulk, "SF", null, true));
            check(GuardPolicy.rejectSale(bulk, "SF", "OTHER", true));
            check(GuardPolicy.rejectSale(bulk, "SF", "SF", false));
            check(GuardPolicy.rejectSale(bulk, "SF", "SF", true) == bulk);
        }
        int[][] sides = {{0,-1,1,0},{1,0,0,1},{0,1,-1,0},{-1,0,0,-1}};
        for (int[] side : sides) {
            check(GuardPolicy.partnerX(true, side[1]) == side[2]);
            check(GuardPolicy.partnerZ(true, side[0]) == side[3]);
            check(GuardPolicy.partnerX(false, side[1]) == -side[2]);
            check(GuardPolicy.partnerZ(false, side[0]) == -side[3]);
        }
    }

    private static void check(boolean condition) {
        if (!condition) throw new AssertionError();
    }
}
