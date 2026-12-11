package me.rexsystems.rexMines.mine;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * One mine. Fields are read from many region threads on Folia, so they are volatile or atomic.
 */
public final class Mine {

    private final String name;
    private volatile String displayName;
    private volatile MineRegion region;
    private volatile SpawnPoint spawn;
    private volatile Composition composition;
    private volatile int resetInterval;
    private volatile double resetPercent;
    private volatile long solidBlocks;

    private final AtomicInteger secondsLeft = new AtomicInteger();
    private final AtomicLong mined = new AtomicLong();
    private final AtomicBoolean resetting = new AtomicBoolean();
    private final AtomicLong totalResets = new AtomicLong();

    public Mine(String name, MineRegion region) {
        this.name = name;
        this.displayName = name;
        this.region = region;
        this.composition = Composition.EMPTY;
    }

    public String name() {
        return name;
    }

    public String displayName() {
        return displayName;
    }

    public void displayName(String displayName) {
        this.displayName = displayName == null || displayName.isBlank() ? name : displayName;
    }

    public MineRegion region() {
        return region;
    }

    public void region(MineRegion region) {
        this.region = region;
    }

    /**
     * Where players go on reset. Falls back to the top of the mine.
     */
    public SpawnPoint spawn() {
        SpawnPoint custom = spawn;
        return custom != null ? custom : SpawnPoint.above(region);
    }

    public SpawnPoint customSpawn() {
        return spawn;
    }

    public void spawn(SpawnPoint spawn) {
        this.spawn = spawn;
    }

    public Composition composition() {
        return composition;
    }

    public void composition(Composition composition) {
        this.composition = composition == null ? Composition.EMPTY : composition;
    }

    public int resetInterval() {
        return resetInterval;
    }

    public void resetInterval(int seconds) {
        this.resetInterval = Math.max(0, seconds);
        if (resetInterval > 0 && (secondsLeft.get() <= 0 || secondsLeft.get() > resetInterval)) {
            secondsLeft.set(resetInterval);
        }
    }

    public double resetPercent() {
        return resetPercent;
    }

    public void resetPercent(double percent) {
        this.resetPercent = Math.max(0D, Math.min(100D, percent));
    }

    public AtomicInteger secondsLeft() {
        return secondsLeft;
    }

    public void restartTimer() {
        secondsLeft.set(resetInterval);
    }

    public AtomicBoolean resetting() {
        return resetting;
    }

    public long totalResets() {
        return totalResets.get();
    }

    public void totalResets(long value) {
        totalResets.set(Math.max(0L, value));
    }

    public void countReset() {
        totalResets.incrementAndGet();
    }

    /**
     * Called after a fill: the mine is full again.
     */
    public void refilled(boolean normalize) {
        mined.set(0L);
        solidBlocks = Math.round(region.volume() * composition.solidFraction(normalize));
    }

    public long mined() {
        return mined.get();
    }

    public long addMined(long amount) {
        return mined.updateAndGet(value -> Math.max(0L, value + amount));
    }

    public long solidBlocks() {
        return solidBlocks;
    }

    public double minedPercent() {
        long solid = solidBlocks;
        if (solid <= 0L) {
            return 0D;
        }
        return Math.min(100D, mined.get() * 100D / solid);
    }

    public double remainingPercent() {
        return 100D - minedPercent();
    }
}
