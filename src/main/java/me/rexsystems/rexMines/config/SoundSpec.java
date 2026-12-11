package me.rexsystems.rexMines.config;

public record SoundSpec(boolean enabled, String sound, float volume, float pitch) {

    public static final SoundSpec NONE = new SoundSpec(false, "", 1F, 1F);
}
