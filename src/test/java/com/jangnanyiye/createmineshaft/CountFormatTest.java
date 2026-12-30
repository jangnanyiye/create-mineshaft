package com.jangnanyiye.createmineshaft;

import com.jangnanyiye.createmineshaft.util.CountFormat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CountFormatTest {

    @Test
    void exactUsesUnsignedDecimal() {
        assertEquals("0", CountFormat.exact(0L));
        assertEquals("18446744073709551615", CountFormat.exact(-1L));
        assertEquals("9223372036854775808", CountFormat.exact(Long.MIN_VALUE));
    }

    @Test
    void compactKeepsSmallNumbersAndUsesBinarySafeSuffixes() {
        assertEquals("0", CountFormat.compact(0L));
        assertEquals("9999", CountFormat.compact(9999L));
        assertEquals("10.0K", CountFormat.compact(10_000L));
        assertEquals("12.3K", CountFormat.compact(12_345L));
        assertEquals("1.0M", CountFormat.compact(1_000_000L));
        assertEquals("9.2E", CountFormat.compact(Long.MAX_VALUE));
        assertEquals("18.4E", CountFormat.compact(-1L));
    }

    @Test
    void slotCountUsesNoDecimalsAndRoundsToWholeUnits() {
        assertEquals("0", CountFormat.slotCount(0L));
        assertEquals("950", CountFormat.slotCount(950L));
        assertEquals("1K", CountFormat.slotCount(1000L));
        assertEquals("10K", CountFormat.slotCount(9500L));
        assertEquals("12K", CountFormat.slotCount(12_345L));
        assertEquals("100K", CountFormat.slotCount(99_950L));
        assertEquals("999K", CountFormat.slotCount(999_499L));
        assertEquals("1M", CountFormat.slotCount(999_500L));
        assertEquals("9E", CountFormat.slotCount(Long.MAX_VALUE));
        assertEquals("18E", CountFormat.slotCount(-1L));
    }
}
