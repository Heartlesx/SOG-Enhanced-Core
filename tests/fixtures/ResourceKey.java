package net.minecraft.resources;
public final class ResourceKey<T> {
    private final ResourceLocation location;
    private ResourceKey(ResourceLocation location) { this.location = location; }
    public static <T> ResourceKey<T> create(ResourceLocation location) { return new ResourceKey<>(location); }
    public ResourceLocation location() { return location; }
}