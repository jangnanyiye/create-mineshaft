package com.jangnanyiye.createmineshaft;

import com.jangnanyiye.createmineshaft.storage.UnsignedAmounts;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UnsignedAmountsTest {

    @Test
    void insertsExtractAndCapsWithoutSignedOverflow() {
        long count = 0L;
        long accepted = UnsignedAmounts.accepted(count, 5L);
        assertEquals(5L, accepted);
        count += accepted;
        assertEquals(7L, UnsignedAmounts.accepted(count, 7L));

        count = Long.MAX_VALUE;
        assertEquals(Long.MAX_VALUE, UnsignedAmounts.accepted(count, Long.MAX_VALUE));
        count += Long.MAX_VALUE; // unsigned 2^64 - 2
        assertEquals(-2L, count);
        assertEquals(1L, UnsignedAmounts.accepted(count, 8L));
        count += 1L;
        assertEquals(-1L, count); // unsigned 2^64 - 1
        assertEquals(0L, UnsignedAmounts.accepted(count, 1L));
        assertEquals(0L, UnsignedAmounts.free(count));
    }

    @Test
    void extractsAndCapsDisplayCounts() {
        assertEquals(100L, UnsignedAmounts.taken(-101L, 100L));
        assertEquals(Long.MAX_VALUE, UnsignedAmounts.taken(-101L, Long.MAX_VALUE));
        assertEquals(3L, UnsignedAmounts.taken(9L, 3L));
        assertEquals(9L, UnsignedAmounts.taken(9L, 100L));
        assertEquals(0L, UnsignedAmounts.taken(0L, 1L));

        assertEquals(0, UnsignedAmounts.displayCount(0L, 64));
        assertEquals(9, UnsignedAmounts.displayCount(9L, 64));
        assertEquals(64, UnsignedAmounts.displayCount(100L, 64));
        assertEquals(64, UnsignedAmounts.displayCount(-1L, 64));
    }
}
