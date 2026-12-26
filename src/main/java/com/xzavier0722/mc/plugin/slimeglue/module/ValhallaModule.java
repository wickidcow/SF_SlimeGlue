package com.xzavier0722.mc.plugin.slimeglue.module;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import com.xzavier0722.mc.plugin.slimeglue.SlimeGlue;
import com.xzavier0722.mc.plugin.slimeglue.api.ACompatibilityModule;
import io.github.thebusybiscuit.slimefun4.api.events.AndroidMineEvent;
import io.github.thebusybiscuit.slimefun4.api.events.BlockPlacerPlaceEvent;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.plugin.Plugin;

/** Apply Valhalla's own placement policy without editing items, XP or drops. */
public final class ValhallaModule extends ACompatibilityModule implements Listener {
    private record Pending(Material type, PlacementWindow window) {}
    private final Set<Block> mined = new HashSet<>();
    private final Map<Block, List<Pending>> pending = new HashMap<>();
    private Method isPlaced;
    private Method setPlaced;
    private Method blacklisted;

    @Override public String getCompatibilityPluginName() { return "ValhallaMMO"; }

    @Override
    public void enable(Plugin plugin) throws ReflectiveOperationException {
        Class<?> store = plugin.getClass().getClassLoader()
                .loadClass("me.athlaeos.valhallammo.utility.BlockStore");
        isPlaced = store.getMethod("isPlaced", Block.class);
        setPlaced = store.getMethod("setPlaced", Block.class, boolean.class);
        blacklisted = plugin.getClass().getMethod("isWorldBlacklisted", String.class);
        Bukkit.getPluginManager().registerEvents(this, SlimeGlue.instance());
    }

    @Override
    public void disable() {
        HandlerList.unregisterAll(this);
        pending.clear();
        mined.clear();
        isPlaced = setPlaced = blacklisted = null;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRequest(BlockPlacerPlaceEvent event) {
        Block block = event.getBlock();
        if (!block.isEmpty() || excluded(block)) return;
        pending.computeIfAbsent(block, ignored -> new ArrayList<>(1))
                .add(new Pending(event.getItemStack().getType(), new PlacementWindow(Bukkit.getCurrentTick())));
    }

    private boolean excluded(Block block) {
        try {
            return Boolean.TRUE.equals(blacklisted.invoke(null, block.getWorld().getName()));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            SlimeGlue.moduleManager().fault(getCompatibilityPluginName(), failure);
            return true;
        }
    }

    // A Miner Android removes blocks without a player break event. Only clear
    // an existing marker if the target actually became air by the end of the tick.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMine(AndroidMineEvent event) {
        if (!excluded(event.getBlock())) mined.add(event.getBlock());
    }

    private static boolean loaded(Block block) {
        return block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4);
    }

    @EventHandler
    public void onTickEnd(ServerTickEndEvent event) {
        if (!mined.isEmpty()) {
            for (Block block : mined) {
                if (loaded(block) && block.isEmpty()) mark(block, false);
            }
            mined.clear();
        }
        if (pending.isEmpty()) return;
        int tick = Bukkit.getCurrentTick();
        var iterator = pending.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            Block block = entry.getKey();
            if (!loaded(block)) {
                iterator.remove();
                continue;
            }
            Material type = block.getType();
            var requests = entry.getValue();
            for (int i = requests.size() - 1; i >= 0; i--) {
                Pending request = requests.get(i);
                var action = request.window.observe(tick, type.isAir(), type == request.type);
                if (action == PlacementWindow.Action.MARK || action == PlacementWindow.Action.MARK_AND_REMOVE) {
                    mark(block, true);
                }
                if (action == PlacementWindow.Action.REMOVE || action == PlacementWindow.Action.MARK_AND_REMOVE) {
                    requests.remove(i);
                }
            }
            if (requests.isEmpty()) iterator.remove();
        }
    }

    // Cover a player breaking the block before the tick-end callback.
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (pending.isEmpty()) return;
        Block block = event.getBlock();
        for (Pending request : pending.getOrDefault(block, List.of())) {
            if (request.window.canBreak(Bukkit.getCurrentTick()) && block.getType() == request.type) {
                mark(block, true);
                break;
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onForm(BlockFormEvent event) {
        pending.remove(event.getBlock());
    }

    private void mark(Block block, boolean placed) {
        try {
            if (placed || Boolean.TRUE.equals(isPlaced.invoke(null, block))) {
                setPlaced.invoke(null, block, placed);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            SlimeGlue.moduleManager().fault(getCompatibilityPluginName(), failure);
        }
    }
}
