package com.extrarawstyle.sogcore.gtceu.ae2;

import it.unimi.dsi.fastutil.objects.Object2LongMap;

public final class FluidOutputBuffer {
    private FluidOutputBuffer() {}

    public static <K> int fill(Object2LongMap<K> storage, K key, int requested, boolean execute) {
        if (requested <= 0) return 0;
        long stored = storage.getOrDefault(key, 0L);
        if (stored < 0) return 0;

        // Only the amount transferred in this Forge call must fit in an int.
        int accepted = (int) Math.min(Long.MAX_VALUE - stored, requested);
        if (execute && accepted > 0) {
            storage.put(key, stored + accepted);
        }
        return accepted;
    }
}
