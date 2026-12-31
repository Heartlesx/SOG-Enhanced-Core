package com.extrarawstyle.sogcore.circuit;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Client-only reminders for universal-circuit self-cycles and per-fill state.
 *
 * <p>The crafting path calls {@link #notifySelfCycle()} directly when the stack AE2 actually
 * selected equals the recipe product. The processing path is tracked here from
 * EncodingHelper.encodeProcessingRecipe: the passed-in outputs and the stack actually selected
 * by {@code encodeBestMatchingStacksIntoSlots} (via {@code addOrMerge}) are recorded, and a
 * single reminder is emitted at RETURN only when the selected input is the same universal circuit
 * as one of the outputs. Only EMI callers with the preference enabled are tracked.</p>
 */
public final class CircuitFillNotifier {
    private static final String GT_EMI_HANDLER =
            "com.gregtechceu.gtceu.integration.emi.recipe.Ae2PatternTerminalHandler";
    private static final String AE_EMI_HANDLER =
            "appeng.integration.modules.emi.EmiEncodePatternHandler";
    private static final StackWalker STACK_WALKER =
            StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
    private static final ThreadLocal<ProcessingFill> PROCESSING =
            ThreadLocal.withInitial(ProcessingFill::new);

    private CircuitFillNotifier() {
    }

    public static void notifySelfCycle() {
        try {
            Minecraft minecraft = Minecraft.m_91087_();
            if (minecraft == null) return;
            LocalPlayer player = minecraft.f_91074_;
            if (player == null) return;
            player.m_213846_(Component.m_237113_(
                    "\u00a7e[SEC] \u901a\u7528\u7535\u8def\u81ea\u5faa\u73af\u914d\u65b9\uff1a"
                            + "\u5df2\u4fdd\u7559\u539f\u586b\u5145\uff0c\u4e0d\u963b\u6b62\u7f16\u7801\u3002"));
        } catch (Throwable ignored) {
        }
    }

    /**
     * Begins tracking one encodeProcessingRecipe fill. Always resets prior state, then activates
     * only for the two EMI callers with the preference enabled and records the universal-circuit
     * tiers present in the passed-in outputs.
     */
    public static void beginProcessing(List<GenericStack> outputs) {
        ProcessingFill state = PROCESSING.get();
        state.reset();
        try {
            if (!CircuitPreference.enabled() || !isEmiProcessingCaller()) return;
            state.active = true;
            if (outputs != null) {
                for (GenericStack out : outputs) {
                    String tier = universalTier(out);
                    if (tier != null) state.outputUniversalTiers.add(tier);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Records one call of encodeBestMatchingStacksIntoSlots. The first call (count 1) fills the
     * processing inputs; the second call (count 2) writes processing outputs and is ignored by
     * {@link #noteSelectedInput(GenericStack)}.
     */
    public static void noteBestMatchingCall() {
        try {
            ProcessingFill state = PROCESSING.get();
            if (state.active) state.bestMatchingCalls++;
        } catch (Throwable ignored) {
        }
    }

    /**
     * Records the GenericStack actually selected by findBestIngredient for an input slot. Only
     * applies during the first encodeBestMatchingStacksIntoSlots call (inputs), never the second
     * (outputs) call.
     */
    public static void noteSelectedInput(GenericStack selected) {
        try {
            ProcessingFill state = PROCESSING.get();
            if (!state.active || state.bestMatchingCalls != 1) return;
            String tier = universalTier(selected);
            if (tier != null) state.selectedUniversalTiers.add(tier);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Ends the tracked fill and emits at most one reminder when a selected input universal circuit
     * matches a universal circuit in the passed-in outputs.
     */
    public static void finishProcessing() {
        ProcessingFill state = PROCESSING.get();
        try {
            if (state.active) {
                for (String tier : state.selectedUniversalTiers) {
                    if (state.outputUniversalTiers.contains(tier)) {
                        notifySelfCycle();
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            state.reset();
        }
    }

    private static String universalTier(GenericStack stack) {
        if (stack == null || !(stack.what() instanceof AEItemKey key)) return null;
        try {
            return CircuitTiers.tierFromUniversalItemId(key.getId());
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean isEmiProcessingCaller() {
        try {
            return Boolean.TRUE.equals(STACK_WALKER.walk(frames -> {
                boolean gtHandler = false;
                boolean aeHandler = false;
                java.util.Iterator<StackWalker.StackFrame> iterator = frames.iterator();
                while (iterator.hasNext()) {
                    StackWalker.StackFrame frame = iterator.next();
                    String className = frame.getClassName();
                    String methodName = frame.getMethodName();
                    if (GT_EMI_HANDLER.equals(className) && "craft".equals(methodName)) {
                        gtHandler = true;
                    } else if (AE_EMI_HANDLER.equals(className)
                            && ("transferRecipe".equals(methodName) || "craft".equals(methodName))) {
                        aeHandler = true;
                    }
                    if (gtHandler && aeHandler) break;
                }
                return gtHandler || aeHandler;
            }));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static final class ProcessingFill {
        boolean active;
        int bestMatchingCalls;
        final Set<String> outputUniversalTiers = new HashSet<>();
        final Set<String> selectedUniversalTiers = new HashSet<>();

        void reset() {
            active = false;
            bestMatchingCalls = 0;
            outputUniversalTiers.clear();
            selectedUniversalTiers.clear();
        }
    }
}
