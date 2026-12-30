package com.jangnanyiye.createmineshaft.mining;

import com.jangnanyiye.createmineshaft.compat.ftsgeology.FtsGeologyCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;

/**
 * Chooses the fixed chunk range of a newly placed mine.
 *
 * <p>When FT's Geology is installed, a large outcrop body intersecting the mine's own chunk can
 * supply the region. Regardless of whether it is installed, the fallback is the 9x9 chunk square
 * centred on the mine's chunk. The resulting list is always ordered by chunk X then Z.</p>
 */
public final class RegionPlanner {

    public static final int FALLBACK_RADIUS_CHUNKS = 4;

    private RegionPlanner() {}

    public static SearchRegion plan(ServerLevel level, BlockPos machinePos) {
        if (ModList.get().isLoaded("fts_geology")) {
            SearchRegion region = FtsGeologyCompat.planRegion(level, machinePos);
            if (region != null) {
                return region;
            }
        }
        return fallback(machinePos);
    }

    /** The 9x9 chunk square used when no large FT's Geology outcrop is available. */
    public static SearchRegion fallback(BlockPos machinePos) {
        int machineChunkX = machinePos.getX() >> 4;
        int machineChunkZ = machinePos.getZ() >> 4;
        List<ChunkPos> chunks = new ArrayList<>(81);
        for (int cx = machineChunkX - FALLBACK_RADIUS_CHUNKS;
             cx <= machineChunkX + FALLBACK_RADIUS_CHUNKS; cx++) {
            for (int cz = machineChunkZ - FALLBACK_RADIUS_CHUNKS;
                 cz <= machineChunkZ + FALLBACK_RADIUS_CHUNKS; cz++) {
                chunks.add(new ChunkPos(cx, cz));
            }
        }
        return new SearchRegion(false, chunks);
    }
}
