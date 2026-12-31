package net.minecraft.core;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
public interface HolderSet<T> extends Iterable<Holder<T>> {
    class Named<T> implements HolderSet<T> {
        private final List<Holder<T>> holders = new ArrayList<>();
        public void add(T value) { holders.add(() -> value); }
        public Iterator<Holder<T>> iterator() { return holders.iterator(); }
    }
}
