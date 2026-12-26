package com.xzavier0722.mc.plugin.slimeglue.module;

import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Chest;

/** Returns the other half of a double chest without loading a neighbouring chunk. */
public final class ContainerBlocks {
    private ContainerBlocks() {}

    // Unloaded neighbours are expected at chunk borders. Avoid allocating exceptions per Cargo tick.
    public static final class Unavailable extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private Unavailable() { super(null, null, false, false); }
    }
    private static final Unavailable UNAVAILABLE = new Unavailable();

    public static Location partner(Location location) {
        var world = location.getWorld();
        if (world == null || !world.isChunkLoaded(location.getBlockX() >> 4, location.getBlockZ() >> 4)) {
            throw UNAVAILABLE;
        }
        var block = location.getBlock();
        if (block.getType() != org.bukkit.Material.CHEST && block.getType() != org.bukkit.Material.TRAPPED_CHEST) {
            return null;
        }
        if (!(block.getBlockData() instanceof Chest chest) || chest.getType() == Chest.Type.SINGLE) {
            return null;
        }
        BlockFace facing = chest.getFacing();
        boolean left = chest.getType() == Chest.Type.LEFT;
        Location other = location.clone().add(GuardPolicy.partnerX(left, facing.getModZ()), 0,
                GuardPolicy.partnerZ(left, facing.getModX()));
        if (!world.isChunkLoaded(other.getBlockX() >> 4, other.getBlockZ() >> 4)) {
            throw UNAVAILABLE;
        }
        var adjacent = other.getBlock();
        if (adjacent.getType() != block.getType() || !(adjacent.getBlockData() instanceof Chest half)
                || half.getFacing() != facing || half.getType() == Chest.Type.SINGLE || half.getType() == chest.getType()) {
            throw UNAVAILABLE;
        }
        return other;
    }
}
