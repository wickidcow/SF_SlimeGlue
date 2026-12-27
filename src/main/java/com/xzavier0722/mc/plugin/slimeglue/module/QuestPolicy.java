package com.xzavier0722.mc.plugin.slimeglue.module;

final class QuestPolicy {
    private QuestPolicy() {}

    enum Denial {
        PICKUP, CRAFT;

        boolean blocks(String quest) {
            return "SLIMEFUN_ITEM".equals(quest) || (this == CRAFT && "SLIMEFUN_CRAFT".equals(quest));
        }
    }

    static boolean overflow(String reason) {
        return "CARGO_OVERFLOW".equals(reason) || "MULTIBLOCK_MACHINE_OVERFLOW".equals(reason);
    }

    static boolean inside(double dx, double dy, double dz) {
        return Math.abs(dx) <= 1 && Math.abs(dy) <= 1 && Math.abs(dz) <= 1;
    }
}
