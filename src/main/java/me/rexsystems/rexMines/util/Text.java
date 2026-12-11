package me.rexsystems.rexMines.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Text {

    private Text() {
    }

    public static Component parse(String input, Map<String, String> placeholders) {
        return TextParser.parse(TextParser.apply(input, placeholders));
    }

    /**
     * Parses a line for an item name or lore, where Minecraft would add italics by default.
     */
    public static Component item(String input, Map<String, String> placeholders) {
        return parse(input, placeholders).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static List<Component> itemLines(List<String> lines, Map<String, String> placeholders) {
        List<Component> out = new ArrayList<>(lines.size());
        for (String line : lines) {
            out.add(item(line, placeholders));
        }
        return out;
    }

    public static void send(CommandSender sender, String message, Map<String, String> placeholders) {
        if (sender == null || message == null || message.isBlank()) {
            return;
        }
        sender.sendMessage(parse(message, placeholders));
    }

    public static void actionBar(Player player, String message, Map<String, String> placeholders) {
        if (player == null || message == null || message.isBlank()) {
            return;
        }
        player.sendActionBar(parse(message, placeholders));
    }
}
