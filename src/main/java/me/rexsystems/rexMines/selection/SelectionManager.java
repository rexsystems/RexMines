package me.rexsystems.rexMines.selection;

import me.rexsystems.rexMines.RexMines;
import me.rexsystems.rexMines.config.Settings;
import me.rexsystems.rexMines.mine.MineRegion;
import me.rexsystems.rexMines.util.Text;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SelectionManager {

    private final RexMines plugin;
    private final NamespacedKey wandKey;
    private final Map<UUID, Selection> selections = new ConcurrentHashMap<>();

    public SelectionManager(RexMines plugin) {
        this.plugin = plugin;
        this.wandKey = new NamespacedKey(plugin, "wand");
    }

    public Selection get(Player player) {
        return selections.computeIfAbsent(player.getUniqueId(), id -> new Selection());
    }

    public void clear(UUID player) {
        selections.remove(player);
    }

    public void setCorner(Player player, Block block, boolean first) {
        Selection selection = get(player);
        if (first) {
            selection.first(block);
        } else {
            selection.second(block);
        }
        Settings settings = plugin.settings();
        Selection.Corner corner = first ? selection.first() : selection.second();
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("position", first ? "1" : "2");
        placeholders.put("x", Integer.toString(corner.x()));
        placeholders.put("y", Integer.toString(corner.y()));
        placeholders.put("z", Integer.toString(corner.z()));
        MineRegion region = selection.toRegion();
        if (region != null) {
            placeholders.put("size", region.sizeX() + "x" + region.sizeY() + "x" + region.sizeZ());
            placeholders.put("volume", Long.toString(region.volume()));
            Text.send(player, settings.message("position-set-full"), placeholders);
        } else {
            Text.send(player, settings.message("position-set"), placeholders);
        }
    }

    public ItemStack wand() {
        Settings settings = plugin.settings();
        ItemStack item = new ItemStack(settings.wandMaterial());
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Text.item(settings.wandName(), Map.of()));
        meta.lore(Text.itemLines(settings.wandLore(), Map.of()));
        meta.addItemFlags(ItemFlag.values());
        meta.getPersistentDataContainer().set(wandKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public boolean isWand(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(wandKey, PersistentDataType.BYTE);
    }
}
