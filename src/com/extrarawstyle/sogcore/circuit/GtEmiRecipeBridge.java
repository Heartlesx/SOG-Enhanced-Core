package com.extrarawstyle.sogcore.circuit;

import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Reads the original GTRecipe from a GTCEu GTEmiRecipe without requiring broad GTEmiRecipe API
 * access. Returns null for non-GT EMI recipes or if the field is absent (version mismatch safety).
 */
public final class GtEmiRecipeBridge {
    private GtEmiRecipeBridge() {
    }

    public static GTRecipe findGtRecipe(EmiRecipe emiRecipe) {
        if (emiRecipe == null) return null;
        Class<?> type = emiRecipe.getClass();
        while (type != null && type != Object.class) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) continue;
                if (!GTRecipe.class.isAssignableFrom(field.getType())) continue;
                try {
                    field.setAccessible(true);
                    Object value = field.get(emiRecipe);
                    if (value instanceof GTRecipe gtRecipe) return gtRecipe;
                } catch (Throwable ignored) {
                }
            }
            type = type.getSuperclass();
        }
        return null;
    }
}
