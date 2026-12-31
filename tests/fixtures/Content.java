package com.gregtechceu.gtceu.api.recipe.content;
public class Content {
    public final Object content;
    public final int chance;
    public Content(Object content) { this(content, 10000); }
    public Content(Object content, int chance) {
        this.content = content;
        this.chance = chance;
    }
}
