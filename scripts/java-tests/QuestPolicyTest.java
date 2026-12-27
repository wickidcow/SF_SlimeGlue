package com.xzavier0722.mc.plugin.slimeglue.module;

import static com.xzavier0722.mc.plugin.slimeglue.module.QuestPolicy.Denial.*;

public final class QuestPolicyTest {
    public static void main(String[] args) {
        check(PICKUP.blocks("SLIMEFUN_ITEM"));
        check(!PICKUP.blocks("SLIMEFUN_CRAFT"));
        check(CRAFT.blocks("SLIMEFUN_ITEM"));
        check(CRAFT.blocks("SLIMEFUN_CRAFT"));
        for (String type : new String[]{"PICKUP", "CRAFT", "REBAR_ITEM", "FARMING", null}) {
            check(!PICKUP.blocks(type) && !CRAFT.blocks(type));
        }
        check(QuestPolicy.overflow("CARGO_OVERFLOW"));
        check(QuestPolicy.overflow("MULTIBLOCK_MACHINE_OVERFLOW"));
        check(!QuestPolicy.overflow("GOLD_PAN_USE"));
        check(!QuestPolicy.overflow("MISC"));
        check(QuestPolicy.inside(.85, -.2, .5));
        check(!QuestPolicy.inside(-2, .5, .2));
        check(!QuestPolicy.inside(.5, .2, 1.01));
    }
    private static void check(boolean value) {
        if (!value) throw new AssertionError();
    }
}
