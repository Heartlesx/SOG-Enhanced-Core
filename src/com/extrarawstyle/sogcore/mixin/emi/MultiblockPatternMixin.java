package com.extrarawstyle.sogcore.mixin.emi;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import com.gregtechceu.gtceu.integration.emi.multipage.MultiblockInfoEmiRecipe;
import com.llamalad7.mixinextras.sugar.Local;
import dev.emi.emi.api.recipe.EmiRecipe;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = {
        "com.gregtechceu.gtceu.integration.emi.recipe.Ae2PatternTerminalHandler",
        "appeng.integration.modules.emi.EmiEncodePatternHandler"
}, remap = false)
abstract class MultiblockPatternMixin {
    // GT rebuilds default stacks during EMI conversion. Set the book name after that conversion.
    @ModifyArg(method = {"craft", "transferRecipe"}, index = 2, at = @At(value = "INVOKE",
            target = "Lappeng/integration/modules/jeirei/EncodingHelper;encodeProcessingRecipe("
                    + "Lappeng/menu/me/items/PatternEncodingTermMenu;Ljava/util/List;Ljava/util/List;)V"))
    private List<GenericStack> sec$multiblockOutput(List<GenericStack> outputs, @Local(argsOnly = true) EmiRecipe recipe) {
        if (!(recipe instanceof MultiblockInfoEmiRecipe) || outputs.size() != 1
                || !(outputs.get(0).what() instanceof AEItemKey controller)) {
            return outputs;
        }

        ItemStack book = new ItemStack(Items.f_42690_); // ENCHANTED_BOOK
        book.m_41714_(controller.getItem().m_7968_().m_41786_());
        book.m_41784_().m_128359_("SECController", controller.getId().toString());
        return List.of(new GenericStack(AEItemKey.of(book), 1));
    }
}
