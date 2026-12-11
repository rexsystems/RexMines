package me.rexsystems.rexMines.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeFormatTest {

    @Test
    void parsesDurations() {
        assertEquals(90, TimeFormat.parse("90"));
        assertEquals(90, TimeFormat.parse("90s"));
        assertEquals(600, TimeFormat.parse("10m"));
        assertEquals(5400, TimeFormat.parse("1h30m"));
        assertEquals(-1, TimeFormat.parse("abc"));
        assertEquals(-1, TimeFormat.parse("m"));
    }

    @Test
    void formatsDurations() {
        assertEquals("0s", TimeFormat.format(0));
        assertEquals("1m 30s", TimeFormat.format(90));
        assertEquals("1h", TimeFormat.format(3600));
        assertEquals("1h 2m 5s", TimeFormat.format(3725));
    }

    @Test
    void formatsPercents() {
        assertEquals("50", TimeFormat.percent(50.0));
        assertEquals("33.3", TimeFormat.percent(33.333));
    }
}
