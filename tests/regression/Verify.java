import com.extrarawstyle.sogcore.gtceu.recipe.*;
import com.extrarawstyle.sogcore.diagnostics.Diagnostics;
import java.util.*;
import java.nio.file.*;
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
        Diagnostics.handlers(original.size(),result.size());
    }

    public static void main(String[] args) throws Exception {
        Object item = new NotifiableItemStackHandler();
        List<?> other = List.of(item,item);
        assert Inputs.candidates(other)==other;
        Diagnostics.startTick();
        Diagnostics.begin(new Object());
        proxies(new NotifiableItemStackHandler(), new NotifiableItemStackHandler());
        proxies(new NotifiableFluidTank(), new NotifiableFluidTank());
        for(int slots:new int[]{27,72}) {
            test(slots,false);
            test(slots,true);
        }
        Diagnostics.finish();
        Diagnostics.beginCycle(new Object());
        Diagnostics.startPhase();
        Thread.sleep(5);
        Diagnostics.endPhase(1);
        Diagnostics.finish();
        Thread.sleep(2450);
        Diagnostics.endTick();
        String log = Files.readString(Path.of("logs/sog-enhanced-core.log"));
        log = log.substring(log.lastIndexOf("0.0.1 server tick monitor started"));
        assert log.contains("cycle_us=") && log.contains("proxy_skipped=200");
        assert log.contains("2s TIMED_WAITING") && log.contains("Verify.main");
        System.out.println(log.substring(Math.max(0,log.length()-550)));
    }
}
