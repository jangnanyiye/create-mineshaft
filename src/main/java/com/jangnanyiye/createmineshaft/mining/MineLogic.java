package com.jangnanyiye.createmineshaft.mining;

import com.jangnanyiye.createmineshaft.config.MineConfig;
import com.jangnanyiye.createmineshaft.storage.MineStorage;
import com.jangnanyiye.createmineshaft.storage.OreKinds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Shared server-side mining state and behaviour for both mines.
 *
 * <p>On its first tick a mine fixes a {@link SearchRegion}: either the chunks of the nearest large
 * FT's Geology ore body that intersects the mine's chunk, or the 9x9 chunks around the mine. The
 * region is then traversed lazily in a strict total order:</p>
 *
 * <pre>chunk X ascending -> chunk Z ascending -> block Y ascending -> local X ascending -> local Z ascending</pre>
 *
 * <p>The current chunk and a small configurable look-ahead window are kept loaded with a private
 * chunk ticket. Only one chunk is scanned on a given tick, and only sections whose palette contains
 * an ore are visited. The cursor, region and work progress are saved to NBT; an interrupted
 * session rebuilds the current chunk's remaining ore queue in the same order.</p>
 */
public final class MineLogic {

    public enum Attempt {
        SUCCESS, NO_FILLER, BUFFER_FULL, WAIT
    }

    private static final int MAX_PER_TICK = 4;
    /** A private ticket type keeps this addon's lazy loading separate from vanilla forceloads. */
    private static final TicketType<BlockPos> SEARCH_TICKET =
            TicketType.create("create_mineshaft_search", Comparator.comparingLong(BlockPos::asLong));

    private final MineStorage storage = new MineStorage();
    /** Chunks held by this mine's ticket key. */
    private final Set<Long> heldTickets = new HashSet<>();

    private SearchRegion plan;
    private int chunkIndex;
    private boolean finished;
    /** Ore positions in the current chunk, already in (Y, local X, local Z) ascending order. */
    private ArrayDeque<BlockPos> currentOres;
    private double work;
    private MineStatus status = MineStatus.SEARCHING;
    private Runnable changed = () -> {};

    public MineLogic() {
        storage.setChangedListener(() -> changed.run());
    }

    public void setChangedListener(Runnable changed) {
        this.changed = changed == null ? () -> {} : changed;
    }

    private void changed() {
        changed.run();
    }

    public MineStorage storage() {
        return storage;
    }

    public double getWork() {
        return work;
    }

    public MineStatus status() {
        return status;
    }

    public int completedChunks() {
        return plan == null ? 0 : Math.min(chunkIndex, plan.chunks().size());
    }

    public int totalChunks() {
        return plan == null ? 0 : plan.chunks().size();
    }

    public boolean isOutcropRegion() {
        return plan != null && plan.outcrop();
    }

    /** Advances one server tick. */
    public void serverTick(ServerLevel level, BlockPos machinePos, boolean powered, boolean overStressed,
                           double workPerTick, double workCap) {
        if (plan == null && !finished) {
            plan = RegionPlanner.plan(level, machinePos);
            chunkIndex = 0;
            currentOres = null;
            finished = plan.chunks().isEmpty();
            changed();
        }
        if (finished || plan == null || chunkIndex >= plan.chunks().size()) {
            if (!finished) {
                finished = true;
                changed();
            }
            releaseTickets(level, machinePos);
            currentOres = null;
            status = MineStatus.REGION_DONE;
            return;
        }

        if (overStressed) {
            releaseForPause(level, machinePos);
            status = MineStatus.OVERSTRESSED;
            return;
        }
        if (!powered) {
            releaseForPause(level, machinePos);
            status = MineStatus.NO_POWER;
            return;
        }
        if (!storage.hasFiller()) {
            releaseForPause(level, machinePos);
            status = MineStatus.NO_FILLER;
            return;
        }

        updateTickets(level, machinePos);
        ChunkPos chunkPos = plan.chunks().get(chunkIndex);
        if (!level.getWorldBorder().isWithinBounds(chunkPos)) {
            completeCurrentChunk(level, machinePos);
            status = finished ? MineStatus.REGION_DONE : MineStatus.SEARCHING;
            return;
        }

        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkPos.x, chunkPos.z);
        if (chunk == null) {
            // The ticket starts background generation. If the current chunk is not ready yet this
            // tick, finish generating it synchronously rather than stalling the cursor forever.
            ChunkAccess access = level.getChunkSource().getChunk(chunkPos.x, chunkPos.z,
                    ChunkStatus.FULL, true);
            if (access instanceof LevelChunk levelChunk) {
                chunk = levelChunk;
            }
        }
        if (chunk == null) {
            status = MineStatus.LOADING;
            return;
        }

        if (currentOres == null) {
            currentOres = scanChunk(chunk, chunkPos);
            changed();
            if (currentOres.isEmpty()) {
                completeCurrentChunk(level, machinePos);
                status = finished ? MineStatus.REGION_DONE : MineStatus.SEARCHING;
                return;
            }
        }
        if (currentOres.isEmpty()) {
            completeCurrentChunk(level, machinePos);
            status = finished ? MineStatus.REGION_DONE : MineStatus.SEARCHING;
            return;
        }

        work = Math.min(work + Math.max(0.0, workPerTick), workCap);
        if (work < 1.0) {
            status = MineStatus.MINING;
            return;
        }

        int mined = 0;
        Attempt result = Attempt.WAIT;
        while (work >= 1.0 && mined < MAX_PER_TICK && currentOres != null && !currentOres.isEmpty()) {
            result = mineNext(level);
            if (result != Attempt.SUCCESS) {
                break;
            }
            work -= 1.0;
            mined++;
            if (currentOres.isEmpty()) {
                completeCurrentChunk(level, machinePos);
                break;
            }
        }

        if (finished) {
            status = MineStatus.REGION_DONE;
            return;
        }
        if (currentOres == null) {
            status = MineStatus.SEARCHING;
            return;
        }
        status = switch (result) {
            case NO_FILLER -> MineStatus.NO_FILLER;
            case BUFFER_FULL -> MineStatus.BUFFER_FULL;
            case WAIT, SUCCESS -> MineStatus.MINING;
        };
    }

    /**
     * Scans one loaded chunk in the traversal order Y ascending, then X ascending, then Z
     * ascending. Entire 16x16x16 sections are skipped when their palette has no ore.
     */
    private static ArrayDeque<BlockPos> scanChunk(LevelChunk chunk, ChunkPos chunkPos) {
        ArrayDeque<BlockPos> ores = new ArrayDeque<>();
        int baseX = chunkPos.getMinBlockX();
        int baseZ = chunkPos.getMinBlockZ();
        LevelChunkSection[] sections = chunk.getSections();
        for (int sectionY = chunk.getMinSection(); sectionY < chunk.getMaxSection(); sectionY++) {
            LevelChunkSection section = sections[chunk.getSectionIndexFromSectionY(sectionY)];
            if (section == null || section.hasOnlyAir()
                    || !section.maybeHas(OreVeinScanner::isOre)) {
                continue;
            }
            int baseY = sectionY << 4;
            for (int localY = 0; localY < 16; localY++) {
                int y = baseY + localY;
                for (int localX = 0; localX < 16; localX++) {
                    for (int localZ = 0; localZ < 16; localZ++) {
                        if (OreVeinScanner.isOre(section.getBlockState(localX, localY, localZ))) {
                            ores.addLast(new BlockPos(baseX + localX, y, baseZ + localZ));
                        }
                    }
                }
            }
        }
        return ores;
    }

    private Attempt mineNext(ServerLevel level) {
        if (currentOres == null || currentOres.isEmpty()) {
            return Attempt.WAIT;
        }
        BlockPos pos = currentOres.peekFirst();
        if (pos == null) {
            return Attempt.WAIT;
        }
        if (!level.isLoaded(pos)) {
            return Attempt.WAIT;
        }

        BlockState ore = level.getBlockState(pos);
        if (!OreVeinScanner.isOre(ore)) {
            currentOres.removeFirst();
            changed();
            return Attempt.SUCCESS;
        }
        if (!storage.hasFiller()) {
            return Attempt.NO_FILLER;
        }

        List<ItemStack> drops = OreVeinScanner.dropsFor(level, pos, ore);
        List<ItemStack> useful = new ArrayList<>();
        for (ItemStack drop : drops) {
            if (!drop.isEmpty()) {
                useful.add(drop);
            }
        }
        if (useful.isEmpty()) {
            // An ore-registered block whose loot table yields nothing is left in the ground.
            currentOres.removeFirst();
            changed();
            return Attempt.SUCCESS;
        }
        String kind = OreKinds.kindFor(ore);
        if (!storage.canAccept(useful, kind)) {
            return Attempt.BUFFER_FULL;
        }
        if (!(storage.filler().getPrototype().getItem() instanceof BlockItem fillerItem)) {
            return Attempt.NO_FILLER;
        }
        BlockState fill = fillerItem.getBlock().defaultBlockState();
        if (!fill.canSurvive(level, pos) || !Block.isShapeFullBlock(fill.getShape(level, pos))) {
            return Attempt.NO_FILLER;
        }

        // Replace first. If the world refuses the edit, no ore is deleted and no filler is
        // consumed. After success, the collected drops go into the matching ore buffers.
        if (!level.setBlock(pos, fill, Block.UPDATE_ALL)) {
            return Attempt.WAIT;
        }
        storage.consumeFiller(1L);
        boolean accepted = storage.addDrops(useful, kind);
        if (!accepted) {
            for (ItemStack drop : useful) {
                Block.popResource(level, pos, drop);
            }
        }
        currentOres.removeFirst();
        level.levelEvent(2001, pos, Block.getId(ore));
        changed();
        return Attempt.SUCCESS;
    }

    private void completeCurrentChunk(ServerLevel level, BlockPos machinePos) {
        chunkIndex++;
        currentOres = null;
        if (chunkIndex >= plan.chunks().size()) {
            finished = true;
            releaseTickets(level, machinePos);
            status = MineStatus.REGION_DONE;
        } else {
            status = MineStatus.SEARCHING;
            updateTickets(level, machinePos);
        }
        changed();
    }

    /** Releases tickets when the mine cannot work; the cursor stays where it was. */
    private void releaseForPause(ServerLevel level, BlockPos machinePos) {
        releaseTickets(level, machinePos);
        // The current chunk may unload while paused; rebuild its remaining queue on resume.
        currentOres = null;
    }

    private void updateTickets(ServerLevel level, BlockPos machinePos) {
        if (plan == null || finished || chunkIndex >= plan.chunks().size()) {
            releaseTickets(level, machinePos);
            return;
        }
        int prefetch = Math.max(0, MineConfig.PREFETCH_CHUNKS.get());
        int end = Math.min(plan.chunks().size(), chunkIndex + 1 + prefetch);
        Set<Long> wanted = new HashSet<>();
        for (int i = chunkIndex; i < end; i++) {
            wanted.add(plan.chunks().get(i).toLong());
        }

        List<Long> stale = new ArrayList<>();
        for (Long packed : heldTickets) {
            if (!wanted.contains(packed)) {
                stale.add(packed);
            }
        }
        for (long packed : stale) {
            level.getChunkSource().removeRegionTicket(SEARCH_TICKET, new ChunkPos(packed), 0, machinePos);
            heldTickets.remove(packed);
        }
        for (long packed : wanted) {
            if (heldTickets.add(packed)) {
                // Level 0 is a full-chunk ticket for exactly one chunk (no neighbours are loaded).
                level.getChunkSource().addRegionTicket(SEARCH_TICKET, new ChunkPos(packed), 0, machinePos);
            }
        }
    }

    /** Removes every chunk ticket this mine owns. Safe to call repeatedly and on chunk unload. */
    public void releaseTickets(ServerLevel level, BlockPos machinePos) {
        if (level == null || heldTickets.isEmpty()) {
            return;
        }
        for (long packed : new ArrayList<>(heldTickets)) {
            level.getChunkSource().removeRegionTicket(SEARCH_TICKET, new ChunkPos(packed), 0, machinePos);
        }
        heldTickets.clear();
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("Storage", storage.save(registries));
        if (plan != null) {
            tag.put("Region", plan.save());
        }
        tag.putInt("ChunkIndex", chunkIndex);
        tag.putBoolean("Finished", finished);
        tag.putDouble("Work", work);
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        storage.load(tag.getCompound("Storage"), registries);
        plan = tag.contains("Region") ? SearchRegion.load(tag.getCompound("Region")) : null;
        chunkIndex = plan == null ? 0
                : Math.max(0, Math.min(plan.chunks().size(), tag.getInt("ChunkIndex")));
        finished = plan != null && (tag.getBoolean("Finished") || plan.chunks().isEmpty()
                || chunkIndex >= plan.chunks().size());
        currentOres = null;
        heldTickets.clear();
        work = tag.getDouble("Work");
        status = finished ? MineStatus.REGION_DONE : MineStatus.SEARCHING;
    }
}
