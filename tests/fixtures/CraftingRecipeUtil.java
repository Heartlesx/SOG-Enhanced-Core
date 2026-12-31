package appeng.util;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
public final class CraftingRecipeUtil {
    public static NonNullList<Ingredient> grid;
    public static NonNullList<Ingredient> ensure3by3CraftingMatrix(Recipe<?> recipe) { return grid; }
}
