package me.rexsystems.rexMines.hook;

import me.rexsystems.rexMines.RexMines;

/**
 * Kept apart so PlaceholderAPI classes load only when PlaceholderAPI is installed.
 */
public final class PlaceholderHook {

    private PlaceholderHook() {
    }

    public static void register(RexMines plugin) {
        new MinesExpansion(plugin).register();
        plugin.getLogger().info("Hooked into PlaceholderAPI.");
    }
}
