package net.minecraft.core;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

public interface Registry<T> {
    T m_7745_(ResourceLocation id);

    ResourceLocation m_7981_(T value);

    HolderSet.Named<T> m_203561_(TagKey<T> tag);
}
