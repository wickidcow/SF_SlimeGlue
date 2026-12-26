package com.xzavier0722.mc.plugin.slimeglue.module;

import com.xzavier0722.mc.plugin.slimeglue.api.ACompatibilityModule;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Array;
import java.util.Objects;

/** Only compares a Cargo node with the attached inventory. No owner is supplied by Cargo. */
public final class CargoBoundary extends ACompatibilityModule {
    private final String name;
    private Check check;

    @FunctionalInterface
    private interface Check {
        boolean allows(Location node, Location target) throws ReflectiveOperationException;
    }

    public CargoBoundary(String name) {
        this.name = name;
    }

    @Override public String getCompatibilityPluginName() { return name; }
    @Override public void disable() { check = null; }

    @Override
    public void enable(Plugin plugin) throws ReflectiveOperationException {
        ClassLoader loader = plugin.getClass().getClassLoader();
        check = switch (name) {
            case "Towny" -> towny(loader);
            case "WorldGuard" -> worldGuard(loader);
            default -> throw new IllegalArgumentException(name);
        };
    }

    public boolean allows(Location node, Location target) throws ReflectiveOperationException {
        return node.getWorld() == target.getWorld() && check.allows(node, target);
    }

    // Resolve optional API signatures once. Never retain plot or region decisions.
    private static Check towny(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> api = loader.loadClass("com.palmergames.bukkit.towny.TownyAPI");
        Object towny = Objects.requireNonNull(api.getMethod("getInstance").invoke(null));
        var plot = api.getMethod("getTownBlock", Location.class);
        return (node, target) -> GuardPolicy.samePlot(plot.invoke(towny, node), plot.invoke(towny, target));
    }

    private static Check worldGuard(ClassLoader loader) throws ReflectiveOperationException {
        String root = "com.sk89q.worldguard.";
        Class<?> api = loader.loadClass(root + "WorldGuard");
        var platform = api.getMethod("getPlatform");
        var container = platform.getReturnType().getMethod("getRegionContainer");
        var create = container.getReturnType().getMethod("createQuery");
        Object query = Objects.requireNonNull(create.invoke(container.invoke(
                platform.invoke(api.getMethod("getInstance").invoke(null)))));
        var adapt = loader.loadClass("com.sk89q.worldedit.bukkit.BukkitAdapter").getMethod("adapt", Location.class);
        var applicable = create.getReturnType().getMethod("getApplicableRegions", adapt.getReturnType());
        Class<?> set = applicable.getReturnType();
        var regions = set.getMethod("getRegions");
        var virtual = set.getMethod("isVirtual");
        Class<?> flag = loader.loadClass(root + "protection.flags.StateFlag");
        Object flags = Array.newInstance(flag, 1);
        Array.set(flags, 0, loader.loadClass(root + "protection.flags.Flags").getField("CHEST_ACCESS").get(null));
        var state = set.getMethod("queryState", loader.loadClass(root + "protection.association.RegionAssociable"),
                flags.getClass());
        Object deny = state.getReturnType().getField("DENY").get(null);
        return (node, target) -> {
            Object from = applicable.invoke(query, adapt.invoke(null, node));
            Object to = applicable.invoke(query, adapt.invoke(null, target));
            // Virtual results include failed region loads as well as worlds with regions disabled.
            if ((boolean) virtual.invoke(from) || (boolean) virtual.invoke(to)) {
                return from.getClass().getSimpleName().equals("PermissiveRegionSet")
                        && to.getClass() == from.getClass();
            }
            return GuardPolicy.sameRegions(regions.invoke(from), regions.invoke(to),
                    state.invoke(to, null, flags) == deny || state.invoke(from, null, flags) == deny);
        };
    }
}
