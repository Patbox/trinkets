package eu.pb4.trinkets.mixin.client;

import eu.pb4.trinkets.impl.client.TrinketsClient;
import eu.pb4.trinkets.impl.slots.TrinketSlot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.input.MouseButtonEvent;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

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
		if (preventSelection()) {
			isHovered = false;
		}
	}

	@Inject(at = @At("HEAD"), method = "mouseClicked", cancellable = true)
	private void mouseClicked(MouseButtonEvent click, boolean doubled, CallbackInfoReturnable<Boolean> info) {
		if (preventSelection()) {
			info.setReturnValue(false);
		}
	}

	private boolean preventSelection() {
		if (TrinketsClient.activeGroup == null) {
			return false;
		}

		if (!(((Object) this) instanceof SlotWidget slotWidget)) {
			return true;
		}

		return slotWidget.slot().index != TrinketsClient.activeGroup.slotId() && !(slotWidget.slot() instanceof TrinketSlot trinketSlot && trinketSlot.getGroup() == TrinketsClient.activeGroup);
	}
}
