package me.rexsystems.rexMines.mine;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WeightedPickerTest {

    @Test
    void normalizedWeightsFillTheWholeRange() {
        WeightedPicker<String> picker = new WeightedPicker<>(List.of("stone", "coal"), new double[]{30, 10}, true, "air");
        assertEquals("stone", picker.pick(0.0));
        assertEquals("stone", picker.pick(0.74));
        assertEquals("coal", picker.pick(0.76));
        assertEquals("coal", picker.pick(0.9999));
    }

    @Test
    void unnormalizedWeightsLeaveTheRestAsRemainder() {
        WeightedPicker<String> picker = new WeightedPicker<>(List.of("stone", "coal"), new double[]{50, 20}, false, "air");
        assertEquals("stone", picker.pick(0.49));
        assertEquals("coal", picker.pick(0.5));
        assertEquals("coal", picker.pick(0.69));
        assertEquals("air", picker.pick(0.71));
    }

    @Test
    void overHundredIsScaledEvenWhenNotNormalized() {
        WeightedPicker<String> picker = new WeightedPicker<>(List.of("a", "b"), new double[]{100, 100}, false, "air");
        assertEquals("a", picker.pick(0.49));
        assertEquals("b", picker.pick(0.51));
    }

    @Test
    void emptyPickerGivesRemainder() {
        WeightedPicker<String> picker = new WeightedPicker<>(List.of(), new double[0], true, "air");
        assertEquals("air", picker.pick(0.5));
    }

    @Test
    void distributionMatchesWeights() {
        WeightedPicker<String> picker = new WeightedPicker<>(List.of("a", "b", "c"), new double[]{60, 30, 10}, true, "air");
        int a = 0;
        int samples = 10_000;
        for (int i = 0; i < samples; i++) {
            if (picker.pick((i + 0.5) / samples).equals("a")) {
                a++;
            }
        }
        assertEquals(6000, a, 2);
    }
}
