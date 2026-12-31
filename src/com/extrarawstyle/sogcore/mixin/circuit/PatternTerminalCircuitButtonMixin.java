package com.extrarawstyle.sogcore.mixin.circuit;

import appeng.client.gui.me.items.PatternEncodingTermScreen;
import com.extrarawstyle.sogcore.circuit.CircuitToggleButton;
import net.minecraft.client.gui.components.Button;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Injects into appeng.client.gui.AEBaseScreen, which declares both m_7856_ and
 * addToLeftToolbar(Button). The button is only added for PatternEncodingTermScreen instances
 * (including wireless terminals and add-on subclasses), before widgets.populateScreen registers
 * the left toolbar buttons, so the button is laid out by AE2's VerticalButtonBar and its
 * ITooltip is rendered by AEBaseScreen.
 */
@Pseudo
@Mixin(targets = "appeng.client.gui.AEBaseScreen", remap = false)
public abstract class PatternTerminalCircuitButtonMixin {
    @Shadow
    protected abstract Button addToLeftToolbar(Button button);

    @Unique
    private boolean sec$circuitToggleAdded;

    @Inject(method = "m_7856_", at = @At("HEAD"), remap = false)
    private void sec$addCircuitToggleButton(CallbackInfo ci) {
        if (!((Object) this instanceof PatternEncodingTermScreen<?>)) {
            return;
        }
        if (this.sec$circuitToggleAdded) {
            return;
        }
        this.sec$circuitToggleAdded = true;
        this.addToLeftToolbar(new CircuitToggleButton());
    }
}
