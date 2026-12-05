package eu.pb4.trinkets.mixin.client;

import eu.pb4.trinkets.impl.client.TrinketScreen;
import eu.pb4.trinkets.impl.client.TrinketScreenManager;
import eu.pb4.trinkets.impl.slots.TrinketSlot;
import eu.pb4.trinkets.impl.TrinketsConfig;
import eu.pb4.trinkets.impl.client.TrinketsClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractRecipeBookScreen.class)
public abstract class RecipeBookScreenMixin extends AbstractContainerScreen<RecipeBookMenu> {
    @Unique
    private static final Identifier SLOT_HIGHLIGHT_FRONT_TEXTURE = Identifier.withDefaultNamespace("container/slot_highlight_front");
    @Unique
    private static final Identifier SLOT_HIGHLIGHT_BACK_TEXTURE = Identifier.withDefaultNamespace("container/slot_highlight_back");
    @Unique
    private static final Identifier SLOT_TEXTURE = Identifier.withDefaultNamespace("container/slot");

    public RecipeBookScreenMixin(RecipeBookMenu handler, Inventory inventory, Component title) {
        super(handler, inventory, title);
    }

    @Inject(at = @At("HEAD"), method = "init")
    private void init(CallbackInfo info) {
        if (this instanceof TrinketScreen trinketScreen) {
            TrinketScreenManager.init(trinketScreen);
        }
    }

    @Inject(at = @At("TAIL"), method = "init")
    private void addButton(CallbackInfo info) {
        if (this instanceof TrinketScreen trinketScreen && TrinketsConfig.serverSyncedGameplay.cosmeticSlots
                && trinketScreen.trinkets$getHandler().trinkets$hasCosmetic()) {
            this.addRenderableWidget(TrinketScreenManager.createToggleDecorativeModeButton(trinketScreen, () -> this.leftPos, this.topPos));
        }
    }


    @Inject(at = @At("HEAD"), method = "hasClickedOutside", cancellable = true)
    private void isClickOutsideBounds(double mx, double my, CallbackInfoReturnable<Boolean> cir) {
        if (TrinketScreenManager.isClickInsideTrinketBounds(mx, my)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractRecipeBookScreen;extractCarriedItem(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", shift = At.Shift.BEFORE),
            method = "extractRenderState")
    private void drawForeground(GuiGraphicsExtractor context, CallbackInfo ci) {
        if (((Object) this) instanceof InventoryScreen) {
            context.pose().pushMatrix();
            context.pose().translate(this.leftPos, this.topPos);
            TrinketScreenManager.drawForeground(context);
            var popupGroup = TrinketsClient.activeGroup != null ? TrinketsClient.activeGroup : TrinketsClient.quickMoveGroup;
            if (popupGroup != null) {
                for (Slot slot : this.menu.slots) {
                    if (!(slot instanceof TrinketSlot) && slot.isActive() && popupGroup.isAttachedToSlot(slot)) {
                        context.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_TEXTURE, slot.x - 1, slot.y - 1, 18, 18);
                        this.extractSlot(context, slot, mouseX, mouseY);
                    }
                }
            }

            /*for (Slot slot : this.menu.slots) {
                if (slot instanceof TrinketSlot trinketSlot && trinketSlot.renderAfterRegularSlots() && slot.isActive()) {
                    context.blitSprite(GuiPipeline.TEXTURED, SLOT_TEXTURE, slot.x - 1, slot.y - 1, 18, 18);

                    if (slot == this.hoveredSlot && slot.isHighlightable()) {
                        context.blitSprite(GuiPipeline.TEXTURED, SLOT_HIGHLIGHT_BACK_TEXTURE, this.hoveredSlot.x - 4, this.hoveredSlot.y - 4, 24, 24);
                    }
                    this.extractSlot(context, slot, mouseX, mouseY);
                    if (slot == this.hoveredSlot && slot.isHighlightable()) {
                        context.blitSprite(GuiPipeline.TEXTURED, SLOT_HIGHLIGHT_FRONT_TEXTURE, this.hoveredSlot.x - 4, this.hoveredSlot.y - 4, 24, 24);
                    }

                    if (TrinketsConfig.instance.showSlotsIndicator && trinketSlot.getAccess().inventory().getContainerSize() > 1 && trinketSlot.getAccess().index() == 0 && TrinketsClient.activeType != trinketSlot.getType()) {
                        context.blitSprite(GuiPipeline.TEXTURED, TrinketScreenManager.MORE_SLOTS_INDICATOR_VERTICAL, slot.x - 8, slot.y - 8, 32, 32);
                    }
                }
            }*/
            context.pose().popMatrix();
        }
    }
}
