package com.extrarawstyle.sogcore.mixin.gtceu.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.machine.trait.*;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.*;
import java.lang.reflect.Method;
import java.lang.management.ManagementFactory;
import com.extrarawstyle.sogcore.mixin.gtceu.recipe.Flow.*;

public class Layout {
    static final Method include = Arrays.stream(ParallelInputsMixin.class.getDeclaredMethods())
            .filter(m -> m.getName().equals("sec$include")).findFirst().orElseThrow();
    static final RecipeCapability<Integer> cap = new RecipeCapability<>();
    static final Operation<Boolean> present = ignored -> true;
    static final boolean optimized = include.getParameterCount() == 5;
    static Link link(Object target, int amount) {
        Link link = new Link();
        link.target = target;
        if (amount > 0) link.contents = List.of(amount);
        return link;
    }
    static List<RecipeHandlerList> layout(int width, boolean fluid, int active) {
        List<RecipeHandlerList> groups = new ArrayList<>();
        int[] circuits = width == 27 ? new int[]{13,15,16,12,14,5} : new int[]{2,0,1};
        for (int circuit : circuits) {
            Object board = new NotifiableItemStackHandler();
            Object shared = fluid ? new NotifiableFluidTank() : new NotifiableItemStackHandler();
            for (int i=0; i<width; i++) {
                var group = new RecipeHandlerList();
                var slot = new Slot();
                int index = groups.size();
                if ((index * 37 + 11) % (width * circuits.length) < active) slot.stock = index+1;
                var input = link(slot,slot.stock);
                group.inputs.put(cap,fluid ? List.of(link(shared,1000),input)
                        : List.of(link(board,circuit),link(shared,0),input));
                groups.add(group);
            }
        }
        return groups;
    }
    static long run(List<RecipeHandlerList> groups, boolean verify) throws Exception {
        Object[] args = Arrays.copyOf(new Object[]{null,cap,present,new Cache(),new Pair()},include.getParameterCount());
        int count=0;
        Set<List<Object>> expected = new LinkedHashSet<>(), actual = new LinkedHashSet<>();
        for (var group : groups) {
            args[0]=group;
            boolean keep = (boolean)include.invoke(null,args);
            if (keep) count++;
            if (!verify) continue;
            List<Object> contents = new ArrayList<>();
            for (var handler : group.inputs.get(cap)) contents.addAll(((Link)handler).contents);
            if (!contents.isEmpty()) expected.add(contents);
            if (keep) actual.add(contents);
        }
        assert new ArrayList<>(expected).equals(new ArrayList<>(actual));
        return count;
    }
    public static void main(String[] args) throws Exception {
        include.setAccessible(true);
        var bean = (com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
        for (int width : new int[]{27,72}) {
            for (boolean fluid : new boolean[]{false,true}) {
                for (int active : new int[]{0,1,2,8,32,width==27?162:216}) {
                    var groups = layout(width,fluid,active);
                    long retained = run(groups,true);
                    if (active!=2 && active!=0) continue;
                    for (int i=0;i<3000;i++) run(groups,false);
                    long bytes=bean.getCurrentThreadAllocatedBytes();
                    long start=System.nanoTime(), sum=0;
                    for (int i=0;i<10000;i++) sum+=run(groups,false);
                    long elapsed=System.nanoTime()-start;
                    bytes=bean.getCurrentThreadAllocatedBytes()-bytes;
                    assert sum==retained*10000;
                    System.out.printf("SEC width=%d fluid=%s active=%d kept=%d ns=%d bytes=%d%n",
                            width,fluid,active,retained,elapsed/10000,bytes/10000);
                }
            }
        }
    }
}
