package com.xzavier0722.mc.plugin.slimeglue.module;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import com.xzavier0722.mc.plugin.slimeglue.SlimeGlue;
import com.xzavier0722.mc.plugin.slimeglue.api.ACompatibilityModule;
import io.github.thebusybiscuit.slimefun4.api.events.MultiBlockCraftEvent;
import io.github.thebusybiscuit.slimefun4.api.events.MultiBlockInteractEvent;
import io.github.thebusybiscuit.slimefun4.api.events.SlimefunItemSpawnEvent;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.implementation.items.blocks.OutputChest;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Dispenser;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** ODQ 3.0.16 dispatches cancellable progress synchronously from MONITOR.
 * Bracket that callback without changing pickup, crafting or inventory events. */
public final class ODailyQuestsModule extends ACompatibilityModule implements Listener {
    private record Context(Event source, Player player, QuestPolicy.Denial denial) {}
    private final ArrayDeque<Context> contexts = new ArrayDeque<>();
    private final Map<UUID, Block> tables = new HashMap<>();
    private final NamespacedKey automated = new NamespacedKey(SlimeGlue.instance(), "automated_pickup");
    private Location origin;
    private ItemStack expected;

    @Override public String getCompatibilityPluginName() { return "ODailyQuests"; }

    @Override
    public void enable(Plugin plugin) throws ReflectiveOperationException {
        var type = plugin.getClass().getClassLoader()
                .loadClass("com.ordwen.odailyquests.api.events.QuestProgressEvent").asSubclass(Event.class);
        type.asSubclass(Cancellable.class);
        Method player = type.getMethod("getPlayer");
        Method quest = type.getMethod("getQuest");
        Method kind = quest.getReturnType().getMethod("getQuestType");
        var pm = Bukkit.getPluginManager();
        pm.registerEvent(type, this, EventPriority.LOWEST, (listener, event) -> {
            if (!type.isInstance(event) || event.isAsynchronous() || contexts.isEmpty()) return;
            Context context = contexts.peek();
            if (context.denial == null) return;
            try {
                if (context.player == player.invoke(event)
                        && context.denial.blocks((String) kind.invoke(quest.invoke(event)))) {
                    ((Cancellable) event).setCancelled(true);
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
                SlimeGlue.moduleManager().fault(getCompatibilityPluginName(), ex);
            }
        }, SlimeGlue.instance(), true);
        pm.registerEvents(this, SlimeGlue.instance());
    }

    @Override public void disable() {
        HandlerList.unregisterAll(this);
        reset();
    }

    private void reset() {
        if (!contexts.isEmpty()) contexts.clear();
        if (!tables.isEmpty()) tables.clear();
        expected = null;
        origin = null;
    }

    @EventHandler public void endTick(ServerTickEndEvent event) { reset(); }

    // The spawn follows the source event synchronously. Match one stack at
    // the expected location and keep provenance only on the ground entity.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void overflow(SlimefunItemSpawnEvent event) {
        if (!QuestPolicy.overflow(event.getItemSpawnReason().name())
                || SlimefunItem.getByItem(event.getItemStack()) == null) return;
        origin = event.getLocation().clone();
        expected = event.getItemStack();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void dispense(BlockDispenseEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.DROPPER && block.getType() != Material.DISPENSER) return;
        if (!(block.getBlockData() instanceof Directional direction)) return;
        if (SlimefunItem.getByItem(event.getItem()) == null) return;
        origin = block.getLocation().add(.5, .5, .5).add(direction.getFacing().getDirection().multiply(.7));
        expected = event.getItem();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void spawned(ItemSpawnEvent event) {
        if (origin == null) return;
        Location at = event.getLocation();
        if (at.getWorld() != origin.getWorld() || !QuestPolicy.inside(at.getX() - origin.getX(),
                at.getY() - origin.getY(), at.getZ() - origin.getZ())
                || !expected.isSimilar(event.getEntity().getItemStack())) return;
        tag(event.getEntity());
        origin = null;
        expected = null;
    }

    private void tag(Item item) {
        item.getPersistentDataContainer().set(automated, PersistentDataType.BYTE, (byte) 1);
    }

    private boolean recycled(Item item) {
        return item.getThrower() != null || item.getPersistentDataContainer().has(automated, PersistentDataType.BYTE);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void merge(ItemMergeEvent event) {
        if (recycled(event.getEntity()) && SlimefunItem.getByItem(event.getEntity().getItemStack()) != null) {
            tag(event.getTarget());
        }
    }

    private void begin(Event event, Player player, QuestPolicy.Denial denial) {
        if (denial != null || !contexts.isEmpty()) contexts.push(new Context(event, player, denial));
    }

    private void finish(Event event) {
        if (!contexts.isEmpty() && contexts.peek().source == event) contexts.pop();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void pickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player) {
            begin(event, player, recycled(event.getItem()) ? QuestPolicy.Denial.PICKUP : null);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void afterPickup(EntityPickupItemEvent event) { finish(event); }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void craft(CraftItemEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            begin(event, player, event.getAction() == InventoryAction.NOTHING ? QuestPolicy.Denial.CRAFT : null);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void afterCraft(CraftItemEvent event) { finish(event); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void interaction(MultiBlockInteractEvent event) {
        tables.put(event.getPlayer().getUniqueId(), event.getClickedBlock());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void multiblock(MultiBlockCraftEvent event) {
        Player player = event.getPlayer();
        Block clicked = tables.remove(player.getUniqueId());
        ItemStack output = event.getOutput();
        SlimefunItem item = SlimefunItem.getByItem(output);
        boolean denied = item != null && (!item.canUse(player, false) || fullTable(event, clicked, output));
        begin(event, player, denied ? QuestPolicy.Denial.CRAFT : null);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void afterMultiblock(MultiBlockCraftEvent event) { finish(event); }

    // Legacy fires before checking output capacity. Only reject provably
    // full grids, allowing for consumed recipe cells and an output chest.
    private boolean fullTable(MultiBlockCraftEvent event, Block clicked, ItemStack output) {
        if (clicked == null || !"ENHANCED_CRAFTING_TABLE".equals(event.getMachine().getId())) return false;
        Block base = clicked.getRelative(BlockFace.DOWN);
        ItemStack[] input = event.getInput();
        if (input.length != 9 || !(base.getState(false) instanceof Dispenser dispenser)) return false;
        ItemStack[] grid = dispenser.getInventory().getContents();
        for (int i = 0; i < 9; i++) {
            ItemStack cell = grid[i];
            if (cell == null || cell.getType().isAir() || input[i] == null
                    || cell.getAmount() <= input[i].getAmount() || cell.isSimilar(output)) return false;
        }
        return OutputChest.findOutputChestFor(base, output).isEmpty();
    }
}
