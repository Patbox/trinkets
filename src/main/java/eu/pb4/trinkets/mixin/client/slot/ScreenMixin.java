package eu.pb4.trinkets.mixin.client.slot;

import eu.pb4.trinkets.impl.client.OverlayableScreen;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ScreenMixin {
    @Inject(method = "clearWidgets", at = @At("TAIL"))
    private void clearTrinketWidgets(CallbackInfo ci) {
        if (this instanceof OverlayableScreen screen) {
            screen.trinkets$widgets().clear();
            screen.trinkets$repositionable().clear();
        }
    }

    @Inject(method = "removeWidget", at = @At("TAIL"))
    private void removeTrinketWidgets(GuiEventListener widget, CallbackInfo ci) {
        if (this instanceof OverlayableScreen screen) {
            screen.trinkets$widgets().remove(widget);
            screen.trinkets$repositionable().remove(widget);
        }
    }
}
