package me.rexsystems.rexMines.mine;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The blocks a mine refills with and their chances in percent. Immutable.
 */
public final class Composition {

    public static final Composition EMPTY = new Composition(new LinkedHashMap<>());

    private final Map<Material, Double> entries;

    private Composition(LinkedHashMap<Material, Double> entries) {
        this.entries = Collections.unmodifiableMap(entries);
    }

    public static Composition of(Map<Material, Double> entries) {
        LinkedHashMap<Material, Double> copy = new LinkedHashMap<>();
        entries.forEach((material, percent) -> {
            if (material != null && percent != null && percent > 0D) {
                copy.put(material, percent);
            }
        });
        return new Composition(copy);
    }

    public Map<Material, Double> entries() {
        return entries;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public int size() {
        return entries.size();
    }

    public double total() {
        double sum = 0D;
        for (double value : entries.values()) {
            sum += value;
        }
        return sum;
    }

    public double percent(Material material) {
        return entries.getOrDefault(material, 0D);
    }

    public Composition with(Material material, double percent) {
        LinkedHashMap<Material, Double> copy = new LinkedHashMap<>(entries);
        double clamped = Math.max(0D, Math.min(100D, percent));
        if (clamped <= 0D) {
            copy.remove(material);
        } else {
            copy.put(material, clamped);
        }
        return new Composition(copy);
    }

    public Composition without(Material material) {
        LinkedHashMap<Material, Double> copy = new LinkedHashMap<>(entries);
        copy.remove(material);
        return new Composition(copy);
    }

    /**
     * The share of the mine that ends up as something other than air, from 0 to 1.
     */
    public double solidFraction(boolean normalize) {
        double total = total();
        if (total <= 0D) {
            return 0D;
        }
        double solid = 0D;
        for (Map.Entry<Material, Double> entry : entries.entrySet()) {
            if (!entry.getKey().isAir()) {
                solid += entry.getValue();
            }
        }
        double scale = normalize ? total : Math.max(100D, total);
        return Math.min(1D, solid / scale);
    }

    public WeightedPicker<Material> picker(boolean normalize) {
        List<Material> materials = new ArrayList<>(entries.keySet());
        double[] weights = new double[materials.size()];
        for (int i = 0; i < materials.size(); i++) {
            weights[i] = entries.get(materials.get(i));
        }
        return new WeightedPicker<>(materials, weights, normalize, Material.AIR);
    }
}
