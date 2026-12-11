package me.rexsystems.rexMines.mine;

import org.junit.jupiter.api.Test;

import java.util.Queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MineRegionTest {

    @Test
    void cornersAreSortedAndInclusive() {
        MineRegion region = MineRegion.of("world", 10, 70, -5, 0, 60, 5);
        assertEquals(0, region.minX());
        assertEquals(10, region.maxX());
        assertEquals(11 * 11 * 11, region.volume());
        assertTrue(region.contains("world", 10, 70, 5));
        assertTrue(region.contains("world", 0, 60, -5));
        assertFalse(region.contains("world", 11, 65, 0));
        assertFalse(region.contains("nether", 5, 65, 0));
    }

    @Test
    void playerStandingOnTopIsNotInside() {
        MineRegion region = MineRegion.of("world", 0, 60, 0, 9, 69, 9);
        assertFalse(region.overlaps(4.7, 70, 4.7, 5.3, 71.8, 5.3));
        assertTrue(region.overlaps(4.7, 69.5, 4.7, 5.3, 71.3, 5.3));
    }

    @Test
    void piecesCoverEveryBlockOnce() {
        MineRegion region = MineRegion.of("world", -20, 0, 5, 40, 40, 33);
        Queue<MineResetter.Piece> pieces = MineResetter.pieces(region);
        long total = 0;
        for (MineResetter.Piece piece : pieces) {
            assertEquals(piece.minX() >> 4, piece.chunkX());
            assertEquals(piece.maxX() >> 4, piece.chunkX());
            assertEquals(piece.minZ() >> 4, piece.chunkZ());
            assertEquals(piece.maxZ() >> 4, piece.chunkZ());
            assertTrue(piece.maxY() - piece.minY() < 16);
            total += piece.volume();
        }
        assertEquals(region.volume(), total);
    }
}
