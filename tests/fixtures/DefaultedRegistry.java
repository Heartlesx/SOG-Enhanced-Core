package net.minecraft.core;

import net.minecraft.resources.ResourceLocation;

public interface DefaultedRegistry<T> extends Registry<T> {
    ResourceLocation m_7981_(T value);

    T m_7745_(ResourceLocation id);
}
