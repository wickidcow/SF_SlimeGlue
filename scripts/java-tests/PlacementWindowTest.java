package com.xzavier0722.mc.plugin.slimeglue.module;

import static com.xzavier0722.mc.plugin.slimeglue.module.PlacementWindow.Action.*;

public class PlacementWindowTest {
    public static void main(String[] args) {
        for (int start : new int[]{100, Integer.MAX_VALUE - 1}) {
            var ok = new PlacementWindow(start);
            check(!ok.canBreak(start + 1));
            check(ok.observe(start, true, false) == WAIT);
            check(ok.observe(start + 1, true, false) == WAIT);
            check(ok.canBreak(start + 2));
            check(ok.observe(start + 2, false, true) == MARK);
            check(ok.canBreak(start + 3));
            check(ok.observe(start + 4, false, true) == WAIT);
            check(ok.observe(start + 6, false, true) == MARK_AND_REMOVE);
            check(!ok.canBreak(start + 7));
            check(ok.observe(start + 7, false, true) == REMOVE);
            check(new PlacementWindow(start).observe(start + 1, false, true) == REMOVE);
            check(new PlacementWindow(start).observe(start + 2, true, false) == REMOVE);
            check(new PlacementWindow(start).observe(start + 2, false, false) == REMOVE);
            check(new PlacementWindow(start).observe(start + 3, false, true) == REMOVE);
            var removed = new PlacementWindow(start);
            check(removed.observe(start + 2, false, true) == MARK);
            check(removed.observe(start + 3, true, false) == REMOVE);
        }
    }

    private static void check(boolean condition) {
        if (!condition) throw new AssertionError();
    }
}
