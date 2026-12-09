package org.sylvarion.nexoutilities;

public final class VariationRange {
    private VariationRange() {}

    public static int capacity(int first, int last) {
        int capacity = Math.toIntExact((long) last - Math.max(1, first) + 1);
        if (capacity <= 0) throw new IllegalArgumentException("Invalid variation range: " + first + ".." + last);
        return capacity;
    }
}
