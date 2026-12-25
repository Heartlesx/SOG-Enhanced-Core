package com.extrarawstyle.sogcore.mixin.gtceu.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.*;
import com.gregtechceu.gtceu.api.machine.trait.*;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.ingredient.*;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.extrarawstyle.sogcore.gtceu.recipe.BusSimulation;
import com.extrarawstyle.sogcore.mixin.gtceu.recipe.Flow.*;
import java.util.*;
import net.minecraft.world.item.crafting.Ingredient;

public class BusTest extends RunnerMixin implements LocalRef<BusSimulation> {
    static final ItemRecipeCapability ITEM = ItemRecipeCapability.CAP;
    static final FluidRecipeCapability FLUID = FluidRecipeCapability.CAP;
    static final Map<RecipeCapability<?>,List<Object>> inputs = Map.of(
            ITEM,List.of(new SizedIngredient(new Ingredient()),new IntCircuitIngredient()),
            FLUID,List.of(new FluidIngredient()));
    BusSimulation cache;
    public BusSimulation get() { return cache; }
    public void set(BusSimulation value) { cache = value; }

    static RecipeHandlerList group(Object[] source, int items, int fluids) {
        var group = new RecipeHandlerList();
        var a = new Slot();
        var b = new Slot();
        a.stock = items;
        b.stock = fluids;
        group.inputs.put(ITEM,List.of(Layout.link(source[0],0),Layout.link(source[1],0),Layout.link(a,0)));
        group.inputs.put(FLUID,List.of(Layout.link(source[2],0),Layout.link(b,0)));
        return group;
    }

    static Object[] source() {
        return new Object[]{new NotifiableItemStackHandler(),new NotifiableItemStackHandler(),new NotifiableFluidTank()};
    }

    static void compare(int width,int count,int active) throws Exception {
        var method = RunnerMixin.class.getDeclaredMethod("sec$simulateBus", RecipeHandlerList.class,
                IO.class,GTRecipe.class,Map.class,boolean.class,Operation.class,Map.class,LocalRef.class);
        method.setAccessible(true);
        var test = new BusTest();
        int[] calls = {0};
        Operation<Map<RecipeCapability<?>,List<Object>>> original = args -> {
            calls[0]++;
            var bus = (RecipeHandlerList)args[0];
            Slot item = (Slot)((Link)bus.inputs.get(ITEM).get(2)).target;
            Slot fluid = (Slot)((Link)bus.inputs.get(FLUID).get(1)).target;
            if (item.stock == 0 || fluid.stock == 0) return inputs;
            if (!(boolean)args[4]) {
                --item.stock;
                --fluid.stock;
            }
            return Map.of();
        };
        Object[] shared = null;
        for (int i=0;i<width*count;i++) {
            if (i%width==0) shared=source();
            var group = group(shared, i==active || i==active-2 ? 1:0, i==active || i==active-1 ? 1:0);
            var result = (Map<?,?>)method.invoke(test,group,IO.IN,null,inputs,true,original,Map.of(),test);
            assert result.isEmpty()==(i==active);
            if (result.isEmpty()) {
                Slot item = (Slot)((Link)group.inputs.get(ITEM).get(2)).target;
                Slot fluid = (Slot)((Link)group.inputs.get(FLUID).get(1)).target;
                assert item.stock==1 && fluid.stock==1;
                method.invoke(test,group,IO.IN,null,inputs,false,original,Map.of(),test);
                assert item.stock==0 && fluid.stock==0;
                break;
            }
        }
        if (active==-1) assert calls[0]==count;
        if (active==-1 || active==width*count-1)
            System.out.println("groups="+width*count+" winner="+active+" simulations="+(calls[0]-(active>=0?1:0)));
    }

    public static void main(String[] args) throws Exception {
        for (int i=-1;i<162;i++) compare(27,6,i);
        for (int i=-1;i<216;i++) compare(72,3,i);
        Object[] shared=source();
        var first=group(shared,0,0);
        var cache=new BusSimulation(inputs,Map.of());
        assert cache.previousFailure(first)==null;
        cache.remember(inputs);
        assert cache.previousFailure(group(shared,0,0))==inputs;
        for (int i=0;i<3;i++) {
            shared[i]=source()[i];
            assert cache.previousFailure(group(shared,0,0))==null;
            cache.remember(inputs);
        }
        assert cache.previousFailure(new RecipeHandlerList())==null;
        cache.remember(inputs);
        assert cache.previousFailure(group(shared,0,0))==null;
        for (var fallback : List.of(
                new BusSimulation(inputs,Map.of(RecipeHandlerGroupDistinctness.BYPASS_DISTINCT,List.of(first))),
                new BusSimulation(Map.of(ITEM,List.of(new SizedIngredient(new Ingredient(){}))),Map.of()),
                new BusSimulation(Map.of(FLUID,List.of(new FluidIngredient(){})),Map.of()))) {
            assert fallback.previousFailure(first)==null;
            fallback.remember(inputs);
            assert fallback.previousFailure(first)==null;
        }
        System.out.println("PASS 380 scans, partial slots, consumption, bypass, custom ingredients, source changes");
    }
}
