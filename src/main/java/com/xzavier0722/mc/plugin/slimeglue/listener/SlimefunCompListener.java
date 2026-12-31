package com.xzavier0722.mc.plugin.slimeglue.listener;

import com.xzavier0722.mc.plugin.slimefuncomplib.event.cargo.CargoOperationEvent;
import com.xzavier0722.mc.plugin.slimeglue.SlimeGlue;
import com.xzavier0722.mc.plugin.slimeglue.api.protection.IBlockProtectionHandler;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class SlimefunCompListener implements Listener {

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCargoOperation(CargoOperationEvent e) {
        try {
            var manager = SlimeGlue.moduleManager();
            if (manager.cargoUnavailable()) {
                e.setCancelled(true);
                return;
            }
            var target = e.getTarget().getLocation();
            for (var each : manager.getProtectionHandlers()) {
                if (each instanceof IBlockProtectionHandler handler && !handler.canCargoAccessBlock(target)) {
                    e.setCancelled(true);
                    return;
                }
            }
        } catch (RuntimeException | LinkageError failure) {
            e.setCancelled(true);
            SlimeGlue.moduleManager().fault("Cargo", failure);
        }
    }
}
