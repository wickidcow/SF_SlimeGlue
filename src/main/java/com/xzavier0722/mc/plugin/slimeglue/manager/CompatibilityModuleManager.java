package com.xzavier0722.mc.plugin.slimeglue.manager;

import com.xzavier0722.mc.plugin.slimeglue.SlimeGlue;
import com.xzavier0722.mc.plugin.slimeglue.api.ACompatibilityModule;
import com.xzavier0722.mc.plugin.slimeglue.api.listener.IListener;
import com.xzavier0722.mc.plugin.slimeglue.api.listener.SubscriptionType;
import com.xzavier0722.mc.plugin.slimeglue.api.protection.IProtectionHandler;
import org.bukkit.plugin.Plugin;
import java.util.LinkedHashMap;
import java.util.concurrent.ConcurrentHashMap;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class CompatibilityModuleManager {

    private final Map<String, ACompatibilityModule> disabledModules;
    private final Map<String, ACompatibilityModule> enabledModules;

    private final Map<String, String> states = new LinkedHashMap<>();
    private final Map<String, String> faults = new ConcurrentHashMap<>();
    private volatile Set<IProtectionHandler> handlers = Set.of();
    private volatile boolean shopUnavailable;

    public void fault(String name, Throwable failure) {
        if (faults.putIfAbsent(name, failure.getClass().getSimpleName()) == null) {
            SlimeGlue.instance().getLogger().log(java.util.logging.Level.WARNING,
                    name + " integration error. Check /slimeglue doctor.", failure);
        }
    }

    public Map<String, String> states() { return Map.copyOf(states); }
    public Map<String, String> faults() { return Map.copyOf(faults); }
    public boolean shopUnavailable() { return shopUnavailable; }
    public boolean cargoUnavailable() { return shopUnavailable; }

    public void off(String name) { states.put(name, "off"); }

    public CompatibilityModuleManager() {
        disabledModules = new HashMap<>();
        enabledModules = new HashMap<>();
    }

    public void register(ACompatibilityModule module) {
        states.put(module.getCompatibilityPluginName(), "absent");
        disabledModules.put(module.getCompatibilityPluginName(), module);
    }

    public void load() {
        disabledModules.values().removeIf(this::load);
        refresh();
    }

    public void load(String pluginName) {
        ACompatibilityModule module = disabledModules.get(pluginName);
        if (module == null) {
            return;
        }

        if (load(module)) {
            disabledModules.remove(pluginName);
        }
        refresh();
    }

    public void unload(String pluginName) {
        ACompatibilityModule module = enabledModules.remove(pluginName);
        if (module == null) {
            return;
        }

        states.put(pluginName, "unavailable");
        refresh();
        module.disable();
        disabledModules.put(module.getCompatibilityPluginName(), module);
    }

    public Set<IListener> getListeners(String sfId) {
        Set<IListener> re = new HashSet<>();
        enabledModules.values().forEach(module -> module.getListeners().forEach(l -> {
            if (l.getSubscriptionType() == SubscriptionType.SUBSCRIBE_TYPE_ALL || l.getSubscribedId().contains(sfId)) {
                re.add(l);
            }
        }));
        return re;
    }

    public Set<IProtectionHandler> getProtectionHandlers() {
        return handlers;
    }

    private void refresh() {
        Set<IProtectionHandler> all = new HashSet<>();
        enabledModules.values().forEach(module -> all.addAll(module.getProtectionHandlers()));
        handlers = Set.copyOf(all);
        shopUnavailable = "unavailable".equals(states.get("QuickShop-Hikari"));
    }

    private boolean load(ACompatibilityModule module) {
        String name = module.getCompatibilityPluginName();
        Plugin plugin = SlimeGlue.instance().getServer().getPluginManager().getPlugin(name);

        if (plugin == null || !plugin.isEnabled()) {
            if (plugin != null) states.put(name, "unavailable");
            return false;
        }

        try {
            module.enable(plugin);
            enabledModules.put(name, module);
            states.put(name, "active");
            SlimeGlue.logger().i("Enabled compatibility module for " + name);
            return true;
        } catch (Exception | LinkageError e) {
            states.put(name, "unavailable");
            fault(name, e);
        }
        return false;
    }

}
