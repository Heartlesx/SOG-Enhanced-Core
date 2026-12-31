package net.minecraft.resources;
import java.util.Objects;
public final class ResourceLocation {
    private final String namespace;
    private final String path;
    public ResourceLocation(String namespace, String path) {
        this.namespace = namespace;
        this.path = path;
    }
    public ResourceLocation(String raw) {
        int split = raw.indexOf(':');
        if (split < 0) {
            this.namespace = "minecraft";
            this.path = raw;
        } else {
            this.namespace = raw.substring(0, split);
            this.path = raw.substring(split + 1);
        }
    }
    public static ResourceLocation m_135820_(String raw) { return new ResourceLocation(raw); }
    public String m_135815_() { return path; }
    public String m_135827_() { return namespace; }
    public boolean equals(Object other) {
        return other instanceof ResourceLocation id && namespace.equals(id.namespace) && path.equals(id.path);
    }
    public int hashCode() { return Objects.hash(namespace, path); }
    public String toString() { return namespace + ":" + path; }
}
