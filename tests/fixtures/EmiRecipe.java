package dev.emi.emi.api.recipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import java.util.List;
public interface EmiRecipe {
    List<EmiIngredient> getInputs();
    List<EmiStack> getOutputs();
}
