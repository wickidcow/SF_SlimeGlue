package com.xzavier0722.mc.plugin.slimeglue.module;

import com.ghostchu.quickshop.api.QuickShopAPI;
import com.xzavier0722.mc.plugin.slimeglue.SlimeGlue;
import com.xzavier0722.mc.plugin.slimeglue.api.ACompatibilityModule;
import com.xzavier0722.mc.plugin.slimeglue.api.protection.IBlockProtectionHandler;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;

public class QuickShopHikariModule extends ACompatibilityModule {
    public QuickShopHikariModule() {
        addProtectionHandler(new IBlockProtectionHandler() {
            @Override public boolean canBreakBlock(OfflinePlayer player, Location location) {
                return allowed(player, location);
            }

            @Override public boolean canInteractBlock(OfflinePlayer player, Location location) {
                return allowed(player, location);
            }

            @Override public boolean canCargoAccessBlock(Location location) {
                return allowed(null, location);
            }
        });
    }

    private boolean allowed(OfflinePlayer player, Location location) {
        try {
            Location partner = ContainerBlocks.partner(location);
            return accessible(player, location) && (partner == null || accessible(player, partner));
        } catch (ContainerBlocks.Unavailable ignored) {
            return false;
        } catch (RuntimeException | LinkageError failure) {
            SlimeGlue.moduleManager().fault(getCompatibilityPluginName(), failure);
            return false;
        }
    }

    private static boolean accessible(OfflinePlayer player, Location location) {
        var shop = QuickShopAPI.getInstance().getShopManager().getShop(location);
        return shop == null || (player != null && player.getUniqueId().equals(shop.getOwner().getUniqueId()));
    }

    @Override public String getCompatibilityPluginName() { return "QuickShop-Hikari"; }
    @Override public void enable(Plugin plugin) {}
    @Override public void disable() {}
}
