package net.minecraft.network.chat;

public class MutableComponent implements Component {
    private final String text;

    public MutableComponent(String text) { this.text = text; }

    @Override
    public String getText() { return text; }
}
