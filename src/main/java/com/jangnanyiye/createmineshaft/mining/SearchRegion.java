package com.jangnanyiye.createmineshaft.mining;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The fixed set of chunks a mine works through after it is placed, in the exact order in which
 * they are to be traversed: chunk X ascending, then chunk Z ascending.
 */
public final class SearchRegion {

    private final boolean outcrop;
    private final List<ChunkPos> chunks;

    public SearchRegion(boolean outcrop, List<ChunkPos> chunks) {
        this.outcrop = outcrop;
        this.chunks = Collections.unmodifiableList(new ArrayList<>(chunks));
    }

    /** True when the range came from the nearest intersecting large OreOutcrops body. */
    public boolean outcrop() {
        return outcrop;
    }

    public List<ChunkPos> chunks() {
        return chunks;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Outcrop", outcrop);
        long[] packed = new long[chunks.size()];
        for (int i = 0; i < packed.length; i++) {
            packed[i] = chunks.get(i).toLong();
        }
        tag.putLongArray("Chunks", packed);
        return tag;
    }

    public static SearchRegion load(CompoundTag tag) {
        boolean outcrop = tag.getBoolean("Outcrop");
        List<ChunkPos> chunks = new ArrayList<>();
        for (long packed : tag.getLongArray("Chunks")) {
            chunks.add(new ChunkPos(packed));
        }
        return new SearchRegion(outcrop, chunks);
    }
}
