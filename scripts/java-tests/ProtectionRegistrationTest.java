package com.xzavier0722.mc.plugin.slimeglue;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public final class ProtectionRegistrationTest {
    public static void main(String[] args) {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        List<Level> logs = new ArrayList<>();
        logger.addHandler(new Handler() {
            public void publish(LogRecord record) { logs.add(record.getLevel()); }
            public void flush() {}
            public void close() {}
        });

        for (int ready : new int[] {1, 3, 32, 33}) {
            logs.clear();
            int[] calls = {0};
            ProtectionRegistration registration = new ProtectionRegistration(() -> ++calls[0] == ready, logger);
            int expected = Math.min(32, ready);
            for (int i = 1; i < expected; i++) {
                if (registration.attempt() || !logs.isEmpty()) throw new AssertionError("Premature result");
            }
            if (!registration.attempt() || !registration.attempt() || calls[0] != expected
                    || !logs.equals(List.of(ready <= 32 ? Level.INFO : Level.SEVERE))) {
                throw new AssertionError("Incorrect terminal state for " + ready);
            }
        }
        logs.clear();
        ProtectionRegistration broken = new ProtectionRegistration(() -> {
            throw new NoSuchMethodError("incompatible API");
        }, logger);
        if (!broken.attempt() || !broken.attempt() || !logs.equals(List.of(Level.SEVERE))) {
            throw new AssertionError("API error should be reported once");
        }
    }
}
