package eu.pb4.trinkets.mixin.client.slot;

import eu.pb4.trinkets.impl.client.OverlayableScreen;
import eu.pb4.trinkets.impl.client.slot.TrinketSlotGroupWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes buttons uninteractable while trinket groups are being interacted with
 *
 * @author Emi
 */
@Mixin(AbstractWidget.class)
public abstract class AbstractWidgetMixin {
    @Shadow
    protected boolean isHovered;

    @Inject(at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/components/AbstractWidget;isHovered:Z",
            opcode = Opcodes.PUTFIELD, ordinal = 0, shift = Shift.AFTER), method = "extractRenderState")
    private void render(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (preventSelection(graphics)) {
            isHovered = false;
        }
    }

    private boolean preventSelection(GuiGraphicsExtractor graphics) {
        if (Minecraft.getInstance().gui.screen() instanceof OverlayableScreen screen) {
            var priority = this instanceof TrinketSlotGroupWidget widget ? widget.priority() : OverlayableScreen.PRIORITY_OVERRIDE.topInt();

            for (var x : screen.trinkets$widgets()) {
                if (((Object) this) != x && x.priority() > priority && x.isMouseOver(graphics.mouseX(), graphics.mouseY())) {
                    return true;
                }
            }
        }

        return false;
    }
}
