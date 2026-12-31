package appeng.integration.modules.emi;

/**
 * Test stand-in for AE2's EMI handler. {@code CircuitCraftingHelper} uses a StackWalker guard that
 * only allows conversion when the call originates from {@code transferRecipe} in this class, so
 * the regression test calls through this class to exercise the real conversion branch.
 */
public class EmiEncodePatternHandler {
    public static Object transferRecipe(java.util.function.Supplier<Object> call) {
        return call.get();
    }
}
