package me.rexsystems.rexMines.config;

import java.util.Locale;

/**
 * Who hears reset warnings and reset notices.
 */
public enum Broadcast {
    NEARBY,
    WORLD,
    SERVER,
    NONE;

    public static Broadcast parse(String value) {
        if (value == null) {
            return NEARBY;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return NEARBY;
        }
    }
}
