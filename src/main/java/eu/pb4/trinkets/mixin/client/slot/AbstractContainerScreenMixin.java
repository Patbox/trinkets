package eu.pb4.trinkets.mixin.client.slot;


import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import eu.pb4.trinkets.impl.client.OverlayableScreen;
import eu.pb4.trinkets.impl.client.TrinketScreen;
import eu.pb4.trinkets.impl.client.TrinketScreenManager;
import eu.pb4.trinkets.impl.client.slot.TrinketSlotGroupWidget;
import eu.pb4.trinkets.impl.client.slot.TrinketSlotWidget;
import eu.pb4.trinkets.impl.payload.ToggleCosmeticModePayload;
import eu.pb4.trinkets.impl.slots.TrinketSlot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen implements OverlayableScreen {
    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;
    @Unique
    private int oldLeftPos;
    @Unique
    private final List<AbstractWidget> repositionable = new ArrayList<>();

    @Shadow
    protected abstract void updateQuickCrafting(SlotWidget slotWidget);

    @Unique
    private final List<AbstractWidget> trinketContents = new ArrayList<>();

    private AbstractContainerScreenMixin() {
        super(null);
    }

    @Inject(at = @At("HEAD"), method = "removed")
    private void removed(CallbackInfo info) {
        if (this instanceof TrinketScreen screen && screen.trinkets$getHandler().trinkets$isCosmeticMode()) {
            screen.trinkets$getHandler().trinkets$setCosmeticMode(false);
            if (this.minecraft.getConnection() != null) {
                this.minecraft.getConnection().send(new ServerboundCustomPayloadPacket(new ToggleCosmeticModePayload(false)));
            }
            TrinketScreenManager.close();
        }
    }

    @WrapWithCondition(method = "updateSlotWidgets", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean skipTrinketsSlots(List instance, Object e) {
        return !(((SlotWidget) e).slot() instanceof TrinketSlot);
    }

    @Inject(method = "setSlotWidgets", at = @At("HEAD"))
    private void initializeTrinketWidgets(List<SlotWidget> widgets, CallbackInfo ci) {
        if (this instanceof TrinketScreen trinketScreen) {
            List.copyOf(this.trinketContents).forEach(this::removeWidget);
            widgets.removeIf(x -> x.slot() instanceof TrinketSlot);
            if (!trinketScreen.trinkets$hideTrinkets()) {
                TrinketScreenManager.createSlotWidgets((AbstractContainerScreen) (Object) this, trinketScreen, this.leftPos, this.topPos, widgets, this::addLateContents);
                this.trinketContents.sort(Comparator.comparingInt(x -> ((TrinketSlotGroupWidget) x).priority()));
                this.children().removeAll(this.trinketContents);
                this.children().addAll(0, (Collection) this.trinketContents);
            }
        }
    }

    @Inject(method = "extractContents", at = @At("TAIL"))
    private void extractTrinket(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!(((Object) this) instanceof AbstractRecipeBookScreen<?>)) {
            this.trinkets$drawTrinketsElements(graphics);
        }
    }

    @Override
    public void trinkets$drawTrinketsElements(GuiGraphicsExtractor graphics) {
        for (var x : this.trinketContents) {
            if (!x.isActive()) {
                ((TrinketSlotGroupWidget) x).extractRenderStateForInactive(graphics);
            } else if (((TrinketSlotGroupWidget) x).drawEarly()) {
                for (SlotWidget slotWidget : ((TrinketSlotGroupWidget) x).children()) {
                    if (slotWidget.slot().isActive()) {
                        this.updateQuickCrafting(slotWidget);
                    }
                }

                x.extractRenderState(graphics);
            }
        }
        for (var x : this.trinketContents) {
            if (x.isActive() && !((TrinketSlotGroupWidget) x).drawEarly()) {
                for (SlotWidget slotWidget : ((TrinketSlotGroupWidget) x).children()) {
                    if (slotWidget.slot().isActive()) {
                        this.updateQuickCrafting(slotWidget);
                    }
                }

                x.extractRenderState(graphics);
            }
        }
    }

    @Inject(method = "containerTick", at = @At("HEAD"))
    private void tickTrinketScreen(CallbackInfo ci) {
        if (this instanceof TrinketScreen screen) {
            TrinketScreenManager.tick((AbstractContainerScreen) (Object) this, screen);
        }
    }

    @Inject(method = "getHoveredSlot", at = @At("HEAD"), cancellable = true)
    private void replaceWithTrinketsStack(CallbackInfoReturnable<SlotWidget> cir) {
        double mouseX = this.minecraft.mouseHandler.getScaledXPos(this.minecraft.getWindow());
        double mouseY = this.minecraft.mouseHandler.getScaledYPos(this.minecraft.getWindow());

        for (var group : this.trinketContents.reversed()) {
            if (group.isActive()) {
                for (SlotWidget slotWidget : ((TrinketSlotGroupWidget) group).children()) {
                    if (slotWidget.isMouseOver(mouseX, mouseY)) {
                        cir.setReturnValue(slotWidget);
                        return;
                    }
                }
            }
        }
    }

    @ModifyExpressionValue(method = "mouseClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;getHoveredSlot()Lnet/minecraft/client/gui/components/inventory/SlotWidget;"))
    private SlotWidget skipIfItWasClicked(SlotWidget original) {
        if (original instanceof TrinketSlotWidget widget && widget.wasClickedAndInvalidate()) {
            return null;
        }

        return original;
    }

    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void preventOutsideClicks(double mx, double my, CallbackInfoReturnable<Boolean> cir) {
        for (var x : this.trinketContents) {
            if (x.isMouseOver(mx, my)) {
                cir.setReturnValue(false);
            }
        }
    }

    @Inject(method = "updateScreenPositions", at = @At("TAIL"))
    private void updateTrinketPositions(CallbackInfo ci) {
        var diff = this.leftPos - this.oldLeftPos;
        this.oldLeftPos = this.leftPos;

        for (var x : this.trinketContents) {
            for (var y : ((TrinketSlotGroupWidget) x).children()) {
                y.updateX(this.leftPos);
            }
            x.setX(x.getX() + diff);
        }

        for (var x : this.repositionable) {
            x.setX(x.getX() + diff);
        }
    }

    @Inject(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;updateSlotWidgets()V", shift = At.Shift.BEFORE))
    private void addWidgets(CallbackInfo ci) {
        if (this instanceof TrinketScreen trinketScreen) {
            this.oldLeftPos = this.leftPos;
            TrinketScreenManager.init(trinketScreen);
            TrinketScreenManager.createWidgets((AbstractContainerScreen) (Object) this, trinketScreen, this.leftPos, this.topPos, this::addRepositionableWidget);
        }
    }

    @Unique
    private void addRepositionableWidget(AbstractWidget widget) {
        this.addRenderableWidget(widget);
        this.repositionable.add(widget);
    }


    @Unique
    private void addLateContents(TrinketSlotGroupWidget abstractWidget) {
        this.addWidget((AbstractWidget) abstractWidget);
        this.trinketContents.add((AbstractWidget) abstractWidget);
    }

    @Override
    public List trinkets$widgets() {
        return this.trinketContents;
    }

    @Override
    public List<AbstractWidget> trinkets$repositionable() {
        return this.repositionable;
    }
}
