package com.extrarawstyle.sogcore.circuit;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Pure analysis of an original recipe ingredient.
 *
 * <p>A matcher is produced only when the original ingredient is explicitly a tiered circuit tag
 * (not a specific item, NBT predicate, programmed circuit, fluid or mixed/unknown ingredient),
 * every allowed item resolves to the same tier, that tier's universal circuit item exists and the
 * universal circuit itself passes {@link Ingredient#test(ItemStack)} on the original ingredient.
 * When the network/recipe serialization expanded a tag ingredient into a concrete item list with
 * several options, the expanded set must equal the full tier tag set (which includes the universal
 * circuit); a single specific material is still rejected.</p>
 */
public final class CircuitIngredientMatcher {
    private final String tier;
    private final Set<ResourceLocation> allowedItemIds;

    private CircuitIngredientMatcher(String tier, Set<ResourceLocation> allowedItemIds) {
        this.tier = tier;
        this.allowedItemIds = allowedItemIds;
    }

    public String tier() {
        return tier;
    }

    public Set<ResourceLocation> allowedItemIds() {
        return allowedItemIds;
    }

    /** Whether every concrete item the original ingredient allows is in this matcher's item set. */
    public boolean allowsIngredient(Ingredient ingredient) {
        if (ingredient == null) return false;
        try {
            for (ItemStack stack : ingredient.m_43908_()) {
                if (stack == null || stack.m_41619_()) continue;
                ResourceLocation id = CircuitTiers.itemId(stack.m_41720_());
                if (id == null || !allowedItemIds.contains(id)) return false;
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * @param rawContent an original recipe ingredient object (vanilla Ingredient, GT SizedIngredient
     *                   wrapper, or similar). Returns null for anything uncertain.
     */
    public static CircuitIngredientMatcher analyze(Object rawContent) {
        try {
            if (rawContent == null) return null;
            if (isExcludedClassName(rawContent.getClass().getName())) return null;

            Ingredient ingredient = asIngredient(rawContent);
            if (ingredient == null || ingredient.m_43947_()) return null;
            if (isExcludedClassName(ingredient.getClass().getName())) return null;

            ValueScan scan = new ValueScan();
            boolean fromJson = scan.scanJson(ingredient);
            if (!fromJson) scan.scanValues(ingredient);
            if (scan.hasUnknownValue) return null;       // custom/unknown Ingredient value -> skip
            boolean hasTags = !scan.tags.isEmpty();
            boolean hasItems = !scan.items.isEmpty();
            if (hasTags && hasItems) return null;        // mixed item + tag -> skip
            if (!hasTags && !hasItems) return null;      // no source -> skip

            ItemStack[] stacks = ingredient.m_43908_();
            if (stacks == null || stacks.length == 0) return null;
            Set<ResourceLocation> ids = new LinkedHashSet<>();
            for (ItemStack stack : stacks) {
                if (stack == null || stack.m_41619_()) continue;
                if (stack.m_41783_() != null) return null;
                ResourceLocation id = CircuitTiers.itemId(stack.m_41720_());
                if (id == null) return null;
                ids.add(id);
            }
            if (ids.isEmpty()) return null;

            String tier;
            if (hasTags) {
                tier = null;
                for (String tagId : scan.tags) {
                    String tagTier = CircuitTiers.tierFromTagId(tagId);
                    if (tagTier == null) return null; // non-circuit / universal-all-tiers / unknown tag
                    if (tier == null) {
                        tier = tagTier;
                    } else if (!tier.equals(tagTier)) {
                        return null; // multi-tier ingredient
                    }
                }
                if (!CircuitTiers.isKnownTier(tier)) return null;
                // Every concrete stack the tag currently resolves to must be the same tier.
                for (ItemStack stack : stacks) {
                    if (stack == null || stack.m_41619_()) continue;
                    String itemTier = CircuitTiers.tierFromItemStack(stack);
                    if (itemTier == null || !itemTier.equals(tier)) return null;
                }
            } else {
                // Network-synced expanded tag: concrete item options only. A single specified item
                // is explicitly forbidden; multiple options are accepted only when the complete
                // candidate set equals the same-tier circuit tag's item set (universal included).
                if (ids.size() <= 1) return null;
                tier = null;
                for (ItemStack stack : stacks) {
                    if (stack == null || stack.m_41619_()) continue;
                    String itemTier = CircuitTiers.tierFromItemStack(stack);
                    if (itemTier == null) return null;
                    if (tier == null) {
                        tier = itemTier;
                    } else if (!tier.equals(itemTier)) {
                        return null;
                    }
                }
                if (!CircuitTiers.isKnownTier(tier)) return null;
                Set<ResourceLocation> tagSet = tierTagItemIds(tier);
                if (tagSet.isEmpty() || !tagSet.equals(ids)) return null;
            }

            // Confirm the target universal circuit item exists, is in the allowed set and passes
            // the original ingredient's own test(); tag names alone are never sufficient.
            Item universal = CircuitTiers.universalItem(tier);
            if (universal == null) return null;
            ResourceLocation universalId = CircuitTiers.itemId(universal);
            if (universalId == null || !ids.contains(universalId)) return null;
            if (!ingredient.test(new ItemStack(universal))) return null;

            return new CircuitIngredientMatcher(tier, Set.copyOf(ids));
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Resolves a vanilla Ingredient from a GTCEu wrapper such as SizedIngredient.
     */
    public static Ingredient asIngredient(Object rawContent) {
        if (rawContent == null) return null;
        if (rawContent instanceof Ingredient ingredient) {
            Ingredient inner = unwrapSized(ingredient);
            return inner == null ? ingredient : inner;
        }
        if (isExcludedClassName(rawContent.getClass().getName())) return null;
        return findInnerIngredient(rawContent);
    }

    private static Ingredient unwrapSized(Ingredient ingredient) {
        if (!ingredient.getClass().getName().contains("SizedIngredient")) return ingredient;
        try {
            for (Field field : ingredient.getClass().getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) continue;
                if (!Ingredient.class.isAssignableFrom(field.getType())) continue;
                field.setAccessible(true);
                Object value = field.get(ingredient);
                if (value instanceof Ingredient inner && inner != ingredient) return inner;
            }
        } catch (Throwable ignored) {
        }
        return ingredient;
    }

    private static Ingredient findInnerIngredient(Object owner) {
        Class<?> type = owner.getClass();
        while (type != null && type != Object.class) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) continue;
                if (!Ingredient.class.isAssignableFrom(field.getType())) continue;
                try {
                    field.setAccessible(true);
                    Object value = field.get(owner);
                    if (value instanceof Ingredient inner && inner != owner) return inner;
                } catch (Throwable ignored) {
                }
            }
            type = type.getSuperclass();
        }
        return null;
    }

    private static boolean isExcludedClassName(String className) {
        if (className == null) return true;
        return className.contains("IntCircuit")
                || className.contains("NBTPredicate")
                || className.contains("FluidContainerIngredient")
                || className.contains("FluidIngredient");
    }

    /**
     * Expands the canonical tier tag gtceu:circuits/&lt;tier&gt; to all item ids it currently
     * contains. Returns an empty set when the tag has no entries or the registry is unavailable.
     */
    private static Set<ResourceLocation> tierTagItemIds(String tier) {
        Set<ResourceLocation> result = new LinkedHashSet<>();
        try {
            ResourceLocation tagId = new ResourceLocation("gtceu", "circuits/" + tier);
            TagKey<Item> tag = TagKey.m_203882_(Registries.f_256913_, tagId);
            Registry<Item> registry = net.minecraft.core.registries.BuiltInRegistries.f_257033_;
            HolderSet.Named<Item> named = registry.m_203561_(tag);
            if (named == null) return result;
            for (Holder<Item> holder : named) {
                Item item = holder.m_203334_();
                if (item == null || item == Items.f_41852_) continue;
                ResourceLocation id = CircuitTiers.itemId(item);
                if (id != null) result.add(id);
            }
        } catch (Throwable ignored) {
            return Set.of();
        }
        return result;
    }

    /**
     * Scans the ingredient's source representation. JSON is tried first through reflection (gson is
     * not on the project compile classpath); if that fails the private Ingredient$Value[] is
     * inspected directly. Only TagValue exposes a tag id; ItemValue/unknown values mark the
     * ingredient as concrete items so specific items and mixed ingredients are skipped.
     */
    private static final class ValueScan {
        final Set<String> tags = new LinkedHashSet<>();
        final Set<String> items = new LinkedHashSet<>();
        boolean hasUnknownValue;

        boolean scanJson(Ingredient ingredient) {
            try {
                // Invoke reflectively: gson is provided at runtime by Minecraft, not on the
                // project compile classpath, so the JsonElement return type cannot be named here.
                Object json = ingredient.getClass().getMethod("m_43942_").invoke(ingredient);
                if (json == null) return false;
                return scanJsonElement(json);
            } catch (Throwable ignored) {
                return false;
            }
        }

        private boolean scanJsonElement(Object element) {
            if (element == null) return true;
            try {
                Class<?> type = element.getClass();
                Object isJsonArray = type.getMethod("isJsonArray").invoke(element);
                if (Boolean.TRUE.equals(isJsonArray)) {
                    Iterable<?> array = (Iterable<?>) type.getMethod("getAsJsonArray").invoke(element);
                    for (Object child : array) {
                        if (!scanJsonElement(child)) return false;
                    }
                    return true;
                }
                Object isJsonObject = type.getMethod("isJsonObject").invoke(element);
                if (!Boolean.TRUE.equals(isJsonObject)) return false;
                Object object = type.getMethod("getAsJsonObject").invoke(element);
                // Gson's JsonObject.entrySet() returns a Set<Map.Entry<String, JsonElement>>, not
                // a Map; iterate as Set<?> and only consume real Map.Entry elements.
                Object entrySetObject = object.getClass().getMethod("entrySet").invoke(object);
                if (!(entrySetObject instanceof Set<?> entrySet)) return false;
                for (Object entryObject : entrySet) {
                    if (!(entryObject instanceof java.util.Map.Entry<?, ?> entry)) return false;
                    String key = String.valueOf(entry.getKey());
                    Object value = entry.getValue();
                    boolean isString = false;
                    String text = null;
                    if (value != null) {
                        Object primitive = value.getClass().getMethod("isJsonPrimitive").invoke(value);
                        if (Boolean.TRUE.equals(primitive)) {
                            Object stringCheck = value.getClass().getMethod("isString").invoke(value);
                            if (Boolean.TRUE.equals(stringCheck)) {
                                isString = true;
                                text = String.valueOf(value.getClass().getMethod("getAsString").invoke(value));
                            }
                        }
                    }
                    if ("tag".equals(key) && isString) {
                        tags.add(text);
                    } else if ("item".equals(key) && isString) {
                        items.add(text);
                    } else if (!scanJsonElement(value)) {
                        return false;
                    }
                }
                return true;
            } catch (Throwable ignored) {
                return false;
            }
        }

        void scanValues(Ingredient ingredient) {
            Field valuesField = findValuesField(ingredient.getClass());
            if (valuesField == null) {
                hasUnknownValue = true;
                return;
            }
            try {
                valuesField.setAccessible(true);
                Object values = valuesField.get(ingredient);
                if (!(values instanceof Object[] array)) {
                    hasUnknownValue = true;
                    return;
                }
                for (Object value : array) {
                    if (value == null) continue;
                    scanValue(value);
                }
            } catch (Throwable ignored) {
                hasUnknownValue = true;
            }
        }

        private void scanValue(Object value) {
            String className = value.getClass().getName();
            if (className.contains("TagValue")) {
                String tagId = readTagId(value);
                if (tagId == null) {
                    hasUnknownValue = true;
                } else {
                    tags.add(tagId);
                }
                return;
            }
            if (className.contains("ItemValue") || className.contains("StackValue")) {
                items.add(className);
                return;
            }
            hasUnknownValue = true;
        }

        private String readTagId(Object tagValue) {
            Class<?> type = tagValue.getClass();
            while (type != null && type != Object.class) {
                for (Field field : type.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers())) continue;
                    try {
                        field.setAccessible(true);
                        Object v = field.get(tagValue);
                        if (v instanceof TagKey<?> tagKey) return tagKey.f_203868_().toString();
                    } catch (Throwable ignored) {
                    }
                }
                type = type.getSuperclass();
            }
            return null;
        }

        private Field findValuesField(Class<?> type) {
            Class<?> current = type;
            while (current != null && current != Object.class) {
                for (Field field : current.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers())) continue;
                    if (field.getType().isArray()
                            && field.getType().getComponentType() != null
                            && field.getType().getComponentType().getName().contains("Ingredient$Value")) {
                        return field;
                    }
                }
                current = current.getSuperclass();
            }
            return null;
        }
    }
}
