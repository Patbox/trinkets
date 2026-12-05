package eu.pb4.trinkets.mixin.client;

import eu.pb4.trinkets.impl.TrinketInventoryMenu;
import eu.pb4.trinkets.impl.TrinketsConfig;
import eu.pb4.trinkets.impl.client.TrinketScreen;
import eu.pb4.trinkets.impl.client.TrinketScreenManager;
import eu.pb4.trinkets.impl.slots.TrinketSlot;
import eu.pb4.trinkets.mixin.client.accessor.CreativeModeInventoryScreenAccessor;
import eu.pb4.trinkets.mixin.client.accessor.ItemPickerMenuAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin extends AbstractWidget {
    @Shadow
    @Final
    private Slot slot;

    @Shadow
    @Final
    protected Minecraft minecraft;

    public SlotWidgetMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
    private void drawCommonExtrasHead(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (this.minecraft.gui.screen() instanceof TrinketScreen screen)
            TrinketScreenManager.drawSlotExtrasCommonHead((AbstractContainerScreen) (Object) screen, graphics, this.getX(), this.getY(), this.slot);
    }

    @Inject(method = "extractWidgetRenderState", at = @At("TAIL"))
    private void drawCommonExtrasTail(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (this.minecraft.gui.screen() instanceof TrinketScreen screen)
            TrinketScreenManager.drawSlotExtrasCommonTail((AbstractContainerScreen) (Object) screen, graphics, this.getX(), this.getY(), slot);
    }

    @Inject(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/inventory/SlotWidget;extractSlotHighlight(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;)V", ordinal = 2))
    private void drawMoreSlotsIndicator(GuiGraphicsExtractor context, CallbackInfo ci) {
        //noinspection ConstantValue
        if (this.minecraft.gui.screen() instanceof CreativeModeInventoryScreen s && CreativeModeInventoryScreenAccessor.getSelectedTab().getType() != CreativeModeTab.Type.INVENTORY) {
            return;
        }

        if (this.minecraft.gui.screen() instanceof TrinketScreen screen
                && TrinketsConfig.instance.showSlotsIndicator) {
            TrinketScreenManager.drawSlotExtrasFirstDraw((AbstractContainerScreen) (Object) screen, this.getX(), this.getY(), this.slot.index, this.slot, screen.trinkets$getHandler(), context);
        }
    }

    /*@Inject(method = "defaultTooltip", at = @At("HEAD"), require = 0)
    private void extractSlotNameTooltip(Minecraft minecraft, CallbackInfoReturnable<SlotWidget.TooltipProvider> cir) {
        if (TrinketsConfig.instance.showSlotTooltip && slot instanceof TrinketSlot trinketSlot && slot.isActive() && slot.getItem().isEmpty()) {
            TrinketScreenManager.setupSlotTooltip(graphics, (AbstractContainerScreen) (Object) this, this.leftPos, this.topPos, slot, trinketSlot, mouseX, mouseY);
        }
    }*/
}
