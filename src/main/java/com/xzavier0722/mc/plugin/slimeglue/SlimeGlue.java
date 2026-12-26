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

import javax.annotation.Nonnull;

public final class SlimeGlue extends JavaPlugin implements SlimefunAddon {

    private static SlimeGlue instance;
    private static GlueLogger logger;
    private static CompatibilityModuleManager moduleManager;

    @Override
    public void onEnable() {
        instance = this;
        logger = new GlueLogger(getLogger());
        logger.i("====SlimeGlue Start====");
        logger.i("✦ 🔗 Loading SlimeGlue... ✦ | Original SlimeGlue by Xzavier0722 | Maintained by wickidcow");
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
        }

        ProtectionRegistration registration = new ProtectionRegistration(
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
        // Plugin shutdown logic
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
        moduleManager().register(new KingdomsXModule());
        moduleManager().register(new MagicModule());
        moduleManager().register(new QuickShopModule());
        moduleManager().register(new QuickShopHikariModule());
        moduleManager().register(new LocketteProModule());
    }

    private boolean registerSfProtectionModule() {
        ProtectionManager pm = Slimefun.getProtectionManager();
        if (pm == null) {
            return false;
        }
        // Legacy can return without invoking the factory if the plugin is unavailable.
        GlueProtectionModule module = new GlueProtectionModule();
        pm.registerModule(getServer().getPluginManager(), getName(), plugin -> module);
        return module.isLoaded();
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
