package dev.emi.emi.api;

import dev.emi.emi.api.stack.EmiIngredient;
import net.minecraft.network.chat.Component;

public interface EmiRegistry {
    void addAlias(EmiIngredient stack, Component text);
}
