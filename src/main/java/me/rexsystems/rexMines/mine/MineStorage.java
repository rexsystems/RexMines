package me.rexsystems.rexMines.mine;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;

/**
 * Keeps each mine in its own file under plugins/RexMines/mines/.
 */
public final class MineStorage {

    private final Plugin plugin;
    private final File folder;

    public MineStorage(Plugin plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "mines");
    }

    public List<Mine> loadAll() {
        List<Mine> mines = new ArrayList<>();
        if (!folder.isDirectory() && !folder.mkdirs()) {
            plugin.getLogger().warning("Could not create the mines folder.");
            return mines;
        }
        File[] files = folder.listFiles((dir, file) -> file.toLowerCase(Locale.ROOT).endsWith(".yml"));
        if (files == null) {
            return mines;
        }
        for (File file : files) {
            try {
                Mine mine = read(file);
                if (mine != null) {
                    mines.add(mine);
                }
            } catch (Exception ex) {
                plugin.getLogger().log(Level.WARNING, "Could not load mine file " + file.getName(), ex);
            }
        }
        return mines;
    }

    private Mine read(File file) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        String fileName = file.getName();
        String name = yaml.getString("name", fileName.substring(0, fileName.length() - 4)).toLowerCase(Locale.ROOT);
        String world = yaml.getString("region.world");
        if (world == null) {
            plugin.getLogger().warning("Mine " + name + " has no world. Skipping it.");
            return null;
        }
        MineRegion region = MineRegion.of(world,
                yaml.getInt("region.min.x"), yaml.getInt("region.min.y"), yaml.getInt("region.min.z"),
                yaml.getInt("region.max.x"), yaml.getInt("region.max.y"), yaml.getInt("region.max.z"));
        Mine mine = new Mine(name, region);
        mine.displayName(yaml.getString("display-name", name));

        ConfigurationSection spawn = yaml.getConfigurationSection("spawn");
        if (spawn != null && spawn.getString("world") != null) {
            mine.spawn(new SpawnPoint(spawn.getString("world"), spawn.getDouble("x"), spawn.getDouble("y"),
                    spawn.getDouble("z"), (float) spawn.getDouble("yaw"), (float) spawn.getDouble("pitch")));
        }

        Map<Material, Double> blocks = new LinkedHashMap<>();
        ConfigurationSection section = yaml.getConfigurationSection("blocks");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                Material material = Material.matchMaterial(key);
                if (material == null || !material.isBlock()) {
                    plugin.getLogger().warning("Mine " + name + " lists an unknown block: " + key);
                    continue;
                }
                blocks.put(material, section.getDouble(key));
            }
        }
        mine.composition(Composition.of(blocks));
        mine.resetInterval(yaml.getInt("reset.interval-seconds", 0));
        mine.resetPercent(yaml.getDouble("reset.mined-percent", 0D));
        mine.totalResets(yaml.getLong("stats.resets", 0L));
        return mine;
    }

    public synchronized void save(Mine mine) {
        YamlConfiguration yaml = new YamlConfiguration();
        MineRegion region = mine.region();
        yaml.set("name", mine.name());
        yaml.set("display-name", mine.displayName());
        yaml.set("region.world", region.world());
        yaml.set("region.min.x", region.minX());
        yaml.set("region.min.y", region.minY());
        yaml.set("region.min.z", region.minZ());
        yaml.set("region.max.x", region.maxX());
        yaml.set("region.max.y", region.maxY());
        yaml.set("region.max.z", region.maxZ());
        SpawnPoint spawn = mine.customSpawn();
        if (spawn != null) {
            yaml.set("spawn.world", spawn.world());
            yaml.set("spawn.x", spawn.x());
            yaml.set("spawn.y", spawn.y());
            yaml.set("spawn.z", spawn.z());
            yaml.set("spawn.yaw", spawn.yaw());
            yaml.set("spawn.pitch", spawn.pitch());
        }
        for (Map.Entry<Material, Double> entry : mine.composition().entries().entrySet()) {
            yaml.set("blocks." + entry.getKey().name(), entry.getValue());
        }
        yaml.set("reset.interval-seconds", mine.resetInterval());
        yaml.set("reset.mined-percent", mine.resetPercent());
        yaml.set("stats.resets", mine.totalResets());
        try {
            if (!folder.isDirectory()) {
                folder.mkdirs();
            }
            yaml.save(new File(folder, mine.name() + ".yml"));
        } catch (IOException ex) {
            plugin.getLogger().log(Level.WARNING, "Could not save mine " + mine.name(), ex);
        }
    }

    public synchronized void delete(String name) {
        File file = new File(folder, name + ".yml");
        if (file.exists() && !file.delete()) {
            plugin.getLogger().warning("Could not delete " + file.getName());
        }
    }
}
