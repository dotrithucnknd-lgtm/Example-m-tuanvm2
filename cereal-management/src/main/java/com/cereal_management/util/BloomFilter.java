package com.cereal_management.util;

import java.util.BitSet;

public final class BloomFilter {
    private final BitSet bits;
    private final int bitSize;
    private final int hashFunctions;

    private BloomFilter(int bitSize, int hashFunctions) {
        this.bits = new BitSet(bitSize);
        this.bitSize = bitSize;
        this.hashFunctions = hashFunctions;
    }

    public static BloomFilter create(int expectedInsertions, double falsePositiveRate) {
        int safeExpected = Math.max(1, expectedInsertions);
        double safeFpp = (falsePositiveRate > 0.0 && falsePositiveRate < 1.0) ? falsePositiveRate : 0.01;
        int bitSize = (int) Math.ceil(-safeExpected * Math.log(safeFpp) / (Math.log(2) * Math.log(2)));
        int hashFunctions = (int) Math.ceil((bitSize / (double) safeExpected) * Math.log(2));
        return new BloomFilter(Math.max(1, bitSize), Math.max(1, hashFunctions));
    }

    public void add(String value) {
        if (value == null) {
            return;
        }
        for (int i = 0; i < hashFunctions; i++) {
            bits.set(indexFor(value, i));
        }
    }

    public boolean mightContain(String value) {
        if (value == null) {
            return false;
        }
        for (int i = 0; i < hashFunctions; i++) {
            if (!bits.get(indexFor(value, i))) {
                return false;
            }
        }
        return true;
    }

    private int indexFor(String value, int i) {
        int h1 = value.hashCode();
        int h2 = Integer.rotateLeft(h1, 16) ^ 0x5bd1e995;
        long combined = (h1 & 0xffffffffL) + ((long) i * (h2 & 0xffffffffL));
        return (int) ((combined & 0x7fffffffL) % bitSize);
    }
}
