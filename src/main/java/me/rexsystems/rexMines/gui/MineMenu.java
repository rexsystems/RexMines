package me.rexsystems.rexMines.gui;

import me.rexsystems.rexMines.RexMines;
import me.rexsystems.rexMines.config.Settings;
import me.rexsystems.rexMines.mine.Composition;
import me.rexsystems.rexMines.mine.Mine;
import me.rexsystems.rexMines.mine.ResetReason;
import me.rexsystems.rexMines.util.Text;
import me.rexsystems.rexMines.util.TimeFormat;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Editor for one mine: blocks and chances, timer, percent and a reset button.
 */
public final class MineMenu implements InventoryHolder {

    static final int SIZE = 54;
    static final int BLOCK_SLOTS = 45;
    static final int INFO_SLOT = 45;
    static final int TIMER_SLOT = 47;
    static final int RESET_SLOT = 49;
    static final int PERCENT_SLOT = 51;
    static final int CLOSE_SLOT = 53;

    private final RexMines plugin;
    private final String mineName;
    private final Inventory inventory;
    private final Map<Integer, Material> blockSlots = new HashMap<>();

    private MineMenu(RexMines plugin, Mine mine) {
        this.plugin = plugin;
        this.mineName = mine.name();
        Map<String, String> placeholders = Map.of("mine", mine.displayName(), "id", mine.name());
        this.inventory = Bukkit.createInventory(this, SIZE, Text.parse(plugin.settings().gui("title"), placeholders));
    }

    public static void open(RexMines plugin, Player player, Mine mine) {
        MineMenu menu = new MineMenu(plugin, mine);
        menu.render();
        player.openInventory(menu.inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    Mine mine() {
        return plugin.mines().get(mineName);
    }

    void render() {
        Mine mine = mine();
        inventory.clear();
        blockSlots.clear();
        if (mine == null) {
            return;
        }
        Settings settings = plugin.settings();
        Composition composition = mine.composition();
        double total = composition.total();
        boolean normalize = settings.normalizeComposition();

        int slot = 0;
        for (Map.Entry<Material, Double> entry : composition.entries().entrySet()) {
            if (slot >= BLOCK_SLOTS) {
                break;
            }
            Material material = entry.getKey();
            double share = normalize && total > 0D ? entry.getValue() * 100D / total : entry.getValue();
            Map<String, String> placeholders = Map.of(
                    "block", pretty(material),
                    "percent", TimeFormat.percent(entry.getValue()),
                    "share", TimeFormat.percent(share)
            );
            inventory.setItem(slot, item(icon(material), settings.gui("block-name"), settings.guiList("block-lore"), placeholders));
            blockSlots.put(slot, material);
            slot++;
        }

        ItemStack filler = item(material(settings.gui("filler"), Material.GRAY_STAINED_GLASS_PANE), " ", List.of(), Map.of());
        for (int i = BLOCK_SLOTS; i < SIZE; i++) {
            inventory.setItem(i, filler);
        }

        Map<String, String> info = new HashMap<>();
        info.put("mine", mine.displayName());
        info.put("id", mine.name());
        info.put("total", TimeFormat.percent(total));
        info.put("blocks", Integer.toString(composition.size()));
        info.put("mined", TimeFormat.percent(mine.minedPercent()));
        info.put("resets", Long.toString(mine.totalResets()));
        info.put("volume", Long.toString(mine.region().volume()));
        info.put("mode", settings.gui(normalize ? "mode-scaled" : "mode-air"));
        info.put("interval", mine.resetInterval() > 0 ? TimeFormat.format(mine.resetInterval()) : settings.gui("off"));
        info.put("time", mine.resetInterval() > 0 ? TimeFormat.format(mine.secondsLeft().get()) : settings.gui("off"));
        info.put("reset-percent", mine.resetPercent() > 0D ? TimeFormat.percent(mine.resetPercent()) + "%" : settings.gui("off"));

        inventory.setItem(INFO_SLOT, item(Material.BOOK, settings.gui("info-name"), settings.guiList("info-lore"), info));
        inventory.setItem(TIMER_SLOT, item(Material.CLOCK, settings.gui("timer-name"), settings.guiList("timer-lore"), info));
        inventory.setItem(RESET_SLOT, item(Material.TNT, settings.gui("reset-name"), settings.guiList("reset-lore"), info));
        inventory.setItem(PERCENT_SLOT, item(Material.HOPPER, settings.gui("percent-name"), settings.guiList("percent-lore"), info));
        inventory.setItem(CLOSE_SLOT, item(Material.BARRIER, settings.gui("close-name"), List.of(), info));
    }

    void clickTop(Player player, int slot, ClickType click) {
        Mine mine = mine();
        if (mine == null) {
            player.closeInventory();
            return;
        }
        Material material = blockSlots.get(slot);
        if (material != null) {
            double current = mine.composition().percent(material);
            double next = switch (click) {
                case LEFT -> current + 1D;
                case RIGHT -> current - 1D;
                case SHIFT_LEFT -> current + 10D;
                case SHIFT_RIGHT -> 0D;
                default -> current;
            };
            if (next != current) {
                mine.composition(mine.composition().with(material, next));
                plugin.mines().save(mine);
                render();
            }
            return;
        }
        switch (slot) {
            case TIMER_SLOT -> {
                int step = click.isShiftClick() ? 300 : 30;
                int delta = click.isLeftClick() ? step : -step;
                mine.resetInterval(Math.max(0, mine.resetInterval() + delta));
                mine.restartTimer();
                plugin.mines().save(mine);
                render();
            }
            case PERCENT_SLOT -> {
                double step = click.isShiftClick() ? 25D : 5D;
                double delta = click.isLeftClick() ? step : -step;
                mine.resetPercent(mine.resetPercent() + delta);
                plugin.mines().save(mine);
                render();
            }
            case RESET_SLOT -> {
                plugin.commands().sendResult(player, mine, plugin.mines().reset(mine, ResetReason.COMMAND));
                render();
            }
            case CLOSE_SLOT -> player.closeInventory();
            default -> {
            }
        }
    }

    void clickBottom(Player player, ItemStack clicked) {
        Mine mine = mine();
        if (mine == null || clicked == null || clicked.getType().isAir()) {
            return;
        }
        Material material = clicked.getType();
        if (!material.isBlock()) {
            Text.send(player, plugin.settings().message("not-a-block"), Map.of("block", pretty(material)));
            return;
        }
        Composition composition = mine.composition();
        if (!composition.entries().containsKey(material) && composition.size() >= BLOCK_SLOTS) {
            Text.send(player, plugin.settings().message("menu-full"), Map.of());
            return;
        }
        double add = composition.entries().containsKey(material) ? 10D : Math.max(1D, Math.min(10D, 100D - composition.total()));
        mine.composition(composition.with(material, composition.percent(material) + add));
        plugin.mines().save(mine);
        render();
    }

    private static ItemStack item(Material material, String name, List<String> lore, Map<String, String> placeholders) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        meta.displayName(Text.item(name, placeholders));
        meta.lore(Text.itemLines(lore, placeholders));
        meta.addItemFlags(ItemFlag.values());
        item.setItemMeta(meta);
        return item;
    }

    private static Material icon(Material block) {
        if (block.isAir()) {
            return Material.STRUCTURE_VOID;
        }
        return block.isItem() ? block : Material.BARRIER;
    }

    private static Material material(String name, Material fallback) {
        Material material = name == null ? null : Material.matchMaterial(name);
        return material == null || !material.isItem() || material.isAir() ? fallback : material;
    }

    public static String pretty(Material material) {
        String[] words = material.name().toLowerCase(java.util.Locale.ROOT).split("_");
        StringBuilder out = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }
}
