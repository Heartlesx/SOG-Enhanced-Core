package com.extrarawstyle.sogcore.gtceu.recipe;

import java.util.function.IntPredicate;

public final class WireParallel {
    private WireParallel() {}

    // A fixed wiremill recipe scales consumables linearly and keeps its circuit.
    public static int largest(int proposed, IntPredicate fits) {
        if (proposed <= 1 || fits.test(proposed)) return proposed;
        if (!fits.test(1)) return 0;
        int low = 1;
        int high = proposed;
        while (high - low > 1) {
            int middle = low + (high - low) / 2;
            if (fits.test(middle)) low = middle;
            else high = middle;
        }
        return low;
    }
}
