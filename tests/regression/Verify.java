import com.extrarawstyle.sogcore.gtceu.recipe.*;
import com.extrarawstyle.sogcore.gtceu.ae2.FluidOutputBuffer;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import java.util.*;
import com.gregtechceu.gtceu.api.machine.trait.*;
import com.gregtechceu.gtceu.integration.ae2.machine.trait.InternalSlotRecipeHandler;
import net.neganote.gtutilities.integration.ae2.machine.trait.ExpandedInternalSlotRecipeHandler;

public class Verify {
    static class Link implements ProxyTarget {
        Object target;
        Link(Object target) { this.target = target; }
        public Object sec$inventory() { return target; }
    }

    static void proxies(Object shared, Object separate) {
        Link first = new Link(shared);
        Link second = new Link(shared);
        Link slot = new Link(new Object());
        List<?> all = List.of(first, second, slot, separate);
        assert Inputs.candidates(all).equals(List.of(first, slot, separate));
        second.target = null;
        assert Inputs.candidates(all).equals(List.of(first, slot, separate));
        second.target = separate;
        assert Inputs.candidates(all).equals(List.of(first, second, slot));
        assert Inputs.candidates(List.of(shared, first, slot)).equals(List.of(shared,slot));
        for (int count : new int[]{27,72}) {
            List<Object> slots = new ArrayList<>();
            for(int i=0;i<count;i++) {
                slots.add(new Link(shared));
                slots.add(new Link(new Object()));
            }
            assert Inputs.candidates(slots).size()==count+1;
        }
    }
    static void test(int slots, boolean fluid) {
        List<Object> original = new ArrayList<>();
        List<Object> expected = new ArrayList<>();
        for (int buffer=0; buffer<2; buffer++) {
            Object shared = fluid ? new NotifiableFluidTank() : new NotifiableItemStackHandler();
            Object circuit = new NotifiableItemStackHandler();
            expected.add(shared);
            if (!fluid) expected.add(circuit);
            for(int i=0;i<slots;i++) {
                original.add(shared);
                if (!fluid) original.add(circuit);
                Object slot;
                if (slots==72) {
                    slot = fluid ? new ExpandedInternalSlotRecipeHandler.SlotFluidRecipeHandler()
                                 : new ExpandedInternalSlotRecipeHandler.SlotItemRecipeHandler();
                } else {
                    slot = fluid ? new InternalSlotRecipeHandler.SlotFluidRecipeHandler()
                                 : new InternalSlotRecipeHandler.SlotItemRecipeHandler();
                }
                original.add(slot);
                if (!((InputSlot) slot).sec$empty()) expected.add(slot);
            }
        }
        List<?> result=Inputs.candidates(List.copyOf(original));
        assert result.size()==expected.size();
        for(int i=0;i<expected.size();i++) assert expected.get(i)==result.get(i);
        System.out.println("slots="+slots+" fluid="+fluid+" handlers="+original.size()+" -> "+result.size());
    }

    static void fluidOutput() {
        record Key(String fluid, String tag) {}
        var storage = new Object2LongOpenHashMap<Key>();
        Key water = new Key("water", "");
        Key tagged = new Key("water", "a");
        Key oil = new Key("oil", "");
        assert FluidOutputBuffer.fill(storage, water, Integer.MAX_VALUE, false) == Integer.MAX_VALUE;
        assert storage.isEmpty();
        assert FluidOutputBuffer.fill(storage, tagged, 100, true) == 100;
        assert FluidOutputBuffer.fill(storage, oil, 200, true) == 200;
        for (int i = 1; i <= 1000; i++) {
            assert FluidOutputBuffer.fill(storage, water, 1_000_000_000, true) == 1_000_000_000;
            assert storage.getLong(water) == i * 1_000_000_000L;
        }
        assert storage.getLong(tagged) == 100 && storage.getLong(oil) == 200;
        storage.put(water, Long.MAX_VALUE - 7);
        assert FluidOutputBuffer.fill(storage, water, Integer.MAX_VALUE, false) == 7;
        assert storage.getLong(water) == Long.MAX_VALUE - 7;
        assert FluidOutputBuffer.fill(storage, water, Integer.MAX_VALUE, true) == 7;
        assert FluidOutputBuffer.fill(storage, water, 1, true) == 0;
        assert storage.getLong(water) == Long.MAX_VALUE;
        storage.put(water, -1L);
        assert FluidOutputBuffer.fill(storage, water, 1, true) == 0;
        assert storage.getLong(water) == -1;
        assert FluidOutputBuffer.fill(storage, oil, -1, true) == 0;
        assert storage.getLong(oil) == 200;
        System.out.println("PASS ME fluid output: simulation, distinct keys, 1T, long limit");
    }

    public static void main(String[] args) {
        fluidOutput();
        for (int capacity = 0; capacity <= 256; capacity++) {
            int available = capacity;
            assert WireParallel.largest(256, count -> count <= available) == available;
        }
        assert WireParallel.largest(256, count -> count <= 13 || count <= 37) == 37;
        assert WireParallel.largest(16, count -> true) == 16;
        Object item = new NotifiableItemStackHandler();
        List<?> other = List.of(item,item);
        assert Inputs.candidates(other)==other;
        proxies(new NotifiableItemStackHandler(), new NotifiableItemStackHandler());
        proxies(new NotifiableFluidTank(), new NotifiableFluidTank());
        for(int slots:new int[]{27,72}) {
            test(slots,false);
            test(slots,true);
        }
    }
}
