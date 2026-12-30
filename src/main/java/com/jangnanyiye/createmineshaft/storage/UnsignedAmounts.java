package com.jangnanyiye.createmineshaft.storage;

/** Small, dependency-free helpers for unsigned 64-bit item amounts. */
public final class UnsignedAmounts {

    private UnsignedAmounts() {}

    /** Free space remaining in a slot currently holding {@code current} items. */
    public static long free(long current) {
        return ~current;
    }

    /** Amount of a positive signed request that fits in the unused unsigned capacity. */
    public static long accepted(long current, long wanted) {
        if (wanted <= 0L) {
            return 0L;
        }
        long free = free(current);
        return Long.compareUnsigned(wanted, free) > 0 ? free : wanted;
    }

    /** Amount of a positive signed request that can be taken out of {@code current}. */
    public static long taken(long current, long wanted) {
        if (wanted <= 0L) {
            return 0L;
        }
        return Long.compareUnsigned(wanted, current) > 0 ? current : wanted;
    }

    /** Positive int count suitable for an ItemStack display or IItemHandler call. */
    public static int displayCount(long count, int limit) {
        if (count == 0L) {
            return 0;
        }
        return Long.compareUnsigned(count, limit) > 0 ? limit : (int) count;
    }
}
