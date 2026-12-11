package me.rexsystems.rexMines.config;

import me.rexsystems.rexMines.RexMines;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ConfigManager {

    private static final String DEFAULT_PREFIX = "<dark_gray>[<gold>Mines</gold>]</dark_gray> ";

    private final RexMines plugin;
    private volatile Settings settings;

    public ConfigManager(RexMines plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        new ConfigAutoUpdater(plugin).update();
        plugin.reloadConfig();
        this.settings = read(plugin.getConfig());
    }

    public Settings settings() {
        return settings;
    }

    private Settings read(FileConfiguration config) {
        Set<Integer> warnings = new LinkedHashSet<>();
        for (Integer second : config.getIntegerList("reset.warnings")) {
            if (second != null && second > 0) {
                warnings.add(second);
            }
        }

        Material wand = Material.matchMaterial(config.getString("wand.material", "BLAZE_ROD"));
        if (wand == null || wand.isAir() || !wand.isItem()) {
            plugin.getLogger().warning("wand.material is not a valid item. Using BLAZE_ROD.");
            wand = Material.BLAZE_ROD;
        }

        Map<String, String> messages = new HashMap<>();
        Map<String, List<String>> messageLists = new HashMap<>();
        readStrings(config.getConfigurationSection("messages"), messages, messageLists);
        messages.putIfAbsent("prefix", DEFAULT_PREFIX);

        Map<String, String> gui = new HashMap<>();
        Map<String, List<String>> guiLists = new HashMap<>();
        readStrings(config.getConfigurationSection("gui"), gui, guiLists);

        return new Settings(
                Math.max(256, config.getInt("settings.blocks-per-tick", 40000)),
                config.getBoolean("settings.normalize-composition", true),
                Math.max(0, config.getInt("settings.default-reset-interval", 600)),
                Math.max(0D, Math.min(100D, config.getDouble("settings.default-reset-percent", 0D))),
                config.getBoolean("settings.track-placed-blocks", true),
                config.getBoolean("settings.track-explosions", true),
                Set.copyOf(warnings),
                Broadcast.parse(config.getString("reset.broadcast", "nearby")),
                Math.max(0D, config.getDouble("reset.nearby-radius", 64D)),
                "actionbar".equalsIgnoreCase(config.getString("reset.warning-display", "chat")),
                config.getBoolean("reset.teleport-players", true),
                sound(config.getConfigurationSection("reset.warning-sound")),
                sound(config.getConfigurationSection("reset.reset-sound")),
                wand,
                config.getString("wand.name", "<gold>RexMines Wand"),
                config.getStringList("wand.lore"),
                Map.copyOf(gui),
                Map.copyOf(guiLists),
                Map.copyOf(messages),
                Map.copyOf(messageLists)
        );
    }

    private static void readStrings(ConfigurationSection section, Map<String, String> strings,
                                    Map<String, List<String>> lists) {
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            if (section.isList(key)) {
                lists.put(key, List.copyOf(section.getStringList(key)));
            } else if (section.isString(key)) {
                strings.put(key, section.getString(key, ""));
            }
        }
    }

    private static SoundSpec sound(ConfigurationSection section) {
        if (section == null) {
            return SoundSpec.NONE;
        }
        return new SoundSpec(
                section.getBoolean("enabled", false),
                section.getString("sound", ""),
                (float) section.getDouble("volume", 1D),
                (float) section.getDouble("pitch", 1D)
        );
    }
}
