package me.rexsystems.rexMines;

import me.rexsystems.rexMines.command.MinesCommand;
import me.rexsystems.rexMines.config.ConfigManager;
import me.rexsystems.rexMines.config.Settings;
import me.rexsystems.rexMines.gui.MenuListener;
import me.rexsystems.rexMines.hook.PlaceholderHook;
import me.rexsystems.rexMines.listener.MineListener;
import me.rexsystems.rexMines.listener.WandListener;
import me.rexsystems.rexMines.mine.MineManager;
import me.rexsystems.rexMines.mine.Notifier;
import me.rexsystems.rexMines.selection.SelectionManager;
import org.bukkit.command.PluginCommand;
import org.bstats.bukkit.Metrics;
import org.bukkit.plugin.java.JavaPlugin;

public final class RexMines extends JavaPlugin {

    private static final int BSTATS_PLUGIN_ID = 35999;

    private ConfigManager configManager;
    private MineManager mines;
    private SelectionManager selections;
    private Notifier notifier;
    private MinesCommand commands;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        this.configManager.load();
        this.notifier = new Notifier(this);
        this.selections = new SelectionManager(this);
        this.mines = new MineManager(this);
        this.mines.load();
        this.mines.start();

        getServer().getPluginManager().registerEvents(new MineListener(this), this);
        getServer().getPluginManager().registerEvents(new WandListener(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(), this);

        this.commands = new MinesCommand(this);
        PluginCommand pluginCommand = getCommand("rexmines");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(commands);
            pluginCommand.setTabCompleter(commands);
        }

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            PlaceholderHook.register(this);
        }
        new Metrics(this, BSTATS_PLUGIN_ID);
        getLogger().info("RexMines enabled.");
    }

    @Override
    public void onDisable() {
        if (mines != null) {
            mines.shutdown();
        }
        getLogger().info("RexMines disabled.");
    }

    public void reloadPlugin() {
        configManager.load();
        mines.load();
    }

    public Settings settings() {
        return configManager.settings();
    }

    public MineManager mines() {
        return mines;
    }

    public SelectionManager selections() {
        return selections;
    }

    public Notifier notifier() {
        return notifier;
    }

    public MinesCommand commands() {
        return commands;
    }
}
