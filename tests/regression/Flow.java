package com.extrarawstyle.sogcore.mixin.gtceu.recipe;
import com.gregtechceu.gtceu.api.capability.recipe.*;
import com.gregtechceu.gtceu.api.machine.trait.*;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.extrarawstyle.sogcore.gtceu.recipe.*;
import java.util.*;
import java.lang.reflect.Method;

public class Flow extends HandlerListMixin {
    static class Pair implements LocalRef<Object[]> {
        Object[] data;
        public Object[] get(){return data;}
        public void set(Object[] value){data=value;}
    }
    static class Cache implements LocalRef<IdentityHashMap<Object,List<Object>>> {
        IdentityHashMap<Object,List<Object>> data;
        public IdentityHashMap<Object,List<Object>> get(){return data;}
        public void set(IdentityHashMap<Object,List<Object>> value){data=value;}
    }
    static class Slot implements InputSlot {
        int stock;
        public boolean sec$empty(){return stock==0;}
    }
    static class Link implements ProxyTarget, IRecipeHandler<Integer> {
        Object target;
        int calls;
        int reads;
        List<Object> contents = List.of();
        public List<Object> getContents() { reads++; return contents; }
        public Object sec$inventory(){return target;}
        public List<Integer> handleRecipe(IO io, GTRecipe recipe,List<Integer> remaining,boolean simulate){
            calls++;
            if(io==IO.IN && target instanceof Slot slot && slot.stock>0) {
                if(!simulate) slot.stock--;
                return null;
            }
            return remaining;
        }
    }
    static void groups() throws Exception {
        Method include = ParallelInputsMixin.class.getDeclaredMethod("sec$include", RecipeHandlerList.class,
                RecipeCapability.class, Operation.class, LocalRef.class, LocalRef.class);
        include.setAccessible(true);
        Operation<Boolean> present = ignored -> true;
        var item = new RecipeCapability<>();
        var fluid = new RecipeCapability<>();
        var circuit = new Link();
        circuit.target = new NotifiableItemStackHandler();
        var shared = new Link();
        shared.target = new NotifiableItemStackHandler();
        var tank = new Link();
        tank.target = new NotifiableFluidTank();
        var itemCache = new Cache();
        var fluidCache = new Cache();
        var itemPair = new Pair();
        var fluidPair = new Pair();
        int items=0, fluids=0;
        var group = new RecipeHandlerList();
        for (int i=0; i<216; i++) {
            var a = new Link();
            var b = new Link();
            var slot = new Slot();
            if (i==10 || i==209) slot.stock=1;
            a.target = slot;
            b.target = new Slot();
            group.inputs.put(item,List.of(circuit, shared, a));
            group.inputs.put(fluid,List.of(tank,b));
            if ((boolean)include.invoke(null,group,item,present,itemCache,itemPair)) items++;
            if ((boolean)include.invoke(null,group,fluid,present,fluidCache,fluidPair)) fluids++;
        }
        assert items==2 && fluids==0;
        assert circuit.reads==1 && shared.reads==1 && tank.reads==1;
        tank.contents=List.of("hydrogen");
        assert (boolean)include.invoke(null,group,fluid,present,new Cache(),new Pair());
        assert !(boolean)include.invoke(null,group,item,present,new Cache(),new Pair());
        shared.contents=List.of("platinum");
        assert (boolean)include.invoke(null,group,item,present,new Cache(),new Pair());
        shared.contents=List.of();
        circuit.contents=List.of("circuit");
        assert (boolean)include.invoke(null,group,item,present,new Cache(),new Pair());
        circuit.contents=List.of();
        group.group=null;
        assert (boolean)include.invoke(null,group,item,present,new Cache(),new Pair());
        System.out.println("PASS 216 groups: 2 item, 0 fluid. Shared catalyst, circuit, fluid and non-distinct fallback passed");
    }
    public static void main(String[] args) throws Exception {
        groups();
        var flow = new Flow();
        var handle = HandlerListMixin.class.getDeclaredMethod("sec$handle", IRecipeHandler.class,IO.class,GTRecipe.class,List.class,boolean.class);
        handle.setAccessible(true);
        var read = ParallelInputsMixin.class.getDeclaredMethod("sec$read", IRecipeHandler.class,Operation.class,LocalRef.class);
        read.setAccessible(true);
        var remaining = List.of(1);
        var link = new Link();
        var slot = new Slot();
        for(Object target : new Object[]{null,slot}) {
            link.target=target;
            for(boolean simulate : new boolean[]{true,false}) {
                assert handle.invoke(flow,link,IO.IN,null,remaining,simulate)==remaining;
            }
        }
        assert link.calls==0;
        handle.invoke(flow,link,IO.OUT,null,remaining,false);
        assert link.calls==1;
        slot.stock=1;
        assert handle.invoke(flow,link,IO.IN,null,remaining,true)==null;
        assert slot.stock==1;
        assert handle.invoke(flow,link,IO.IN,null,remaining,false)==null;
        assert slot.stock==0;
        int[] reads={0};
        Operation<List<Object>> original=arguments->List.of(++reads[0]);
        for(Object target : new Object[]{new NotifiableItemStackHandler(),new NotifiableFluidTank()}) {
            var cache = new Cache();
            int start=reads[0];
            for(int i=0;i<72;i++){
                var proxy=new Link();
                proxy.target=target;
                assert read.invoke(null,proxy,original,cache).equals(List.of(start+1));
            }
            assert reads[0]==start+1;
            link.target=target;
            handle.invoke(flow,link,IO.IN,null,remaining,true);
            assert read.invoke(null,link,original,new Cache()).equals(List.of(start+2));
            link.target=target.getClass().getConstructor().newInstance();
            assert read.invoke(null,link,original,cache).equals(List.of(start+3));
            link.target=slot;
            assert read.invoke(null,link,original,cache).equals(List.of());
            slot.stock=1;
            assert read.invoke(null,link,original,cache).equals(List.of(start+4));
            slot.stock=0;
        }
        assert link.calls==5;
        System.out.println("PASS: disconnect, empty, simulate, consume, output, catalyst, 72 proxies, independent inventories, rebind, refill");
    }
}
