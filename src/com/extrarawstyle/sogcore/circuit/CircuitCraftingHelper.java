package com.extrarawstyle.sogcore.circuit;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import java.util.Objects;

/**
 * Helper for the EMI crafting-pattern fill path. Kept outside the Mixin package so all lambdas,
 * stack inspection and thread-local state live in a normal class.
 *
 * <p>An original ingredient is converted only when:
 * <ul>
 *   <li>it is a tag-only ingredient for exactly one circuit tier (specific items and multi-tier /
 *       universal tags are rejected by {@link CircuitIngredientMatcher#analyze(Object)});</li>
 *   <li>it actually allows the tier's universal circuit item ({@code original.test(target)} passes)
 *       and the resolved item list really contains that target item;</li>
 *   <li>every resolved stack belongs to that same tier and carries no custom NBT;</li>
 *   <li>the recipe product is not that universal circuit, so the universal circuit never becomes
 *       the product item.</li>
 * </ul>
 * The self-cycle reminder is emitted once per fill only when the stack AE2 actually selected for a
 * cell equals the recipe product, never merely because a candidate could self-cycle.
 */
public final class CircuitCraftingHelper {
    private static final StackWalker SEC_STACK_WALKER =
            StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
    private static final String EMI_HANDLER = "appeng.integration.modules.emi.EmiEncodePatternHandler";
    private static final String EMI_TRANSFER = "transferRecipe";
    private static final ThreadLocal<Boolean> NOTIFIED = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private CircuitCraftingHelper() {
    }

    /** Resets the once-per-fill reminder guard at the start of encodeCraftingRecipe. */
    public static void resetFill() {
        NOTIFIED.set(Boolean.FALSE);
    }

    /**
     * Rewrites the 3x3 crafting ingredient matrix returned by
     * {@code CraftingRecipeUtil.ensure3by3CraftingMatrix(recipe)}. The original list and the
     * original recipe's ingredients are never modified.
     */
    public static NonNullList<Ingredient> convertGrid(NonNullList<Ingredient> grid, Recipe<?> recipe) {
        try {
            if (grid == null) {
                return null;
            }
            if (!CircuitPreference.enabled() || !isEmiCraftingTransfer()) {
                return grid;
            }
            ItemStack product = safeProduct(recipe);
            NonNullList<Ingredient> converted = null;
            for (int i = 0; i < grid.size(); i++) {
                Ingredient original = grid.get(i);
                Ingredient replacement = original;
                if (original != null && !original.m_43947_()) {
                    String tier = allowedConversionTier(original);
                    if (tier != null) {
                        Item universal = CircuitTiers.universalItem(tier);
                        if (universal != null && !isProductItem(product, universal)) {
                            replacement = Ingredient.m_43929_(universal);
                        }
                    }
                }
                if (replacement != original) {
                    if (converted == null) {
                        converted = NonNullList.m_122779_();
                        for (int j = 0; j < i; j++) {
                            converted.add(grid.get(j));
                        }
                    }
                    converted.add(replacement);
                } else if (converted != null) {
                    converted.add(original);
                }
            }
            return converted == null ? grid : converted;
        } catch (Throwable ignored) {
            return grid;
        }
    }

    /**
     * Observes the stack AE2 actually selected for a crafting grid cell. Reminds the player at
     * most once per fill, and only when that selected stack equals the recipe product and the
     * product is a universal circuit.
     */
    public static void noteSelectedStack(Object selected, Recipe<?> recipe) {
        try {
            if (Boolean.TRUE.equals(NOTIFIED.get())) {
                return;
            }
            if (!(selected instanceof ItemStack stack) || stack == null || stack.m_41619_()) {
                return;
            }
            if (!CircuitPreference.enabled() || !isEmiCraftingTransfer()) {
                return;
            }
            ItemStack product = safeProduct(recipe);
            if (product == null || !isUniversalCircuit(product)) {
                return;
            }
            if (stack.m_41720_() != product.m_41720_()) {
                return;
            }
            if (!Objects.equals(stack.m_41783_(), product.m_41783_())) {
                return;
            }
            NOTIFIED.set(Boolean.TRUE);
            CircuitFillNotifier.notifySelfCycle();
        } catch (Throwable ignored) {
        }
    }

    /**
     * Returns the tier when the original ingredient is a pure single-tier circuit tag that
     * actually allows the universal circuit of that tier. Returns null otherwise.
     */
    private static String allowedConversionTier(Ingredient original) {
        try {
            CircuitIngredientMatcher matcher = CircuitIngredientMatcher.analyze(original);
            if (matcher == null) {
                return null;
            }
            String tier = matcher.tier();
            if (!CircuitTiers.isKnownTier(tier)) {
                return null;
            }
            if (!matcher.allowsIngredient(original)) {
                return null;
            }
            Item universal = CircuitTiers.universalItem(tier);
            if (universal == null) {
                return null;
            }
            ItemStack target = new ItemStack(universal);
            // The original ingredient must actually allow the target universal circuit.
            if (!original.test(target)) {
                return null;
            }
            ItemStack[] allowed = original.m_43908_();
            if (allowed == null || allowed.length == 0) {
                return null;
            }
            boolean hasTarget = false;
            for (ItemStack stack : allowed) {
                if (stack == null || stack.m_41619_()) {
                    continue;
                }
                if (stack.m_41783_() != null) {
                    return null; // tagged/nbt ingredient stack -> skip
                }
                ResourceLocation id = CircuitTiers.itemId(stack.m_41720_());
                if (id == null || !matcher.allowedItemIds().contains(id)) {
                    return null; // concrete item or foreign stack not belonging to this tier
                }
                String stackTier = CircuitTiers.tierFromItemStack(stack);
                if (stackTier == null || !tier.equals(stackTier)) {
                    return null; // multi-tier or unknown tier
                }
                if (stack.m_41720_() == universal) {
                    hasTarget = true;
                }
            }
            return hasTarget ? tier : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static ItemStack safeProduct(Recipe<?> recipe) {
        try {
            if (recipe == null) {
                return null;
            }
            ItemStack result = recipe.m_8043_(RegistryAccess.f_243945_);
            return result == null || result.m_41619_() ? null : result;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean isProductItem(ItemStack product, Item universal) {
        return product != null && universal != null && product.m_41720_() == universal;
    }

    private static boolean isUniversalCircuit(ItemStack stack) {
        if (stack == null || stack.m_41619_()) {
            return false;
        }
        ResourceLocation id = CircuitTiers.itemId(stack.m_41720_());
        return id != null && CircuitTiers.tierFromUniversalItemId(id) != null;
    }

    /** True only when this thread is inside EmiEncodePatternHandler.transferRecipe. */
    private static boolean isEmiCraftingTransfer() {
        try {
            return Boolean.TRUE.equals(SEC_STACK_WALKER.walk(frames -> {
                boolean found = false;
                java.util.Iterator<StackWalker.StackFrame> iterator = frames.iterator();
                while (iterator.hasNext()) {
                    StackWalker.StackFrame frame = iterator.next();
                    if (EMI_HANDLER.equals(frame.getClassName())
                            && EMI_TRANSFER.equals(frame.getMethodName())) {
                        found = true;
                        break;
                    }
                }
                return found;
            }));
        } catch (Throwable ignored) {
            return false;
        }
    }
}
