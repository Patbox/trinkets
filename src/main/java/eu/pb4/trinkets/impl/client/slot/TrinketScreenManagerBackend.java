package eu.pb4.trinkets.impl.client.slot;

import eu.pb4.trinkets.impl.TrinketsConfig;
import eu.pb4.trinkets.impl.client.TrinketScreen;
import eu.pb4.trinkets.impl.client.TrinketScreenManager;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;

import java.util.List;
import java.util.function.Consumer;

public interface TrinketScreenManagerBackend {
    List<Rect2i> getExclusionAreas(TrinketScreen trinketScreen);

    void createSlotWidgets(AbstractContainerScreen abstractContainerScreen, TrinketScreen trinketScreen, int leftPos, int topPos, List<SlotWidget> regularSlots,
                           Consumer<TrinketSlotGroupWidget> slotBoundWidgets);

    default void createWidgets(AbstractContainerScreen abstractContainerScreen, TrinketScreen trinketScreen, int leftPos, int topPos, Consumer<AbstractWidget>widgetConsumer) {
        if (TrinketsConfig.getGameplay(true).cosmeticSlots) {
            widgetConsumer.accept(TrinketScreenManager.createToggleDecorativeModeButton(trinketScreen, leftPos, topPos));
        }
    }

    default void tick(AbstractContainerScreen abstractContainerScreen, TrinketScreen screen) {}
}
