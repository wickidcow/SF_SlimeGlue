package com.xzavier0722.mc.plugin.slimeglue.module;

import com.xzavier0722.mc.plugin.slimeglue.SlimeGlue;
import com.xzavier0722.mc.plugin.slimeglue.api.ACompatibilityModule;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.function.Function;

public final class ShopGuiModule extends ACompatibilityModule implements Listener {
    @Override public String getCompatibilityPluginName() { return "ShopGUIPlus"; }
    @Override public void disable() { HandlerList.unregisterAll(this); }

    @Override
    public void enable(Plugin plugin) throws ReflectiveOperationException {
        var type = plugin.getClass().getClassLoader()
                .loadClass("net.brcdev.shopgui.event.ShopPreTransactionEvent").asSubclass(Event.class);
        if (!Cancellable.class.isAssignableFrom(type)) throw new IllegalStateException("No cancellation API");
        var action = type.getMethod("getShopAction");
        var player = type.getMethod("getPlayer");
        var entry = type.getMethod("getShopItem");
        var item = entry.getReturnType().getMethod("getItem");
        var glue = SlimeGlue.instance();
        glue.getServer().getPluginManager().registerEvent(type, this, EventPriority.HIGHEST, (listener, event) -> {
            if (!type.isInstance(event)) return;
            Cancellable sale = (Cancellable) event;
            try {
                String mode = ((Enum<?>) action.invoke(event)).name();
                if (!mode.equals("SELL") && !mode.equals("SELL_ALL")) return;
                if (event.isAsynchronous()) throw new IllegalStateException("Asynchronous sale");
                Player seller = (Player) player.invoke(event);
                ItemStack template = (ItemStack) item.invoke(entry.invoke(event));
                if (template == null || template.getType().isAir()) throw new IllegalStateException("Missing sale item");
                if (blocked(mode.equals("SELL_ALL"), template, seller.getInventory().getStorageContents(),
                        stack -> Slimefun.getItemDataService().getItemData(stack).orElse(null))) {
                    sale.setCancelled(true);
                    seller.sendMessage("SlimeGlue blocked this sale. Separate matching Slimefun items and avoid sell-all.");
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
                sale.setCancelled(true);
                SlimeGlue.moduleManager().fault(getCompatibilityPluginName(), failure);
            }
        }, glue, true);
    }

    // ShopGUI+ supplies no list of slots to debit. Never guess which matching stack it will take.
    static boolean blocked(boolean bulk, ItemStack template, ItemStack[] storage, Function<ItemStack, String> id) {
        String expected = id.apply(template);
        if (bulk && expected != null) return true;
        for (ItemStack stack : storage) {
            if (stack == null || stack.getType() != template.getType()) continue;
            String actual = id.apply(stack);
            if (expected == null && actual == null) continue;
            if (GuardPolicy.rejectSale(bulk, expected, actual, template.isSimilar(stack))) return true;
        }
        return false;
    }
}
