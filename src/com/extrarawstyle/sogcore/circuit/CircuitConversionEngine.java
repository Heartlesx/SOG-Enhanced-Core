package com.extrarawstyle.sogcore.circuit;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure conversion logic shared by EMI processing and crafting pattern fills.
 *
 * <p>Given a recipe and the generic stack candidates EMI is about to encode, this rewrites only
 * the circuit input slots that the original recipe explicitly allows for exactly one tier.
 * Outputs, NBT and slot positions stay untouched; a converted slot keeps the first candidate's
 * amount and is skipped when candidates carry differing amounts. GT's non-consumable catalysts
 * (chance == 0) and programmed circuits are excluded from the aligned item contents and never
 * converted. Input lists are never mutated in place: a new list is returned.</p>
 *
 * <p>Slot mapping is strict: processing slots line up with the original GT consumable item
 * contents only when the non-fluid EMI input count matches; otherwise all slots are left unchanged
 * so a hidden programmed circuit slot or any other layout mismatch cannot shift another slot.
 * Whenever anything is uncertain the original fill is returned as-is.</p>
 */
public final class CircuitConversionEngine {
    private CircuitConversionEngine() {
    }

    public record ConversionResult(List<List<GenericStack>> inputs, int convertedSlots, boolean changed) {
    }

    public static boolean isEnabled() {
        return CircuitPreference.enabled();
    }

    /**
     * Processing path (Ae2PatternTerminalHandler.craft and EmiEncodePatternHandler.transferRecipe).
     *
     * @param inputs list of input slots, each holding the allowed GenericStacks for that slot
     */
    public static ConversionResult convertProcessing(EmiRecipe emiRecipe, List<List<GenericStack>> inputs) {
        if (inputs == null) return unchanged(inputs);
        if (!isEnabled() || emiRecipe == null) return unchanged(inputs);

        GTRecipe gtRecipe = GtEmiRecipeBridge.findGtRecipe(emiRecipe);
        if (gtRecipe == null) return unchanged(inputs);

        List<EmiIngredient> emiInputs = safeInputs(emiRecipe);
        List<EmiStack> emiOutputs = safeOutputs(emiRecipe);
        if (emiInputs == null || emiOutputs == null) return unchanged(inputs);
        if (inputs.size() != emiInputs.size()) return unchanged(inputs);

        List<Content> contents = gtConsumableItemContents(gtRecipe);
        if (contents == null) return unchanged(inputs);

        // Align item EMI slots (fluids are left untouched) with the original GT consumable item
        // contents in order. Any count mismatch (including GT hiding a slot) means the layout is
        // uncertain, so nothing is converted.
        List<CircuitIngredientMatcher> slotMatchers = new ArrayList<>(emiInputs.size());
        int itemIndex = 0;
        for (EmiIngredient ingredient : emiInputs) {
            if (isFluidIngredient(ingredient)) {
                slotMatchers.add(null);
                continue;
            }
            if (itemIndex >= contents.size()) return unchanged(inputs);
            Content content = contents.get(itemIndex++);
            slotMatchers.add(content == null ? null : CircuitIngredientMatcher.analyze(content.content));
        }
        if (itemIndex != contents.size()) return unchanged(inputs);

        return convertSlots(emiInputs, emiOutputs, inputs, slotMatchers);
    }

    private static ConversionResult convertSlots(List<EmiIngredient> emiInputs,
                                                 List<EmiStack> emiOutputs,
                                                 List<List<GenericStack>> slots,
                                                 List<CircuitIngredientMatcher> slotMatchers) {
        List<List<GenericStack>> result = new ArrayList<>(slots.size());
        int converted = 0;

        for (int slotIndex = 0; slotIndex < slots.size(); slotIndex++) {
            List<GenericStack> slot = slots.get(slotIndex);
            EmiIngredient emiIngredient = slotIndex < emiInputs.size() ? emiInputs.get(slotIndex) : null;
            if (slot == null || slot.isEmpty() || emiIngredient == null) {
                result.add(slot);
                continue;
            }

            CircuitIngredientMatcher matcher = slotIndex < slotMatchers.size() ? slotMatchers.get(slotIndex) : null;
            if (matcher != null && !slotMatchesMatcher(emiIngredient, matcher)) matcher = null;

            // Never convert a slot to the universal circuit when that same universal circuit is
            // also a recipe output: doing so would create a self-cycle.
            if (matcher != null && outputContainsTier(emiOutputs, matcher.tier())) matcher = null;

            // Collapse a convertible slot with several candidates (including a universal circuit
            // candidate) to the single universal circuit, keeping the first candidate's amount.
            GenericStack replacement = matcher == null ? null : convertSlot(slot, matcher, emiIngredient);
            if (replacement != null) {
                result.add(List.of(replacement));
                converted++;
                continue;
            }
            result.add(slot);
        }

        if (converted == 0) {
            return unchanged(slots);
        }
        return new ConversionResult(result, converted, true);
    }

    /**
     * Converts one slot to the single universal circuit when every candidate in the slot is
     * allowed by the original ingredient and is a same-tier tiered circuit. The replacement keeps
     * the first candidate's amount; if any other candidate has a different amount the slot is
     * skipped (returns null). A slot with exactly one candidate that is already the universal
     * circuit is left unchanged (returns null).
     */
    private static GenericStack convertSlot(List<GenericStack> slot, CircuitIngredientMatcher matcher,
                                            EmiIngredient emiIngredient) {
        long amount = -1;
        boolean single = slot.size() == 1;
        for (GenericStack stack : slot) {
            if (stack == null || stack.what() == null) return null;
            if (!(stack.what() instanceof AEItemKey itemKey)) return null;
            ItemStack itemStack = itemKey.toStack();
            if (itemStack == null || itemStack.m_41619_()) return null;
            if (itemStack.m_41783_() != null) return null;
            if (!ingredientAllows(emiIngredient, itemStack)) return null;

            ResourceLocation itemId = CircuitTiers.itemId(itemStack.m_41720_());
            if (itemId == null || !matcher.allowedItemIds().contains(itemId)) return null;
            String itemTier = CircuitTiers.tierFromItemStack(itemStack);
            if (itemTier == null || !itemTier.equals(matcher.tier())) return null;

            // Only a single universal candidate needs no conversion; in a multi-candidate slot a
            // universal candidate is replaced together with the rest to yield one entry.
            if (single && CircuitTiers.tierFromUniversalItemId(itemId) != null) return null;
            if (stack.amount() <= 0) return null;
            if (amount < 0) {
                amount = stack.amount();
            } else if (amount != stack.amount()) {
                return null; // differing candidate amounts: skip this slot
            }
        }
        if (amount <= 0) return null;

        String targetTier = matcher.tier();
        Item universal = CircuitTiers.universalItem(targetTier);
        if (universal == null) return null;
        ItemStack replacementStack = new ItemStack(universal, 1);
        AEItemKey replacementKey = AEItemKey.of(replacementStack);
        if (replacementKey == null) return null;
        return new GenericStack(replacementKey, amount);
    }

    /**
     * Confirms the EMI slot really represents only items the original matching ingredient allows.
     * This keeps specific-item and multi-tier slots from being treated as tiered circuit tags.
     */
    private static boolean slotMatchesMatcher(EmiIngredient emiIngredient, CircuitIngredientMatcher matcher) {
        try {
            List<EmiStack> stacks = emiIngredient.getEmiStacks();
            if (stacks == null || stacks.isEmpty()) return false;
            for (EmiStack emiStack : stacks) {
                if (emiStack == null) return false;
                if (emiStack.getKey() instanceof Fluid) return false;
                ResourceLocation id = emiStack.getId();
                if (id == null || !matcher.allowedItemIds().contains(id)) return false;
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * The consumable GT item inputs: excludes non-consumable (chance == 0) catalysts such as
     * notConsumable items and programmed circuits (GT marks IntCircuitIngredient as CATALYST), so
     * GT hiding those slots from EMI cannot shift the remaining slot-to-recipe alignment.
     */
    private static List<Content> gtConsumableItemContents(GTRecipe gtRecipe) {
        try {
            List<Content> all = gtRecipe.inputs.get(ItemRecipeCapability.CAP);
            if (all == null) return null;
            List<Content> consumable = new ArrayList<>(all.size());
            for (Content content : all) {
                if (content == null) continue;
                if (content.chance <= 0) continue; // notConsumable / catalyst convention
                if (content.content != null
                        && content.content.getClass().getName().contains("IntCircuit")) continue;
                consumable.add(content);
            }
            return consumable;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean isFluidIngredient(EmiIngredient ingredient) {
        if (ingredient == null) return false;
        try {
            List<EmiStack> stacks = ingredient.getEmiStacks();
            if (stacks == null || stacks.isEmpty()) return false;
            for (EmiStack stack : stacks) {
                if (stack != null && stack.getKey() instanceof Fluid) return true;
            }
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * True only when the selected candidate is a universal circuit and that exact universal
     * circuit is among the recipe outputs (a self-cycle); containing some other tier does not
     * trigger the reminder.
     */
    public static boolean isUniversalOutputStack(ItemStack stack, List<EmiStack> emiOutputs) {
        if (stack == null || stack.m_41619_()) return false;
        try {
            ResourceLocation itemId = CircuitTiers.itemId(stack.m_41720_());
            String tier = CircuitTiers.tierFromUniversalItemId(itemId);
            if (tier == null) return false;
            return outputContainsTier(emiOutputs, tier);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean outputContainsTier(List<EmiStack> emiOutputs, String tier) {
        if (emiOutputs == null || tier == null) return false;
        for (EmiStack emiStack : emiOutputs) {
            if (emiStack == null) continue;
            if (emiStack.getKey() instanceof Fluid) continue;
            ResourceLocation id = emiStack.getId();
            String universalTier = id == null ? null : CircuitTiers.tierFromUniversalItemId(id);
            if (universalTier != null && universalTier.equals(tier)) return true;
        }
        return false;
    }

    private static boolean ingredientAllows(EmiIngredient ingredient, ItemStack stack) {
        if (ingredient == null || stack == null || stack.m_41619_()) return false;
        try {
            EmiStack emiStack = EmiStack.of(stack);
            for (EmiStack allowed : ingredient.getEmiStacks()) {
                if (allowed != null && emiStack.isEqual(allowed)) return true;
            }
        } catch (Throwable ignored) {
            return false;
        }
        return false;
    }

    private static List<EmiIngredient> safeInputs(EmiRecipe recipe) {
        try {
            return recipe.getInputs();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static List<EmiStack> safeOutputs(EmiRecipe recipe) {
        try {
            return recipe.getOutputs();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static ConversionResult unchanged(List<List<GenericStack>> slots) {
        return new ConversionResult(slots, 0, false);
    }
}
