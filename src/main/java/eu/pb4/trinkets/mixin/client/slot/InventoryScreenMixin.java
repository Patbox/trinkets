package eu.pb4.trinkets.mixin.client.slot;

import eu.pb4.trinkets.impl.TrinketInventoryMenu;
import eu.pb4.trinkets.impl.client.TrinketScreen;
import eu.pb4.trinkets.impl.slots.TrinketSlotState;
import eu.pb4.trinkets.mixin.client.accessor.RecipeBookScreenAccessor;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Delegates drawing and slot group selection logic
 *
 * @author Emi
 */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractRecipeBookScreen<InventoryMenu> implements RecipeUpdateListener, TrinketScreen {
    private InventoryScreenMixin() {
        super(null, null, null, null);
    }

    @Override
    public TrinketInventoryMenu trinkets$getHandler() {
        return (TrinketInventoryMenu) this.menu;
    }

    @Override
    public TrinketSlotState trinkets$getSlotState() {
        return trinkets$getHandler().trinkets$getSlotState();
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
        return ((RecipeBookScreenAccessor) this).trinkets$getRecipeBookComponent().isVisible();
    }

    @Override
    public boolean trinkets$isNarrow() {
        return ((RecipeBookScreenAccessor) this).trinkets$getRecipeBookComponent().isWidthTooNarrow();
    }

    @Override
    public void trinkets$updateTrinketSlots() {
        this.updateSlotWidgets();
    }
}
