package com.extrarawstyle.sogcore.circuit;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Tier naming and item/tag recognition for the universal-circuit conversion.
 *
 * <p>Tier support is not limited by a hard-coded ceiling: any gtceu:circuits/&lt;tier&gt; tag whose
 * token is a legal tier and whose universal circuit item (kubejs:&lt;tier&gt;_universal_circuit)
 * exists is accepted. Items are recognized by their own tags and ids, and a target item must also
 * pass the original Ingredient's test() before callers may replace it.</p>
 */
public final class CircuitTiers {
    /** Canonical tiers known to this pack, kept for reference; not an admission limit. */
    public static final List<String> TIER_NAMES = List.of(
            "ulv", "lv", "mv", "hv", "ev", "iv", "luv", "zpm", "uv", "uhv", "uev", "uiv"
    );
    private static final String UNIVERSAL_SUFFIX = "_universal_circuit";

    private CircuitTiers() {
    }

    public static String universalItemId(String tier) {
        return "kubejs:" + tier + UNIVERSAL_SUFFIX;
    }

    public static ResourceLocation universalItemResourceLocation(String tier) {
        return new ResourceLocation("kubejs", tier + UNIVERSAL_SUFFIX);
    }

    /** Legal tier token: lowercase alphanumeric, excluding the non-tier "universal" keyword. */
    public static boolean isKnownTier(String tier) {
        if (tier == null || tier.isEmpty()) return false;
        if ("universal".equals(tier)) return false;
        for (int i = 0; i < tier.length(); i++) {
            char c = tier.charAt(i);
            if (!(c >= 'a' && c <= 'z') && !(c >= '0' && c <= '9')) return false;
        }
        return true;
    }

    /**
     * Extracts a unique tier from a tag id. Canonical gtceu:circuits/&lt;tier&gt; tags use the
     * whole path suffix as the tier token without a hard-coded upper bound; other circuit tags
     * must carry circuit/universal context and exactly one legal tier token.
     */
    public static String tierFromTagId(String tagId) {
        if (tagId == null) return null;
        ResourceLocation resourceLocation = ResourceLocation.m_135820_(tagId);
        if (resourceLocation == null) return null;
        String namespace = resourceLocation.m_135827_();
        String path = resourceLocation.m_135815_().toLowerCase(Locale.ROOT);
        // Canonical GT circuit tag: gtceu:circuits/<tier>.
        if ("gtceu".equals(namespace) && path.startsWith("circuits/")) {
            String tier = path.substring("circuits/".length());
            return isKnownTier(tier) ? tier : null;
        }
        if (!("gtceu".equals(namespace) || "forge".equals(namespace) || "kubejs".equals(namespace))) {
            return null;
        }
        List<String> tokens = splitTokens(path);
        boolean circuitContext = tokens.contains("circuit") || tokens.contains("circuits")
                || tokens.contains("universal");
        if (!circuitContext) return null;
        String found = null;
        for (String token : tokens) {
            if (token.equals("circuit") || token.equals("circuits") || token.equals("universal")) continue;
            if (!isKnownTier(token)) continue;
            if (found != null && !found.equals(token)) return null;
            found = token;
        }
        return found;
    }

    /**
     * Classifies an allowed item of a recipe ingredient. This inspects the item's own circuit tags
     * (and the direct kubejs universal item id), never the currently selected EMI candidate alone.
     * Returns null for multi-tier items or items whose tier has no usable universal counterpart.
     */
    public static String tierFromItemStack(ItemStack stack) {
        if (stack == null || stack.m_41619_()) return null;
        ResourceLocation id = itemId(stack.m_41720_());
        if (id != null) {
            String direct = tierFromUniversalItemId(id);
            if (direct != null) return direct;
        }
        Set<String> found = new LinkedHashSet<>();
        try {
            stack.m_204131_().forEach(tag -> {
                String tier = tierFromTagId(tag.f_203868_().toString());
                if (tier != null) found.add(tier);
            });
        } catch (Throwable ignored) {
            return null;
        }
        return found.size() == 1 ? found.iterator().next() : null;
    }

    public static String tierFromUniversalItemId(ResourceLocation id) {
        if (id == null || !"kubejs".equals(id.m_135827_())) return null;
        String path = id.m_135815_().toLowerCase(Locale.ROOT);
        if (!path.endsWith(UNIVERSAL_SUFFIX)) return null;
        String candidate = path.substring(0, path.length() - UNIVERSAL_SUFFIX.length());
        return isKnownTier(candidate) ? candidate : null;
    }

    /** Returns the existing universal circuit item for the tier, or null when absent. */
    public static Item universalItem(String tier) {
        if (!isKnownTier(tier)) return null;
        Item item = BuiltInRegistries.f_257033_.m_7745_(universalItemResourceLocation(tier));
        return item == null || item == Items.f_41852_ ? null : item;
    }

    public static ResourceLocation itemId(Item item) {
        if (item == null || item == Items.f_41852_) return null;
        return BuiltInRegistries.f_257033_.m_7981_(item);
    }

    /** Whether the given item is accepted by the original ingredient's own test(). */
    public static boolean originalIngredientAllows(Ingredient ingredient, Item item) {
        if (ingredient == null || item == null || item == Items.f_41852_) return false;
        try {
            return ingredient.test(new ItemStack(item));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static List<String> splitTokens(String path) {
        if (path == null || path.isEmpty()) return List.of();
        return List.of(path.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"));
    }
}
