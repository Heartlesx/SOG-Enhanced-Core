package net.minecraft.network.chat;

import net.minecraft.ChatFormatting;
import java.util.ArrayList;
import java.util.List;

public interface Component {
    List<String> rendered = new ArrayList<>();

    static MutableComponent m_237113_(String text) {
        rendered.add(text);
        return new MutableComponent(text);
    }

    static MutableComponent m_237115_(String key) {
        return new MutableComponent(key);
    }

    static MutableComponent m_237110_(String key, Object... args) {
        StringBuilder builder = new StringBuilder(key);
        for (Object arg : args) {
            builder.append(' ').append(arg);
        }
        return new MutableComponent(builder.toString());
    }

    default MutableComponent m_130940_(ChatFormatting format) {
        return (MutableComponent) this;
    }

    String getText();
}
