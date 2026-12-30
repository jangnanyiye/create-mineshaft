package com.jangnanyiye.createmineshaft.compat.ftsgeology;

import com.jeladastudios.ftsgeology.worldgen.OreOutcrops;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pure geometry checks for the fixed OreOutcrops-based search region. */
class FtsGeologyCompatTest {

    private static OreOutcrops.Body porphyry(int x, int z, double radius) {
        return new OreOutcrops.Body(OreOutcrops.Kind.PORPHYRY, x, z, 64, 0L, radius, 64,
                0, 0.0, 0.0, 0.0, 0.0);
    }

    private static OreOutcrops.Body reef(int x, int z, int half, double vx, double vz) {
        return new OreOutcrops.Body(OreOutcrops.Kind.REEF, x, z, 64, 0L, 0.0, 64,
                half, vx, vz, 2.0, 0.0);
    }

    @Test
    void porphyryFootprintCoversTheIntersectingChunksInXThenZOrder() {
        // radius 12 -> reach 18. The four extreme corners are outside the circle, but the
        // edge chunks touching it remain inside this deliberately generous footprint.
        OreOutcrops.Body body = porphyry(0, 0, 12.0);
        List<ChunkPos> chunks = FtsGeologyCompat.chunksCoveredBy(body);

        List<ChunkPos> expected = new ArrayList<>();
        for (int cx = -2; cx <= 1; cx++) {
            for (int cz = -2; cz <= 1; cz++) {
                boolean xNear = cx == -2 || cx == 1;
                boolean zNear = cz == -2 || cz == 1;
                if (!(xNear && zNear)) {
                    expected.add(new ChunkPos(cx, cz));
                }
            }
        }

        assertEquals(expected, chunks);
        assertEquals(expected, chunks.stream()
                .sorted(Comparator.comparingInt((ChunkPos chunk) -> chunk.x)
                        .thenComparingInt(chunk -> chunk.z))
                .toList());
        assertTrue(chunks.contains(new ChunkPos(-2, -1)));
        assertTrue(chunks.contains(new ChunkPos(1, 0)));
        assertFalse(chunks.contains(new ChunkPos(-2, -2)));
    }

    @Test
    void reefFootprintUsesItsRotatedAlongAndAcrossExtents() {
        // half 30, thick 2, lean 0 -> reach 38, so the public footprint is x[-30,30], z[-8,8].
        OreOutcrops.Body body = reef(0, 0, 30, 1.0, 0.0);
        List<ChunkPos> chunks = FtsGeologyCompat.chunksCoveredBy(body);
        List<ChunkPos> expected = new ArrayList<>();
        for (int cx = -2; cx <= 1; cx++) {
            for (int cz = -1; cz <= 0; cz++) {
                expected.add(new ChunkPos(cx, cz));
            }
        }
        assertEquals(expected, chunks);
        assertFalse(chunks.contains(new ChunkPos(-3, 0)));
        assertFalse(chunks.contains(new ChunkPos(2, 0)));
        assertFalse(chunks.contains(new ChunkPos(0, -2)));
        assertFalse(chunks.contains(new ChunkPos(0, 1)));
    }

    @Test
    void rotatedReefStillCoversTheChunkContainingItsAnchor() {
        OreOutcrops.Body body = reef(20, -35, 40, Math.cos(0.7), Math.sin(0.7));
        List<ChunkPos> chunks = FtsGeologyCompat.chunksCoveredBy(body);
        assertTrue(chunks.contains(new ChunkPos(1, -3)));
        assertEquals(chunks.stream()
                .sorted(Comparator.comparingInt((ChunkPos chunk) -> chunk.x)
                        .thenComparingInt(chunk -> chunk.z))
                .toList(), chunks);
        for (int i = 1; i < chunks.size(); i++) {
            ChunkPos previous = chunks.get(i - 1);
            ChunkPos current = chunks.get(i);
            assertTrue(previous.x < current.x
                    || previous.x == current.x && previous.z < current.z);
        }
    }

    @Test
    void distanceIsMeasuredToThePublicFootprint() {
        OreOutcrops.Body porphyry = porphyry(0, 0, 12.0);
        assertEquals(0.0, FtsGeologyCompat.distanceToFootprint(porphyry, 0.0, 0.0), 1.0E-9);
        // reach() is the conservative public footprint: ceil(12 * 1.35) + 1 = 18.
        assertEquals(0.0, FtsGeologyCompat.distanceToFootprint(porphyry, 18.0, 0.0), 1.0E-9);
        assertEquals(2.0, FtsGeologyCompat.distanceToFootprint(porphyry, 20.0, 0.0), 1.0E-9);

        OreOutcrops.Body reef = reef(0, 0, 30, 1.0, 0.0);
        assertEquals(0.0, FtsGeologyCompat.distanceToFootprint(reef, 30.0, 8.0), 1.0E-9);
        assertEquals(2.0, FtsGeologyCompat.distanceToFootprint(reef, 0.0, 10.0), 1.0E-9);
        assertEquals(5.0, FtsGeologyCompat.distanceToFootprint(reef, 35.0, 0.0), 1.0E-9);
        assertEquals(Math.hypot(10.0, 6.0),
                FtsGeologyCompat.distanceToFootprint(reef, 40.0, 14.0), 1.0E-9);
    }
}
