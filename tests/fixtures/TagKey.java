package net.minecraft.tags;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import java.util.Objects;
public final class TagKey<T> {
    private final ResourceLocation id;
    public TagKey(ResourceLocation id) { this.id = id; }
    public static <T> TagKey<T> m_203882_(ResourceKey<? extends net.minecraft.core.Registry<T>> key, ResourceLocation id) {
        return new TagKey<>(id);
    }
    public ResourceLocation f_203868_() { return id; }
    public boolean equals(Object other) {
        return other instanceof TagKey<?> key && id.equals(key.id);
    }
    public int hashCode() { return Objects.hash(id); }
}
