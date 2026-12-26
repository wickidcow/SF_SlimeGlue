package com.xzavier0722.mc.plugin.slimeglue.module;

/** Legacy schedules the actual placement two ticks after the cancellable request. */
final class PlacementWindow {
    private final int requested;
    private boolean confirmed;

    PlacementWindow(int requested) {
        this.requested = requested;
    }

    enum Action { WAIT, MARK, REMOVE, MARK_AND_REMOVE }

    Action observe(int tick, boolean empty, boolean matches) {
        int age = tick - requested;
        if (age < 2) return empty ? Action.WAIT : Action.REMOVE;
        if (!matches || age > 6) return Action.REMOVE;
        if (!confirmed) {
            if (age != 2) return Action.REMOVE;
            confirmed = true;
            return Action.MARK;
        }
        // Valhalla 1.14.3 flushes previous player breaks every five ticks.
        // Reassert once if the replacement survived that cleanup interval.
        return age == 6 ? Action.MARK_AND_REMOVE : Action.WAIT;
    }

    boolean canBreak(int tick) {
        int age = tick - requested;
        return age == 2 || (confirmed && age > 2 && age <= 6);
    }
}
