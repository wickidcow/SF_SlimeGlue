package com.xzavier0722.mc.plugin.slimeglue;

import com.xzavier0722.mc.plugin.slimefuncomplib.ICompatibleSlimefun;
import com.xzavier0722.mc.plugin.slimeglue.listener.BlockListener;
import com.xzavier0722.mc.plugin.slimeglue.listener.PluginListener;
import com.xzavier0722.mc.plugin.slimeglue.listener.SlimefunCompListener;
import com.xzavier0722.mc.plugin.slimeglue.listener.SlimefunListener;
import com.xzavier0722.mc.plugin.slimeglue.manager.CompatibilityModuleManager;
import com.xzavier0722.mc.plugin.slimeglue.module.KingdomsXModule;
import com.xzavier0722.mc.plugin.slimeglue.module.QuickShopHikariModule;
import com.xzavier0722.mc.plugin.slimeglue.module.LocketteProModule;
import com.xzavier0722.mc.plugin.slimeglue.module.MagicModule;
import com.xzavier0722.mc.plugin.slimeglue.module.QuickShopModule;
import com.xzavier0722.mc.plugin.slimeglue.slimefun.GlueProtectionModule;
import io.github.thebusybiscuit.slimefun4.api.SlimefunAddon;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.ProtectionManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import com.xzavier0722.mc.plugin.slimeglue.module.CargoBoundary;
import com.xzavier0722.mc.plugin.slimeglue.module.ShopGuiModule;
import com.xzavier0722.mc.plugin.slimeglue.api.ACompatibilityModule;
import java.util.List;

import javax.annotation.Nonnull;

public final class SlimeGlue extends JavaPlugin implements SlimefunAddon {

    private boolean cargo;
    private ProtectionManager registeredManager;
    private ProtectionRegistration registration;
    private static SlimeGlue instance;
    private static GlueLogger logger;
    private static CompatibilityModuleManager moduleManager;

    @Override
    public void onEnable() {
        instance = this;
        logger = new GlueLogger(getLogger());
        logger.i("====SlimeGlue Start====");
        logger.i("✦ 🔗 Loading SlimeGlue... ✦ | Original SlimeGlue by Xzavier0722 | Maintained by wickidcow");
        saveDefaultConfig();
        moduleManager = new CompatibilityModuleManager();

        logger.i("- Loading modules...");
        registerModules();
        moduleManager().load();

        logger.i("- Registering listeners...");
        getServer().getPluginManager().registerEvents(new PluginListener(), this);
        getServer().getPluginManager().registerEvents(new BlockListener(), this);
        getServer().getPluginManager().registerEvents(new SlimefunListener(), this);
        if (isCompSlimefun()) {
            logger.i("- Compatible Slimefun detected, enabling advanced features...");
            loadCompOnlyFeatures();
            cargo = true;
        }

        registration = new ProtectionRegistration(
                this::registerSfProtectionModule, getLogger());
        if (!registration.attempt()) {
            getServer().getScheduler().runTaskTimer(this, task -> {
                if (registration.attempt()) {
                    task.cancel();
                }
            }, 1L, 20L);
        }

        logger.i("- SlimeGlue Started!");
        logger.i("=======================");
    }

    @Override
    public void onDisable() {
        cargo = false;
        registeredManager = null;
    }

    @Nonnull
    @Override
    public JavaPlugin getJavaPlugin() {
        return this;
    }

    @Override
    public String getBugTrackerURL() {
        return "https://github.com/wickidcow/SF_SlimeGlue/issues";
    }

    public static SlimeGlue instance() {
        return instance;
    }

    public static GlueLogger logger() {
        return logger;
    }

    public static CompatibilityModuleManager moduleManager() {
        return moduleManager;
    }

    private void registerModules() {
        configure(new KingdomsXModule());
        configure(new MagicModule());
        configure(new QuickShopModule());
        configure(new QuickShopHikariModule());
        configure(new LocketteProModule());
        configure(new CargoBoundary("Towny"));
        configure(new CargoBoundary("WorldGuard"));
        configure(new ShopGuiModule());
    }

    private void configure(ACompatibilityModule module) {
        String name = module.getCompatibilityPluginName();
        if (getConfig().getBoolean("integrations." + name, true)) {
            moduleManager.register(module);
        } else {
            moduleManager.off(name);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("slimeglue.admin")) {
            sender.sendMessage("Permission required: slimeglue.admin");
            return true;
        }
        boolean doctor = args.length == 1 && "doctor".equalsIgnoreCase(args[0]);
        if (!doctor && (args.length > 1 || (args.length == 1 && !"status".equalsIgnoreCase(args[0])))) {
            return false;
        }
        boolean active = registeredManager != null && registeredManager == Slimefun.getProtectionManager();
        String state = active ? "registered" : registration.finished() ? "inactive" : "waiting";
        sender.sendMessage("SlimeGlue " + getDescription().getVersion() + " | Protection " + state
                + " | Cargo listener " + (cargo ? "active" : "unavailable"));
        var plugins = getServer().getPluginManager();
        var states = new java.util.TreeMap<>(moduleManager.states());
        for (var entry : states.entrySet()) {
            var plugin = plugins.getPlugin(entry.getKey());
            String details = plugin == null ? "" : " (" + plugin.getDescription().getVersion()
                    + (plugin.isEnabled() ? "" : ", disabled") + ")";
            sender.sendMessage(entry.getKey() + " - " + entry.getValue() + details);
        }
        if (doctor) {
            if (!active) sender.sendMessage("Check Legacy protection startup and restart after resolving errors.");
            if (!cargo) sender.sendMessage("Cargo guards require Slimefun Legacy compatibility events.");
            if (moduleManager.cargoUnavailable()) sender.sendMessage("Cargo paused. Restore unavailable guards and restart.");
            if (moduleManager.shopUnavailable()) sender.sendMessage("Hikari unavailable. Block break and interaction paused.");
            if ("unavailable".equals(states.get("ShopGUIPlus"))) sender.sendMessage("ShopGUI+ sales are unguarded. Check its event API.");
            moduleManager.faults().forEach((name, cause) -> sender.sendMessage(
                    name + " failed since startup (" + cause + "). Check the first warning in the server log."));
            sender.sendMessage("Read-only checks. No shop, inventory or permission tests performed.");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1 || !sender.hasPermission("slimeglue.admin")) return List.of();
        return List.of("status", "doctor").stream()
                .filter(s -> s.startsWith(args[0].toLowerCase(java.util.Locale.ROOT))).toList();
    }

    private boolean registerSfProtectionModule() {
        ProtectionManager pm = Slimefun.getProtectionManager();
        if (pm == null) {
            return false;
        }
        // Legacy can return without invoking the factory if the plugin is unavailable.
        GlueProtectionModule module = new GlueProtectionModule();
        pm.registerModule(getServer().getPluginManager(), getName(), plugin -> module);
        if (!module.isLoaded()) return false;
        registeredManager = pm;
        return true;
    }

    private boolean isCompSlimefun() {
        try {
            return ICompatibleSlimefun.class.isInstance(Slimefun.instance());
        } catch (Throwable _ignore) {
            return false;
        }
    }

    private void loadCompOnlyFeatures() {
        getServer().getPluginManager().registerEvents(new SlimefunCompListener(), this);
    }

}
