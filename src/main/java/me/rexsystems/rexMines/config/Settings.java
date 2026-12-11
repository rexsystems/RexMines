package me.rexsystems.rexMines.config;

import org.bukkit.Material;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record Settings(
        int blocksPerTick,
        boolean normalizeComposition,
        int defaultResetInterval,
        double defaultResetPercent,
        boolean trackPlacedBlocks,
        boolean trackExplosions,
        Set<Integer> warnings,
        Broadcast broadcast,
        double nearbyRadius,
        boolean warningsInActionBar,
        boolean teleportPlayers,
        SoundSpec warningSound,
        SoundSpec resetSound,
        Material wandMaterial,
        String wandName,
        List<String> wandLore,
        Map<String, String> gui,
        Map<String, List<String>> guiLists,
        Map<String, String> messages,
        Map<String, List<String>> messageLists
) {

    public String prefix() {
        return messages.getOrDefault("prefix", "");
    }

    /**
     * A message with its prefix filled in. Missing keys give an empty string, which is not sent.
     */
    public String message(String key) {
        String raw = messages.getOrDefault(key, "");
        return raw.replace("<prefix>", prefix()).replace("{prefix}", prefix());
    }

    public List<String> messageList(String key) {
        return messageLists.getOrDefault(key, List.of());
    }

    public String gui(String key) {
        return gui.getOrDefault(key, "");
    }

    public List<String> guiList(String key) {
        return guiLists.getOrDefault(key, List.of());
    }
}
