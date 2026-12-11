package me.rexsystems.rexMines.util;

public final class TimeFormat {

    private TimeFormat() {
    }

    /**
     * Formats seconds as a short duration, for example 1h 2m 5s, 4m 30s or 12s.
     */
    public static String format(long totalSeconds) {
        long seconds = Math.max(0L, totalSeconds);
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long rest = seconds % 60;
        StringBuilder out = new StringBuilder();
        if (hours > 0) {
            out.append(hours).append("h ");
        }
        if (minutes > 0) {
            out.append(minutes).append("m ");
        }
        if (rest > 0 || out.isEmpty()) {
            out.append(rest).append('s');
        }
        return out.toString().trim();
    }

    /**
     * Formats a percent with at most one decimal, dropping a trailing .0.
     */
    public static String percent(double value) {
        double rounded = Math.round(value * 10D) / 10D;
        if (rounded == Math.rint(rounded)) {
            return Long.toString((long) rounded);
        }
        return Double.toString(rounded);
    }

    /**
     * Reads a duration such as 90, 90s, 5m, 1h or 1h30m. Returns -1 when it cannot be read.
     */
    public static int parse(String input) {
        if (input == null || input.isBlank()) {
            return -1;
        }
        String value = input.trim().toLowerCase(java.util.Locale.ROOT);
        if (value.chars().allMatch(Character::isDigit)) {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException ex) {
                return -1;
            }
        }
        long total = 0L;
        long number = -1L;
        for (char c : value.toCharArray()) {
            if (Character.isDigit(c)) {
                number = (number < 0 ? 0 : number) * 10 + (c - '0');
                if (number > Integer.MAX_VALUE) {
                    return -1;
                }
                continue;
            }
            if (number < 0) {
                return -1;
            }
            switch (c) {
                case 'h' -> total += number * 3600L;
                case 'm' -> total += number * 60L;
                case 's' -> total += number;
                default -> {
                    return -1;
                }
            }
            number = -1L;
        }
        if (number >= 0) {
            total += number;
        }
        return total > Integer.MAX_VALUE ? -1 : (int) total;
    }
}
