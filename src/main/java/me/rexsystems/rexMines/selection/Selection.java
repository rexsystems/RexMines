package me.rexsystems.rexMines.selection;

import me.rexsystems.rexMines.mine.MineRegion;
import org.bukkit.block.Block;

/**
 * Two corners picked with the wand or with /rexmines pos1 and pos2.
 */
public final class Selection {

    private volatile Corner first;
    private volatile Corner second;

    public Corner first() {
        return first;
    }

    public Corner second() {
        return second;
    }

    public void first(Block block) {
        this.first = Corner.of(block);
    }

    public void second(Block block) {
        this.second = Corner.of(block);
    }

    public boolean complete() {
        return first != null && second != null;
    }

    public boolean sameWorld() {
        return complete() && first.world().equals(second.world());
    }

    public MineRegion toRegion() {
        if (!sameWorld()) {
            return null;
        }
        return MineRegion.of(first.world(), first.x(), first.y(), first.z(), second.x(), second.y(), second.z());
    }

    public record Corner(String world, int x, int y, int z) {
        static Corner of(Block block) {
            return new Corner(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        }

        public String text() {
            return x + ", " + y + ", " + z;
        }
    }
}
