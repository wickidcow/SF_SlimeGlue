package com.xzavier0722.mc.plugin.slimeglue.module;

public final class GuardPolicyTest {
    public static void main(String[] args) {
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
