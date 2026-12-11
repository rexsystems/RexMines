package me.rexsystems.rexMines.mine;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.rexsystems.rexMines.RexMines;
import me.rexsystems.rexMines.config.Settings;
import me.rexsystems.rexMines.util.SchedulerUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public final class MineManager {

    private static final Pattern NAME = Pattern.compile("[a-z0-9-]{1,32}");

    private final RexMines plugin;
    private final MineStorage storage;
    private final MineResetter resetter;
    private final Map<String, Mine> mines = new ConcurrentHashMap<>();
    private ScheduledTask ticker;

    public MineManager(RexMines plugin) {
        this.plugin = plugin;
        this.storage = new MineStorage(plugin);
        this.resetter = new MineResetter(plugin);
    }

    public static boolean validName(String name) {
        return name != null && NAME.matcher(name.toLowerCase(Locale.ROOT)).matches();
    }

    public void load() {
        boolean normalize = plugin.settings().normalizeComposition();
        Map<String, Mine> fresh = new ConcurrentHashMap<>();
        for (Mine loaded : storage.loadAll()) {
            Mine old = mines.get(loaded.name());
            if (old != null && old.resetting().get()) {
                fresh.put(old.name(), old);
                continue;
            }
            loaded.refilled(normalize);
            if (old != null) {
                loaded.addMined(old.mined());
                int seconds = old.secondsLeft().get();
                if (loaded.resetInterval() > 0 && seconds > 0 && seconds <= loaded.resetInterval()) {
                    loaded.secondsLeft().set(seconds);
                }
            }
            fresh.put(loaded.name(), loaded);
        }
        for (Mine old : mines.values()) {
            if (old.resetting().get()) {
                fresh.putIfAbsent(old.name(), old);
            }
        }
        mines.clear();
        mines.putAll(fresh);
        plugin.getLogger().info("Loaded " + mines.size() + " mine(s).");
    }

    public void start() {
        if (ticker != null) {
            ticker.cancel();
        }
        ticker = SchedulerUtils.repeatGlobal(plugin, task -> tick(), 20L, 20L);
    }

    public void shutdown() {
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
        for (Mine mine : mines.values()) {
            storage.save(mine);
        }
    }

    private void tick() {
        Settings settings = plugin.settings();
        for (Mine mine : mines.values()) {
            if (mine.resetInterval() <= 0 || mine.resetting().get()) {
                continue;
            }
            int left = mine.secondsLeft().decrementAndGet();
            if (left <= 0) {
                resetter.reset(mine, ResetReason.TIMER);
            } else if (settings.warnings().contains(left)) {
                plugin.notifier().warn(mine, left);
            }
        }
    }

    public Mine create(String name, MineRegion region) {
        Settings settings = plugin.settings();
        Mine mine = new Mine(name.toLowerCase(Locale.ROOT), region);
        mine.resetInterval(settings.defaultResetInterval());
        mine.resetPercent(settings.defaultResetPercent());
        mine.refilled(settings.normalizeComposition());
        mines.put(mine.name(), mine);
        storage.save(mine);
        return mine;
    }

    public void delete(Mine mine) {
        mines.remove(mine.name());
        storage.delete(mine.name());
    }

    public void save(Mine mine) {
        storage.save(mine);
    }

    public ResetResult reset(Mine mine, ResetReason reason) {
        return resetter.reset(mine, reason);
    }

    /**
     * Asks for a percent reset from any thread. The check runs on the global thread.
     */
    public void checkPercent(Mine mine) {
        double target = mine.resetPercent();
        if (target <= 0D || mine.resetting().get() || mine.minedPercent() < target) {
            return;
        }
        SchedulerUtils.runGlobal(plugin, () -> resetter.reset(mine, ResetReason.PERCENT));
    }

    public Mine get(String name) {
        return name == null ? null : mines.get(name.toLowerCase(Locale.ROOT));
    }

    public Mine at(String world, int x, int y, int z) {
        for (Mine mine : mines.values()) {
            if (mine.region().contains(world, x, y, z)) {
                return mine;
            }
        }
        return null;
    }

    public Collection<Mine> all() {
        return mines.values();
    }

    public List<Mine> sorted() {
        List<Mine> list = new ArrayList<>(mines.values());
        list.sort(Comparator.comparing(Mine::name));
        return list;
    }

    public List<String> names() {
        List<String> names = new ArrayList<>(mines.keySet());
        names.sort(String::compareTo);
        return names;
    }
}
