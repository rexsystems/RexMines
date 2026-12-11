package me.rexsystems.rexMines.hook;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.rexsystems.rexMines.RexMines;
import me.rexsystems.rexMines.mine.Mine;
import me.rexsystems.rexMines.util.TextParser;
import me.rexsystems.rexMines.util.TimeFormat;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.OfflinePlayer;

import java.util.Locale;

/**
 * %rexmines_<mine>_mined%, _left, _time, _seconds, _resets, _name, _resetting
 */
final class MinesExpansion extends PlaceholderExpansion {

    private final RexMines plugin;

    MinesExpansion(RexMines plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "rexmines";
    }

    @Override
    public String getAuthor() {
        return "RexSystems";
    }

    @Override
    @SuppressWarnings("deprecation")
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        int split = params.lastIndexOf('_');
        if (split <= 0) {
            return null;
        }
        Mine mine = plugin.mines().get(params.substring(0, split));
        if (mine == null) {
            return "";
        }
        String off = plugin.settings().gui("off");
        return switch (params.substring(split + 1).toLowerCase(Locale.ROOT)) {
            case "mined" -> TimeFormat.percent(mine.minedPercent());
            case "left" -> TimeFormat.percent(mine.remainingPercent());
            case "time" -> mine.resetInterval() > 0 ? TimeFormat.format(mine.secondsLeft().get()) : off;
            case "seconds" -> Integer.toString(mine.resetInterval() > 0 ? mine.secondsLeft().get() : 0);
            case "resets" -> Long.toString(mine.totalResets());
            case "name" -> PlainTextComponentSerializer.plainText().serialize(TextParser.parse(mine.displayName()));
            case "resetting" -> Boolean.toString(mine.resetting().get());
            default -> null;
        };
    }
}
