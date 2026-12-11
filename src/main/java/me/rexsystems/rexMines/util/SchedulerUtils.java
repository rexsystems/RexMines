package me.rexsystems.rexMines.util;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.function.Consumer;

/**
 * Scheduling that works the same on Paper and Folia. Paper runs region and entity
 * tasks on the main thread, Folia runs them on the thread that owns the region.
 */
public final class SchedulerUtils {

    private SchedulerUtils() {
    }

    public static void runGlobal(Plugin plugin, Runnable task) {
        if (plugin == null || task == null || !plugin.isEnabled()) {
            return;
        }
        Bukkit.getGlobalRegionScheduler().run(plugin, scheduledTask -> task.run());
    }

    public static ScheduledTask repeatGlobal(Plugin plugin, Consumer<ScheduledTask> task, long delayTicks, long periodTicks) {
        return Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task, Math.max(1L, delayTicks), Math.max(1L, periodTicks));
    }

    public static void runAtChunk(Plugin plugin, World world, int chunkX, int chunkZ, Runnable task) {
        if (plugin == null || world == null || task == null || !plugin.isEnabled()) {
            return;
        }
        Bukkit.getRegionScheduler().run(plugin, world, chunkX, chunkZ, scheduledTask -> task.run());
    }

    public static void runForPlayer(Plugin plugin, Player player, Runnable task) {
        if (plugin == null || player == null || task == null || !plugin.isEnabled()) {
            return;
        }
        player.getScheduler().run(plugin, scheduledTask -> task.run(), null);
    }
}
