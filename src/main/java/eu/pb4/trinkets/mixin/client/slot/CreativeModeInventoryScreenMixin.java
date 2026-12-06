package eu.pb4.trinkets.mixin.client.slot;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.impl.TrinketInventoryMenu;
import eu.pb4.trinkets.impl.client.CreativeTrinketSlot;
import eu.pb4.trinkets.impl.client.OverlayableScreen;
import eu.pb4.trinkets.impl.client.TrinketScreen;
import eu.pb4.trinkets.impl.slots.SurvivalTrinketSlot;
import eu.pb4.trinkets.impl.slots.TrinketSlotState;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.ItemPickerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Delegates drawing and slot group selection logic
 *
 * @author Emi
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin extends AbstractContainerScreen<ItemPickerMenu> implements TrinketScreen, OverlayableScreen {
    @Shadow
    private static CreativeModeTab selectedTab;

    private CreativeModeInventoryScreenMixin() {
        super(null, null, null);
    }

    @Shadow
    protected abstract void selectTab(CreativeModeTab group);

    @Override
    public boolean trinkets$hideTrinkets() {
        return selectedTab.getType() != CreativeModeTab.Type.INVENTORY;
    }

    @Override
    public TrinketInventoryMenu trinkets$getHandler() {
        return (TrinketInventoryMenu) this.minecraft.player.inventoryMenu;
    }

    @WrapOperation(method = "showTab", at = @At(value = "NEW", target = "(Lnet/minecraft/world/inventory/Slot;III)Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$SlotWrapper;"))
    private CreativeModeInventoryScreen.SlotWrapper replaceWithTrinketWrapper(Slot target, int index, int x, int y, Operation<CreativeModeInventoryScreen.SlotWrapper> original) {
        if (target instanceof SurvivalTrinketSlot survivalTrinketSlot) {
            var config = trinkets$getSlotState().getSlotConfig(index, (TrinketInventory) survivalTrinketSlot.container, survivalTrinketSlot.getContainerSlot());
            return new CreativeTrinketSlot(survivalTrinketSlot, index, config.x(), config.y());
        } else {
            return original.call(target, index, x, y);
        }
    }

    @Inject(method = "showTab", at = @At("TAIL"))
    private void hideElements(CreativeModeTab tab, CallbackInfo ci) {
        var val = tab.getType() == CreativeModeTab.Type.INVENTORY;

        for (var x : this.trinkets$repositionable()) {
            x.active = val;
            x.setVisible(val);
        }
    }

    @Override
    public TrinketSlotState trinkets$getSlotState() {
        return trinkets$getHandler().trinkets$getSlotState().asCreativeState();
    }

    @Override
    public int trinkets$getX() {
        return this.leftPos;
    }

    @Override
    public int trinkets$getY() {
        return this.topPos;
    }

    @Override
    public boolean trinkets$isRecipeBookOpen() {
        return false;
    }

    @Override
    public void trinkets$updateTrinketSlots() {
        if (selectedTab.getType() != CreativeModeTab.Type.INVENTORY) {
            return;
        }

        var old = selectedTab;
        selectTab(CreativeModeTabs.getDefaultTab());
        selectTab(old);
    }
}
