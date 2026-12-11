package me.rexsystems.rexMines.mine;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public record SpawnPoint(String world, double x, double y, double z, float yaw, float pitch) {

    public static SpawnPoint of(Location location) {
        return new SpawnPoint(location.getWorld().getName(), location.getX(), location.getY(), location.getZ(),
                location.getYaw(), location.getPitch());
    }

    /**
     * The default place a player goes on reset: the middle of the mine's top surface.
     */
    public static SpawnPoint above(MineRegion region) {
        return new SpawnPoint(region.world(), region.centerX(), region.maxY() + 1D, region.centerZ(), 0F, 0F);
    }

    public Location toLocation() {
        World bukkitWorld = Bukkit.getWorld(world);
        if (bukkitWorld == null) {
            return null;
        }
        return new Location(bukkitWorld, x, y, z, yaw, pitch);
    }
}
