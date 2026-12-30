package com.jangnanyiye.createmineshaft.util;

import java.math.BigInteger;

/** Formats unsigned 64-bit item counts for the compact slot overlay and exact tooltips. */
public final class CountFormat {

    private static final String[] UNITS = {"", "K", "M", "G", "T", "P", "E"};
    private static final BigInteger THOUSAND = BigInteger.valueOf(1000L);

    private CountFormat() {}

    public static String exact(long count) {
        return Long.toUnsignedString(count);
    }

    /** At most six significant-width characters, e.g. {@code 12.3K} or {@code 18.4E}. */
    public static String compact(long count) {
        if (count == 0L) {
            return "0";
        }
        BigInteger value = new BigInteger(Long.toUnsignedString(count));
        if (value.compareTo(BigInteger.valueOf(10000L)) < 0) {
            return value.toString();
        }
        int unit = 1;
        BigInteger[] parts = value.divideAndRemainder(THOUSAND);
        while (parts[0].compareTo(THOUSAND) >= 0 && unit < UNITS.length - 1) {
            value = parts[0];
            parts = value.divideAndRemainder(THOUSAND);
            unit++;
        }
        BigInteger whole = parts[0];
        int tenth = parts[1].multiply(BigInteger.TEN).divide(THOUSAND).intValue();
        if (tenth >= 10) {
            whole = whole.add(BigInteger.ONE);
            tenth = 0;
        }
        if (whole.compareTo(THOUSAND) >= 0) {
            return whole.toString() + UNITS[unit];
        }
        return whole + "." + tenth + UNITS[unit];
    }

    /**
     * Slot-overlay form: no decimals, rounded to the nearest whole unit, at most four characters
     * for any unsigned 64-bit amount. This keeps the true count as close to the vanilla two-digit
     * size as possible while using the vanilla font size at full scale.
     */
    public static String slotCount(long count) {
        if (count == 0L) {
            return "0";
        }
        BigInteger value = new BigInteger(Long.toUnsignedString(count));
        if (value.compareTo(THOUSAND) < 0) {
            return value.toString();
        }
        int unit = 1;
        BigInteger divisor = THOUSAND;
        while (unit < UNITS.length - 1 && value.divide(divisor).compareTo(THOUSAND) >= 0) {
            divisor = divisor.multiply(THOUSAND);
            unit++;
        }
        BigInteger[] parts = value.divideAndRemainder(divisor);
        BigInteger whole = parts[0];
        if (parts[1].shiftLeft(1).compareTo(divisor) >= 0) {
            whole = whole.add(BigInteger.ONE);
        }
        if (whole.compareTo(THOUSAND) >= 0 && unit < UNITS.length - 1) {
            whole = whole.divide(THOUSAND);
            unit++;
        }
        return whole.toString() + UNITS[unit];
    }
}
