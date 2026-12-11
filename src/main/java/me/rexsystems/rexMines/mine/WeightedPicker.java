package me.rexsystems.rexMines.mine;

import java.util.Arrays;
import java.util.List;

/**
 * Picks an item by weight with one binary search per pick.
 */
public final class WeightedPicker<T> {

    private final Object[] items;
    private final double[] cumulative;
    private final double scale;
    private final T remainder;

    /**
     * @param items     the choices
     * @param weights   one weight per choice, in percent
     * @param normalize when true the weights are scaled so they always add up to 100%;
     *                  when false anything left under 100% picks {@code remainder}
     * @param remainder what a pick lands on in the unfilled part, used only when not normalized
     */
    public WeightedPicker(List<T> items, double[] weights, boolean normalize, T remainder) {
        if (items.size() != weights.length) {
            throw new IllegalArgumentException("Each item needs one weight.");
        }
        this.items = items.toArray();
        this.cumulative = new double[weights.length];
        double sum = 0D;
        for (int i = 0; i < weights.length; i++) {
            sum += Math.max(0D, weights[i]);
            cumulative[i] = sum;
        }
        this.scale = normalize ? sum : Math.max(100D, sum);
        this.remainder = remainder;
    }

    /**
     * @param roll a random number from 0 (inclusive) to 1 (exclusive)
     */
    @SuppressWarnings("unchecked")
    public T pick(double roll) {
        if (items.length == 0 || scale <= 0D) {
            return remainder;
        }
        double target = roll * scale;
        int index = Arrays.binarySearch(cumulative, target);
        if (index < 0) {
            index = -index - 1;
        } else {
            index++;
        }
        while (index < cumulative.length && cumulative[index] <= target) {
            index++;
        }
        if (index >= items.length) {
            return remainder;
        }
        return (T) items[index];
    }
}
