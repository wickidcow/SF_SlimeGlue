package com.xzavier0722.mc.plugin.slimeglue;

import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Called on the server thread at enable, next tick, then every 20 ticks. */
final class ProtectionRegistration {
    private static final int MAX_ATTEMPTS = 32;
    private final BooleanSupplier register;
    private final Logger logger;
    private int attempts;
    private boolean finished;

    ProtectionRegistration(BooleanSupplier register, Logger logger) {
        this.register = register;
        this.logger = logger;
    }

    boolean finished() { return finished; }

    /** Returns true when the caller should stop scheduling attempts. */
    boolean attempt() {
        if (finished) {
            return true;
        }
        attempts++;
        try {
            if (register.getAsBoolean()) {
                finished = true;
                logger.info("Protection module is registered!");
            } else if (attempts >= MAX_ATTEMPTS) {
                finished = true;
                logger.severe("SlimeGlue protection is inactive after " + attempts
                        + " attempts. Check Slimefun protection initialization and restart the server.");
            }
        } catch (RuntimeException | LinkageError failure) {
            // Registration may have partially completed. Do not risk a duplicate hook.
            finished = true;
            logger.log(Level.SEVERE, "Could not confirm SlimeGlue protection. Check Slimefun compatibility.", failure);
        }
        return finished;
    }
}
