package com.extrarawstyle.sogcore.gtceu.recipe;

import com.extrarawstyle.sogcore.diagnostics.Diagnostics;

import com.gregtechceu.gtceu.api.machine.trait.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

public final class Inputs {
    public static boolean shared(Object target) {
        if (target == null) return false;
        Class<?> type = target.getClass();
        return type == NotifiableItemStackHandler.class || type == NotifiableFluidTank.class;
    }

    public static boolean empty(Object target) {
        return target == null || (target instanceof InputSlot slot && slot.sec$empty());
    }

    private static boolean hasBuffer(List<?> handlers) {
        for (Object handler : handlers) {
            if (handler instanceof ProxyTarget || handler instanceof InputSlot) return true;
        }
        return false;
    }

    // Only filter the temporary view used by GTRecipeLookup.fromHolder.
    // Preserve order and every populated independent slot, including equal stacks.
    public static List<?> candidates(List<?> handlers) {
        if (handlers.size() < 2 || !hasBuffer(handlers)) {
            return handlers;
        }
        IdentityHashMap<Object, Boolean> seen = new IdentityHashMap<>();
        List<Object> filtered = null;
        int index = 0;
        int proxies = 0;
        int skipped = 0;
        for (Object handler : handlers) {
            // Resolve on each lookup so disconnects and rebinding take effect immediately.
            Object target = handler;
            if (handler instanceof ProxyTarget proxy) {
                proxies++;
                target = proxy.sec$inventory();
            }
            if (empty(target) || (shared(target) && seen.put(target, Boolean.TRUE) != null)) {
                if (handler instanceof ProxyTarget) skipped++;
                if (filtered == null) {
                    filtered = new ArrayList<>(handlers.subList(0, index));
                }
            } else if (filtered != null) {
                filtered.add(handler);
            }
            index++;
        }
        if (proxies > 0) Diagnostics.proxies(proxies, skipped);
        return filtered == null ? handlers : filtered;
    }
}
