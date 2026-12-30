package com.jangnanyiye.createmineshaft.compat.ftsgeology;

import com.jeladastudios.ftsgeology.instrument.RockTypes;
import com.jeladastudios.ftsgeology.worldgen.OreBodyBlocks;
import com.jeladastudios.ftsgeology.worldgen.OreOutcrops;
import com.jangnanyiye.createmineshaft.mining.SearchRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Every direct reference to FT's Geology is kept in this class. The rest of the mod only calls it
 * after checking that {@code fts_geology} is loaded, so Create: Mineshaft still runs without it.
 */
public final class FtsGeologyCompat {

    public static final int OUTCROP_QUERY_REACH = 256;
    public static final double EPSILON = 1.0E-9;

    private FtsGeologyCompat() {}

    /** FT's Geology's own ore classification, including its minerals that are not in c:ores. */
    public static boolean isOre(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        return RockTypes.display(state) == RockTypes.Rock.ORE && !OreBodyBlocks.carried(state);
    }

    /**
     * Returns the fixed region of the nearest large outcrop body intersecting the mine's chunk,
     * or null when the world has no active OreOutcrops body for this machine.
     */
    public static SearchRegion planRegion(ServerLevel level, BlockPos machinePos) {
        if (!OreOutcrops.active(level)) {
            return null;
        }
        int machineChunkX = machinePos.getX() >> 4;
        int machineChunkZ = machinePos.getZ() >> 4;
        int centerBlockX = (machineChunkX << 4) + 8;
        int centerBlockZ = (machineChunkZ << 4) + 8;
        OreOutcrops.Body best = null;
        double bestEdgeDistance = Double.MAX_VALUE;
        double bestAnchorDistance = Double.MAX_VALUE;

        for (OreOutcrops.Body body : OreOutcrops.near(level, centerBlockX, centerBlockZ,
                OUTCROP_QUERY_REACH)) {
            if (!intersectsChunk(body, machineChunkX, machineChunkZ)) {
                continue;
            }
            double mx = machinePos.getX() + 0.5;
            double mz = machinePos.getZ() + 0.5;
            double edgeDistance = distanceToFootprint(body, mx, mz);
            double anchorDistance = Math.hypot(body.x() - mx, body.z() - mz);
            if (edgeDistance < bestEdgeDistance - EPSILON
                    || (Math.abs(edgeDistance - bestEdgeDistance) <= EPSILON
                    && anchorDistance < bestAnchorDistance)) {
                best = body;
                bestEdgeDistance = edgeDistance;
                bestAnchorDistance = anchorDistance;
            }
        }

        if (best == null) {
            return null;
        }
        List<ChunkPos> covered = chunksCoveredBy(best);
        return covered.isEmpty() ? null : new SearchRegion(true, covered);
    }

    /**
     * Whether the public footprint of a large body reaches a chunk. The test is deliberately a
     * safe superset: it may include the odd edge chunk whose generated shape barely misses, but it
     * will not omit a chunk that contains part of the body.
     */
    public static boolean intersectsChunk(OreOutcrops.Body body, int chunkX, int chunkZ) {
        double minX = chunkX << 4;
        double maxX = minX + 15.0;
        double minZ = chunkZ << 4;
        double maxZ = minZ + 15.0;

        if (body.kind() == OreOutcrops.Kind.PORPHYRY) {
            double radius = body.reach();
            double dx = body.x() < minX ? minX - body.x() : body.x() > maxX ? body.x() - maxX : 0.0;
            double dz = body.z() < minZ ? minZ - body.z() : body.z() > maxZ ? body.z() - maxZ : 0.0;
            return dx * dx + dz * dz <= radius * radius + EPSILON;
        }

        double half = body.half();
        double across = Math.max(0.0, body.reach() - body.half());
        double minAlong = Double.POSITIVE_INFINITY;
        double maxAlong = Double.NEGATIVE_INFINITY;
        double minAcross = Double.POSITIVE_INFINITY;
        double maxAcross = Double.NEGATIVE_INFINITY;
        // The along/across coordinates are linear in x and z, so the extrema over a chunk's
        // rectangle occur at its four corners.
        for (double x : new double[]{minX, maxX}) {
            for (double z : new double[]{minZ, maxZ}) {
                double dx = x - body.x();
                double dz = z - body.z();
                double along = dx * body.vx() + dz * body.vz();
                double side = -dx * body.vz() + dz * body.vx();
                minAlong = Math.min(minAlong, along);
                maxAlong = Math.max(maxAlong, along);
                minAcross = Math.min(minAcross, side);
                maxAcross = Math.max(maxAcross, side);
            }
        }
        return minAlong <= half + EPSILON && maxAlong >= -half - EPSILON
                && minAcross <= across + EPSILON && maxAcross >= -across - EPSILON;
    }

    /** Horizontal distance from a point to the body's public footprint. */
    public static double distanceToFootprint(OreOutcrops.Body body, double x, double z) {
        double dx = x - body.x();
        double dz = z - body.z();
        if (body.kind() == OreOutcrops.Kind.PORPHYRY) {
            return Math.max(0.0, Math.hypot(dx, dz) - body.reach());
        }
        double along = dx * body.vx() + dz * body.vz();
        double across = -dx * body.vz() + dz * body.vx();
        double beyondAlong = Math.max(0.0, Math.abs(along) - body.half());
        double beyondAcross = Math.max(0.0, Math.abs(across) - Math.max(0.0, body.reach() - body.half()));
        return Math.hypot(beyondAlong, beyondAcross);
    }

    /** All chunks touched by the body's public footprint, sorted by chunk X then chunk Z. */
    public static List<ChunkPos> chunksCoveredBy(OreOutcrops.Body body) {
        int reach = Math.max(1, body.reach());
        int minCx = Math.floorDiv(body.x() - reach, 16);
        int maxCx = Math.floorDiv(body.x() + reach, 16);
        int minCz = Math.floorDiv(body.z() - reach, 16);
        int maxCz = Math.floorDiv(body.z() + reach, 16);
        List<ChunkPos> chunks = new ArrayList<>();
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                if (intersectsChunk(body, cx, cz)) {
                    chunks.add(new ChunkPos(cx, cz));
                }
            }
        }
        return chunks;
    }
}
