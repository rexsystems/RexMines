package me.rexsystems.rexMines.mine;

import me.rexsystems.rexMines.RexMines;
import me.rexsystems.rexMines.config.Settings;
import me.rexsystems.rexMines.util.SchedulerUtils;
import me.rexsystems.rexMines.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.util.BoundingBox;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Refills a mine without WorldEdit. The mine is cut into pieces of at most one chunk
 * section (16x16x16). Every tick a share of the pieces, up to the block budget, is handed
 * to the scheduler of the region that owns that chunk, so Folia fills them on the right
 * thread and Paper spreads the work over several ticks.
 */
public final class MineResetter {

    private final RexMines plugin;

    public MineResetter(RexMines plugin) {
        this.plugin = plugin;
    }

    public ResetResult reset(Mine mine, ResetReason reason) {
        Settings settings = plugin.settings();
        if (reason == ResetReason.PERCENT
                && (mine.resetPercent() <= 0D || mine.minedPercent() < mine.resetPercent())) {
            return ResetResult.NOT_NEEDED;
        }
        if (mine.composition().isEmpty()) {
            mine.restartTimer();
            return ResetResult.NO_BLOCKS;
        }
        MineRegion region = mine.region();
        World world = Bukkit.getWorld(region.world());
        if (world == null) {
            mine.restartTimer();
            return ResetResult.NO_WORLD;
        }
        if (!mine.resetting().compareAndSet(false, true)) {
            return ResetResult.ALREADY_RESETTING;
        }
        mine.restartTimer();

        if (settings.teleportPlayers()) {
            moveOut(mine, region, world);
        }
        if (reason != ResetReason.CREATE) {
            plugin.notifier().resetStarted(mine);
        }

        Composition composition = mine.composition();
        boolean normalize = settings.normalizeComposition();
        WeightedPicker<Material> picker = composition.picker(normalize);
        Map<Material, BlockData> data = new EnumMap<>(Material.class);
        data.put(Material.AIR, Material.AIR.createBlockData());
        for (Material material : composition.entries().keySet()) {
            data.put(material, material.createBlockData());
        }

        Queue<Piece> pieces = pieces(region);
        AtomicInteger left = new AtomicInteger(pieces.size());
        int budget = settings.blocksPerTick();

        // Two ticks of delay give teleports a moment to land before blocks appear.
        SchedulerUtils.repeatGlobal(plugin, task -> {
            int spent = 0;
            while (spent < budget) {
                Piece piece = pieces.poll();
                if (piece == null) {
                    task.cancel();
                    return;
                }
                spent += piece.volume();
                SchedulerUtils.runAtChunk(plugin, world, piece.chunkX(), piece.chunkZ(), () -> {
                    try {
                        fill(world, piece, picker, data);
                    } finally {
                        if (left.decrementAndGet() == 0) {
                            finish(mine, normalize);
                        }
                    }
                });
            }
            if (pieces.isEmpty()) {
                task.cancel();
            }
        }, 2L, 1L);
        return ResetResult.STARTED;
    }

    private void finish(Mine mine, boolean normalize) {
        mine.refilled(normalize);
        mine.countReset();
        mine.resetting().set(false);
    }

    private void moveOut(Mine mine, MineRegion region, World world) {
        String message = plugin.settings().message("teleported");
        Map<String, String> placeholders = Notifier.placeholders(mine, mine.resetInterval());
        for (Player player : Bukkit.getOnlinePlayers()) {
            SchedulerUtils.runForPlayer(plugin, player, () -> {
                if (!player.getWorld().equals(world)) {
                    return;
                }
                BoundingBox box = player.getBoundingBox();
                if (!region.overlaps(box.getMinX(), box.getMinY(), box.getMinZ(), box.getMaxX(), box.getMaxY(), box.getMaxZ())) {
                    return;
                }
                Location target = mine.spawn().toLocation();
                if (target == null) {
                    return;
                }
                player.teleportAsync(target, PlayerTeleportEvent.TeleportCause.PLUGIN);
                Text.send(player, message, placeholders);
            });
        }
    }

    private static void fill(World world, Piece piece, WeightedPicker<Material> picker, Map<Material, BlockData> data) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int x = piece.minX(); x <= piece.maxX(); x++) {
            for (int z = piece.minZ(); z <= piece.maxZ(); z++) {
                for (int y = piece.minY(); y <= piece.maxY(); y++) {
                    Material material = picker.pick(random.nextDouble());
                    BlockData target = data.get(material);
                    world.getBlockAt(x, y, z).setBlockData(target, false);
                }
            }
        }
    }

    static Queue<Piece> pieces(MineRegion region) {
        Queue<Piece> pieces = new ArrayDeque<>();
        for (int chunkX = region.minX() >> 4; chunkX <= region.maxX() >> 4; chunkX++) {
            int minX = Math.max(region.minX(), chunkX << 4);
            int maxX = Math.min(region.maxX(), (chunkX << 4) + 15);
            for (int chunkZ = region.minZ() >> 4; chunkZ <= region.maxZ() >> 4; chunkZ++) {
                int minZ = Math.max(region.minZ(), chunkZ << 4);
                int maxZ = Math.min(region.maxZ(), (chunkZ << 4) + 15);
                // Fill from the bottom up, so falling blocks like sand land on something.
                for (int minY = region.minY(); minY <= region.maxY(); minY += 16) {
                    int maxY = Math.min(region.maxY(), minY + 15);
                    pieces.add(new Piece(chunkX, chunkZ, minX, minY, minZ, maxX, maxY, maxZ));
                }
            }
        }
        return pieces;
    }

    record Piece(int chunkX, int chunkZ, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        int volume() {
            return (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        }
    }
}
