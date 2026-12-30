package com.jangnanyiye.createmineshaft.mining;

import com.jangnanyiye.createmineshaft.storage.MineStorage;
import net.minecraft.world.inventory.ContainerData;

/**
 * Sync channel from a mine to its open menu. Long counts are split into little-endian pairs of
 * integers; everything else is a small enum, percentage or status value. REMAINING and
 * TARGET_TOTAL are the completed and total chunk counts of the fixed search region. BUFFER_LO
 * carries the ten variant counts of the currently viewed ore page; PAGE/PAGE_COUNT identify that
 * page.
 */
public final class MineMenuData implements ContainerData {

    public static final int STATUS = 0;
    public static final int REMAINING = 1;
    public static final int TARGET_TOTAL = 2;
    public static final int VISIBLE_BUFFERS = 3;
    public static final int ACTIVE_BUFFERS = 4;
    public static final int FILLER_LO = 5;
    public static final int FILLER_HI = 6;
    public static final int BUFFER_LO = 7;
    public static final int BUFFER_STRIDE = 2;
    public static final int EXTRA_A = BUFFER_LO + MineStorage.PAGE_SIZE * BUFFER_STRIDE; // 27
    public static final int EXTRA_B = EXTRA_A + 1;
    public static final int PROGRESS = EXTRA_B + 1;
    public static final int FLAGS = PROGRESS + 1;
    public static final int PAGE = FLAGS + 1;
    public static final int PAGE_COUNT = PAGE + 1;
    public static final int SIZE = PAGE_COUNT + 1;

    private final IntGetter server;
    private final int[] values = new int[SIZE];

    public MineMenuData(IntGetter server) {
        this.server = server;
    }

    public MineMenuData() {
        this(null);
    }

    @Override
    public int get(int index) {
        if (index < 0 || index >= SIZE) {
            return 0;
        }
        return server != null ? server.get(index) : values[index];
    }

    @Override
    public void set(int index, int value) {
        if (server == null && index >= 0 && index < SIZE) {
            values[index] = value;
        }
    }

    @Override
    public int getCount() {
        return SIZE;
    }

    public int statusOrdinal() {
        return get(STATUS);
    }

    public MineStatus status() {
        return MineStatus.byOrdinal(get(STATUS));
    }

    public long fillerCount() {
        return pair(FILLER_LO);
    }

    public long bufferCount(int index) {
        return pair(BUFFER_LO + index * BUFFER_STRIDE);
    }

    public int visibleBuffers() {
        return get(VISIBLE_BUFFERS);
    }

    public int activeBuffers() {
        return get(ACTIVE_BUFFERS);
    }

    public int progressPermille() {
        return get(PROGRESS);
    }

    public boolean electric() {
        return (get(FLAGS) & 1) != 0;
    }

    /** Zero-based index of the ore page being viewed, or 0 when no page exists. */
    public int page() {
        return get(PAGE);
    }

    /** Number of ore pages currently containing at least one item. */
    public int pageCount() {
        return get(PAGE_COUNT);
    }

    private long pair(int lowIndex) {
        long low = get(lowIndex) & 0xFFFFFFFFL;
        long high = get(lowIndex + 1);
        return low | (high << 32);
    }

    @FunctionalInterface
    public interface IntGetter {
        int get(int index);
    }
}
