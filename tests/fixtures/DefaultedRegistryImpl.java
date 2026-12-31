package net.minecraft.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

import java.util.HashMap;

/**
 * Minimal implementation used by {@code BuiltInRegistries}. Note that {@code DefaultedRegistry}
 * itself is an interface in real Minecraft, so the fixture must keep the same type shape.
 */
public class DefaultedRegistryImpl<T> implements DefaultedRegistry<T> {
    private final HashMap<ResourceLocation, T> byId = new HashMap<>();
    private final java.util.IdentityHashMap<T, ResourceLocation> byKey = new java.util.IdentityHashMap<>();
    private final HashMap<TagKey<T>, HolderSet.Named<T>> tags = new HashMap<>();

    public void register(ResourceLocation id, T value) {
        byId.put(id, value);
        byKey.put(value, id);
    }

    @SafeVarargs
    public final void bindTag(String tagId, Object... values) {
        HolderSet.Named<T> set = new HolderSet.Named<>();
        for (Object value : values) {
            @SuppressWarnings("unchecked")
            T typed = (T) value;
            set.add(typed);
        }
        tags.put(new TagKey<>(new ResourceLocation(tagId)), set);
    }

    @Override
    public ResourceLocation m_7981_(T value) {
        return byKey.get(value);
    }

    @Override
    public T m_7745_(ResourceLocation id) {
        return byId.get(id);
    }

    @Override
    public HolderSet.Named<T> m_203561_(TagKey<T> tag) {
        return tags.get(tag);
    }
}
