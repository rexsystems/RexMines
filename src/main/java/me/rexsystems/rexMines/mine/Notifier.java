package me.rexsystems.rexMines.mine;

import me.rexsystems.rexMines.RexMines;
import me.rexsystems.rexMines.config.Broadcast;
import me.rexsystems.rexMines.config.Settings;
import me.rexsystems.rexMines.config.SoundSpec;
import me.rexsystems.rexMines.util.SchedulerUtils;
import me.rexsystems.rexMines.util.Text;
import me.rexsystems.rexMines.util.TimeFormat;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Sends reset warnings and notices to the players the config picks.
 */
public final class Notifier {

    private final RexMines plugin;

    public Notifier(RexMines plugin) {
        this.plugin = plugin;
    }

    public void warn(Mine mine, int secondsLeft) {
        Settings settings = plugin.settings();
        String message = settings.message("reset-warning");
        Map<String, String> placeholders = placeholders(mine, secondsLeft);
        forAudience(mine, settings, player -> {
            if (settings.warningsInActionBar()) {
                Text.actionBar(player, message, placeholders);
            } else {
                Text.send(player, message, placeholders);
            }
            play(player, settings.warningSound());
        });
    }

    public void resetStarted(Mine mine) {
        Settings settings = plugin.settings();
        String message = settings.message("reset-broadcast");
        Map<String, String> placeholders = placeholders(mine, mine.resetInterval());
        forAudience(mine, settings, player -> {
            Text.send(player, message, placeholders);
            play(player, settings.resetSound());
        });
    }

    public static Map<String, String> placeholders(Mine mine, int seconds) {
        return Map.of(
                "mine", mine.displayName(),
                "id", mine.name(),
                "seconds", Integer.toString(seconds),
                "time", TimeFormat.format(seconds)
        );
    }

    private void forAudience(Mine mine, Settings settings, Consumer<Player> action) {
        Broadcast scope = settings.broadcast();
        if (scope == Broadcast.NONE) {
            return;
        }
        MineRegion region = mine.region();
        double radius = settings.nearbyRadius();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (scope == Broadcast.SERVER) {
                SchedulerUtils.runForPlayer(plugin, player, () -> action.accept(player));
                continue;
            }
            SchedulerUtils.runForPlayer(plugin, player, () -> {
                Location location = player.getLocation();
                String world = location.getWorld().getName();
                boolean hears = scope == Broadcast.WORLD
                        ? region.world().equals(world)
                        : region.near(world, location.getX(), location.getY(), location.getZ(), radius);
                if (hears) {
                    action.accept(player);
                }
            });
        }
    }

    private static void play(Player player, SoundSpec spec) {
        if (spec == null || !spec.enabled() || spec.sound() == null || spec.sound().isBlank()) {
            return;
        }
        try {
            Sound sound = Sound.valueOf(spec.sound().trim().toUpperCase(Locale.ROOT));
            player.playSound(player.getLocation(), sound, spec.volume(), spec.pitch());
        } catch (IllegalArgumentException ignored) {
        }
    }
}
