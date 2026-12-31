package net.minecraft.world.item;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ItemLike;
import java.util.LinkedHashSet;
import java.util.Set;
public class Item implements ItemLike {
    private final ResourceLocation id;
    public final Set<TagKey<Item>> sec$tags = new LinkedHashSet<>();
    public Item(ResourceLocation id) { this.id = id; }
    public ResourceLocation id() { return id; }
}
