package me.rexsystems.rexMines.listener;

import me.rexsystems.rexMines.RexMines;
import me.rexsystems.rexMines.mine.Mine;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Counts mined blocks so a mine can reset once enough of it is gone.
 */
public final class MineListener implements Listener {

    private final RexMines plugin;

    public MineListener(RexMines plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        change(event.getBlock(), 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (plugin.settings().trackPlacedBlocks()) {
            change(event.getBlockPlaced(), -1L);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        explode(event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        explode(event.blockList());
    }

    private void explode(List<Block> blocks) {
        if (!plugin.settings().trackExplosions() || blocks.isEmpty()) {
            return;
        }
        Map<Mine, Long> counts = new HashMap<>();
        for (Block block : blocks) {
            if (block.getType().isAir()) {
                continue;
            }
            Mine mine = plugin.mines().at(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
            if (mine != null && !mine.resetting().get()) {
                counts.merge(mine, 1L, Long::sum);
            }
        }
        counts.forEach((mine, count) -> {
            mine.addMined(count);
            plugin.mines().checkPercent(mine);
        });
    }

    private void change(Block block, long amount) {
        Mine mine = plugin.mines().at(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        if (mine == null || mine.resetting().get()) {
            return;
        }
        mine.addMined(amount);
        if (amount > 0) {
            plugin.mines().checkPercent(mine);
        }
    }
}
