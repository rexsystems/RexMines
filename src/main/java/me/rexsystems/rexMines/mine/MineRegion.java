package me.rexsystems.rexMines.mine;

/**
 * An inclusive block box in one world.
 */
public record MineRegion(String world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

    public static MineRegion of(String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        return new MineRegion(world,
                Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2),
                Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
    }

    public boolean contains(String worldName, int x, int y, int z) {
        return world.equals(worldName)
                && x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
    }

    /**
     * True when an entity box overlaps the mine, so a player whose head is inside
     * the blocks also counts as inside.
     */
    public boolean overlaps(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        return toX > minX && fromX < maxX + 1
                && toY > minY && fromY < maxY + 1
                && toZ > minZ && fromZ < maxZ + 1;
    }

    public boolean near(String worldName, double x, double y, double z, double radius) {
        if (!world.equals(worldName)) {
            return false;
        }
        double dx = Math.max(0D, Math.max(minX - x, x - (maxX + 1)));
        double dy = Math.max(0D, Math.max(minY - y, y - (maxY + 1)));
        double dz = Math.max(0D, Math.max(minZ - z, z - (maxZ + 1)));
        return dx * dx + dy * dy + dz * dz <= radius * radius;
    }

    public long volume() {
        return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
    }

    public int sizeX() {
        return maxX - minX + 1;
    }

    public int sizeY() {
        return maxY - minY + 1;
    }

    public int sizeZ() {
        return maxZ - minZ + 1;
    }

    public double centerX() {
        return (minX + maxX + 1) / 2D;
    }

    public double centerZ() {
        return (minZ + maxZ + 1) / 2D;
    }
}
