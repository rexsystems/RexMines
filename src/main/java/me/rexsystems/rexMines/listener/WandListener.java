package me.rexsystems.rexMines.listener;

import me.rexsystems.rexMines.RexMines;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

public final class WandListener implements Listener {

    private final RexMines plugin;

    public WandListener(RexMines plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        if (!plugin.selections().isWand(event.getItem()) || !player.hasPermission("rexmines.admin")) {
            return;
        }
        Block block = event.getClickedBlock();
        Action action = event.getAction();
        if (block == null || (action != Action.LEFT_CLICK_BLOCK && action != Action.RIGHT_CLICK_BLOCK)) {
            return;
        }
        event.setCancelled(true);
        plugin.selections().setCorner(player, block, action == Action.LEFT_CLICK_BLOCK);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.selections().clear(event.getPlayer().getUniqueId());
    }
}
