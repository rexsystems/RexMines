package me.rexsystems.rexMines.command;

import me.rexsystems.rexMines.RexMines;
import me.rexsystems.rexMines.config.Settings;
import me.rexsystems.rexMines.gui.MineMenu;
import me.rexsystems.rexMines.mine.Composition;
import me.rexsystems.rexMines.mine.Mine;
import me.rexsystems.rexMines.mine.MineManager;
import me.rexsystems.rexMines.mine.MineRegion;
import me.rexsystems.rexMines.mine.ResetReason;
import me.rexsystems.rexMines.mine.ResetResult;
import me.rexsystems.rexMines.mine.SpawnPoint;
import me.rexsystems.rexMines.selection.Selection;
import me.rexsystems.rexMines.util.Text;
import me.rexsystems.rexMines.util.TimeFormat;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MinesCommand implements TabExecutor {

    private static final String ADMIN = "rexmines.admin";
    private static final String TELEPORT = "rexmines.tp";

    private static final List<String> ADMIN_SUBS = List.of(
            "help", "wand", "pos1", "pos2", "create", "redefine", "delete", "list", "info", "edit",
            "set", "remove", "timer", "percent", "setspawn", "displayname", "tp", "reset", "resetall", "reload");
    private static final List<String> MINE_ARG_SUBS = List.of(
            "redefine", "delete", "info", "edit", "set", "remove", "timer", "percent", "setspawn",
            "displayname", "tp", "reset");

    private final RexMines plugin;

    public MinesCommand(RexMines plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("tp")) {
            if (!sender.hasPermission(TELEPORT) && !sender.hasPermission(ADMIN)) {
                send(sender, "no-permission");
                return true;
            }
            teleport(sender, args);
            return true;
        }
        if (!sender.hasPermission(ADMIN)) {
            send(sender, "no-permission");
            return true;
        }
        switch (sub) {
            case "wand" -> wand(sender);
            case "pos1", "pos2" -> position(sender, sub.equals("pos1"));
            case "create" -> create(sender, args);
            case "redefine" -> redefine(sender, args);
            case "delete" -> delete(sender, args);
            case "list" -> list(sender);
            case "info" -> info(sender, args);
            case "edit" -> edit(sender, args);
            case "set" -> setBlock(sender, args);
            case "remove" -> removeBlock(sender, args);
            case "timer" -> timer(sender, args);
            case "percent" -> percent(sender, args);
            case "setspawn" -> setSpawn(sender, args);
            case "displayname" -> displayName(sender, args);
            case "reset" -> reset(sender, args);
            case "resetall" -> resetAll(sender);
            case "reload" -> reload(sender);
            default -> help(sender);
        }
        return true;
    }

    private void help(CommandSender sender) {
        Settings settings = plugin.settings();
        Text.send(sender, settings.message("help-header"), Map.of());
        for (String line : settings.messageList("help")) {
            Text.send(sender, line, Map.of());
        }
    }

    private void wand(CommandSender sender) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        Map<Integer, ?> leftover = player.getInventory().addItem(plugin.selections().wand());
        if (!leftover.isEmpty()) {
            send(player, "inventory-full");
            return;
        }
        send(player, "wand-given");
    }

    private void position(CommandSender sender, boolean first) {
        Player player = player(sender);
        if (player == null) {
            return;
        }
        plugin.selections().setCorner(player, player.getLocation().getBlock(), first);
    }

    private void create(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || !hasArgs(sender, args, 2, "usage-create")) {
            return;
        }
        String name = args[1].toLowerCase(Locale.ROOT);
        if (!MineManager.validName(name)) {
            send(sender, "invalid-name");
            return;
        }
        if (plugin.mines().get(name) != null) {
            send(sender, "mine-exists", Map.of("mine", name));
            return;
        }
        MineRegion region = selection(player);
        if (region == null) {
            return;
        }
        Mine mine = plugin.mines().create(name, region);
        send(sender, "mine-created", placeholders(mine));
    }

    private void redefine(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || !hasArgs(sender, args, 2, "usage-redefine")) {
            return;
        }
        Mine mine = mine(sender, args[1]);
        if (mine == null) {
            return;
        }
        if (mine.resetting().get()) {
            send(sender, "reset-running", placeholders(mine));
            return;
        }
        MineRegion region = selection(player);
        if (region == null) {
            return;
        }
        mine.region(region);
        mine.refilled(plugin.settings().normalizeComposition());
        plugin.mines().save(mine);
        send(sender, "mine-redefined", placeholders(mine));
    }

    private void delete(CommandSender sender, String[] args) {
        if (!hasArgs(sender, args, 2, "usage-delete")) {
            return;
        }
        Mine mine = mine(sender, args[1]);
        if (mine == null) {
            return;
        }
        plugin.mines().delete(mine);
        send(sender, "mine-deleted", placeholders(mine));
    }

    private void list(CommandSender sender) {
        List<Mine> mines = plugin.mines().sorted();
        if (mines.isEmpty()) {
            send(sender, "list-empty");
            return;
        }
        send(sender, "list-header", Map.of("count", Integer.toString(mines.size())));
        String entry = plugin.settings().message("list-entry");
        for (Mine mine : mines) {
            Text.send(sender, entry, placeholders(mine));
        }
    }

    private void info(CommandSender sender, String[] args) {
        if (!hasArgs(sender, args, 2, "usage-info")) {
            return;
        }
        Mine mine = mine(sender, args[1]);
        if (mine == null) {
            return;
        }
        Map<String, String> placeholders = placeholders(mine);
        for (String line : plugin.settings().messageList("info")) {
            Text.send(sender, line, placeholders);
        }
        Composition composition = mine.composition();
        if (composition.isEmpty()) {
            send(sender, "info-no-blocks", placeholders);
            return;
        }
        String blockLine = plugin.settings().message("info-block");
        for (Map.Entry<Material, Double> entry : composition.entries().entrySet()) {
            Text.send(sender, blockLine, Map.of(
                    "block", MineMenu.pretty(entry.getKey()),
                    "percent", TimeFormat.percent(entry.getValue())));
        }
    }

    private void edit(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || !hasArgs(sender, args, 2, "usage-edit")) {
            return;
        }
        Mine mine = mine(sender, args[1]);
        if (mine != null) {
            MineMenu.open(plugin, player, mine);
        }
    }

    private void setBlock(CommandSender sender, String[] args) {
        if (!hasArgs(sender, args, 4, "usage-set")) {
            return;
        }
        Mine mine = mine(sender, args[1]);
        if (mine == null) {
            return;
        }
        Material material = Material.matchMaterial(args[2]);
        if (material == null || !material.isBlock()) {
            send(sender, "not-a-block", Map.of("block", args[2]));
            return;
        }
        double percent = number(args[3]);
        if (Double.isNaN(percent) || percent < 0D || percent > 100D) {
            send(sender, "invalid-percent", Map.of("value", args[3]));
            return;
        }
        Composition composition = mine.composition();
        if (!composition.entries().containsKey(material) && percent > 0D && composition.size() >= 45) {
            send(sender, "menu-full");
            return;
        }
        mine.composition(composition.with(material, percent));
        plugin.mines().save(mine);
        Map<String, String> placeholders = placeholders(mine);
        placeholders.put("block", MineMenu.pretty(material));
        placeholders.put("percent", TimeFormat.percent(Math.min(100D, percent)));
        send(sender, percent > 0D ? "block-set" : "block-removed", placeholders);
    }

    private void removeBlock(CommandSender sender, String[] args) {
        if (!hasArgs(sender, args, 3, "usage-remove")) {
            return;
        }
        Mine mine = mine(sender, args[1]);
        if (mine == null) {
            return;
        }
        Material material = Material.matchMaterial(args[2]);
        if (material == null || !mine.composition().entries().containsKey(material)) {
            send(sender, "block-not-in-mine", Map.of("block", args[2], "mine", mine.displayName()));
            return;
        }
        mine.composition(mine.composition().without(material));
        plugin.mines().save(mine);
        Map<String, String> placeholders = placeholders(mine);
        placeholders.put("block", MineMenu.pretty(material));
        send(sender, "block-removed", placeholders);
    }

    private void timer(CommandSender sender, String[] args) {
        if (!hasArgs(sender, args, 3, "usage-timer")) {
            return;
        }
        Mine mine = mine(sender, args[1]);
        if (mine == null) {
            return;
        }
        int seconds = args[2].equalsIgnoreCase("off") ? 0 : TimeFormat.parse(args[2]);
        if (seconds < 0) {
            send(sender, "invalid-time", Map.of("value", args[2]));
            return;
        }
        mine.resetInterval(seconds);
        mine.restartTimer();
        plugin.mines().save(mine);
        send(sender, seconds > 0 ? "timer-set" : "timer-off", placeholders(mine));
    }

    private void percent(CommandSender sender, String[] args) {
        if (!hasArgs(sender, args, 3, "usage-percent")) {
            return;
        }
        Mine mine = mine(sender, args[1]);
        if (mine == null) {
            return;
        }
        double percent = args[2].equalsIgnoreCase("off") ? 0D : number(args[2]);
        if (Double.isNaN(percent) || percent < 0D || percent > 100D) {
            send(sender, "invalid-percent", Map.of("value", args[2]));
            return;
        }
        mine.resetPercent(percent);
        plugin.mines().save(mine);
        send(sender, percent > 0D ? "percent-set" : "percent-off", placeholders(mine));
        plugin.mines().checkPercent(mine);
    }

    private void setSpawn(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || !hasArgs(sender, args, 2, "usage-setspawn")) {
            return;
        }
        Mine mine = mine(sender, args[1]);
        if (mine == null) {
            return;
        }
        if (args.length >= 3 && args[2].equalsIgnoreCase("clear")) {
            mine.spawn(null);
            plugin.mines().save(mine);
            send(sender, "spawn-cleared", placeholders(mine));
            return;
        }
        Location location = player.getLocation();
        mine.spawn(SpawnPoint.of(location));
        plugin.mines().save(mine);
        send(sender, "spawn-set", placeholders(mine));
    }

    private void displayName(CommandSender sender, String[] args) {
        if (!hasArgs(sender, args, 3, "usage-displayname")) {
            return;
        }
        Mine mine = mine(sender, args[1]);
        if (mine == null) {
            return;
        }
        mine.displayName(String.join(" ", Arrays.copyOfRange(args, 2, args.length)));
        plugin.mines().save(mine);
        send(sender, "displayname-set", placeholders(mine));
    }

    private void teleport(CommandSender sender, String[] args) {
        Player player = player(sender);
        if (player == null || !hasArgs(sender, args, 2, "usage-tp")) {
            return;
        }
        Mine mine = mine(sender, args[1]);
        if (mine == null) {
            return;
        }
        Location target = mine.spawn().toLocation();
        if (target == null) {
            send(sender, "world-missing", placeholders(mine));
            return;
        }
        player.teleportAsync(target, PlayerTeleportEvent.TeleportCause.COMMAND);
        send(sender, "teleporting", placeholders(mine));
    }

    private void reset(CommandSender sender, String[] args) {
        if (!hasArgs(sender, args, 2, "usage-reset")) {
            return;
        }
        Mine mine = mine(sender, args[1]);
        if (mine == null) {
            return;
        }
        sendResult(sender, mine, plugin.mines().reset(mine, ResetReason.COMMAND));
    }

    private void resetAll(CommandSender sender) {
        int started = 0;
        for (Mine mine : plugin.mines().sorted()) {
            if (plugin.mines().reset(mine, ResetReason.COMMAND) == ResetResult.STARTED) {
                started++;
            }
        }
        send(sender, "reset-all", Map.of("count", Integer.toString(started)));
    }

    private void reload(CommandSender sender) {
        plugin.reloadPlugin();
        send(sender, "reloaded", Map.of("count", Integer.toString(plugin.mines().all().size())));
    }

    public void sendResult(CommandSender sender, Mine mine, ResetResult result) {
        String key = switch (result) {
            case STARTED -> "reset-started";
            case ALREADY_RESETTING -> "reset-running";
            case NO_BLOCKS -> "reset-no-blocks";
            case NO_WORLD -> "world-missing";
            case NOT_NEEDED -> "reset-started";
        };
        send(sender, key, placeholders(mine));
    }

    private MineRegion selection(Player player) {
        Selection selection = plugin.selections().get(player);
        if (!selection.complete()) {
            send(player, "selection-missing");
            return null;
        }
        if (!selection.sameWorld()) {
            send(player, "selection-worlds");
            return null;
        }
        return selection.toRegion();
    }

    private Map<String, String> placeholders(Mine mine) {
        Settings settings = plugin.settings();
        MineRegion region = mine.region();
        Map<String, String> map = new HashMap<>();
        map.put("mine", mine.displayName());
        map.put("id", mine.name());
        map.put("world", region.world());
        map.put("min", region.minX() + ", " + region.minY() + ", " + region.minZ());
        map.put("max", region.maxX() + ", " + region.maxY() + ", " + region.maxZ());
        map.put("size", region.sizeX() + "x" + region.sizeY() + "x" + region.sizeZ());
        map.put("volume", Long.toString(region.volume()));
        map.put("blocks", Integer.toString(mine.composition().size()));
        map.put("total", TimeFormat.percent(mine.composition().total()));
        map.put("mined", TimeFormat.percent(mine.minedPercent()));
        map.put("left", TimeFormat.percent(mine.remainingPercent()));
        map.put("resets", Long.toString(mine.totalResets()));
        map.put("interval", mine.resetInterval() > 0 ? TimeFormat.format(mine.resetInterval()) : settings.gui("off"));
        map.put("time", mine.resetInterval() > 0 ? TimeFormat.format(mine.secondsLeft().get()) : settings.gui("off"));
        map.put("reset-percent", mine.resetPercent() > 0D ? TimeFormat.percent(mine.resetPercent()) + "%" : settings.gui("off"));
        return map;
    }

    private Mine mine(CommandSender sender, String name) {
        Mine mine = plugin.mines().get(name);
        if (mine == null) {
            send(sender, "mine-unknown", Map.of("mine", name));
        }
        return mine;
    }

    private Player player(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        send(sender, "players-only");
        return null;
    }

    private boolean hasArgs(CommandSender sender, String[] args, int needed, String usageKey) {
        if (args.length >= needed) {
            return true;
        }
        send(sender, usageKey);
        return false;
    }

    private static double number(String value) {
        try {
            return Double.parseDouble(value.replace("%", "").replace(',', '.'));
        } catch (NumberFormatException ex) {
            return Double.NaN;
        }
    }

    private void send(CommandSender sender, String key) {
        send(sender, key, Map.of());
    }

    private void send(CommandSender sender, String key, Map<String, String> placeholders) {
        Text.send(sender, plugin.settings().message(key), placeholders);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        boolean admin = sender.hasPermission(ADMIN);
        if (args.length == 1) {
            if (admin) {
                return filter(ADMIN_SUBS, args[0]);
            }
            return sender.hasPermission(TELEPORT) ? filter(List.of("tp"), args[0]) : List.of();
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (!admin && !(sub.equals("tp") && sender.hasPermission(TELEPORT))) {
            return List.of();
        }
        if (args.length == 2 && MINE_ARG_SUBS.contains(sub)) {
            return filter(plugin.mines().names(), args[1]);
        }
        if (args.length == 3) {
            switch (sub) {
                case "set" -> {
                    return filter(blockNames(), args[2]);
                }
                case "remove" -> {
                    Mine mine = plugin.mines().get(args[1]);
                    if (mine == null) {
                        return List.of();
                    }
                    List<String> names = new ArrayList<>();
                    mine.composition().entries().keySet().forEach(material -> names.add(material.name().toLowerCase(Locale.ROOT)));
                    return filter(names, args[2]);
                }
                case "timer" -> {
                    return filter(List.of("off", "60", "5m", "10m", "30m", "1h"), args[2]);
                }
                case "percent" -> {
                    return filter(List.of("off", "50", "75", "90"), args[2]);
                }
                case "setspawn" -> {
                    return filter(List.of("clear"), args[2]);
                }
                default -> {
                    return List.of();
                }
            }
        }
        if (args.length == 4 && sub.equals("set")) {
            return filter(List.of("10", "25", "50", "100", "0"), args[3]);
        }
        return List.of();
    }

    private static List<String> blockNames() {
        List<String> names = new ArrayList<>();
        for (Material material : Material.values()) {
            if (material.isBlock() && !material.isLegacy()) {
                names.add(material.name().toLowerCase(Locale.ROOT));
            }
        }
        return names;
    }

    private static List<String> filter(List<String> options, String prefix) {
        String needle = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(needle)) {
                out.add(option);
                if (out.size() >= 100) {
                    break;
                }
            }
        }
        return out;
    }
}
